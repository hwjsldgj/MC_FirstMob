package com.example.hush.hearing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * 每个玩家的愤怒值、听觉记忆与挑衅者资格：纯 Java，不引用任何 Minecraft 类型，可直接在 JUnit 里验证。
 * <p>
 * 实体只负责「解析玩家、算距离、决定行为」，所有计数、限频、配对窗口、衰减都交到这里：
 * <ul>
 * <li>愤怒值 0~100，超过上限截断；</li>
 * <li>音效补充与 {@code GameEvent} 的配对窗口：同一动作只算一次；</li>
 * <li>脚步 / 落地 / 受击三类小噪音分别限频；</li>
 * <li>固定间隔全体衰减，顺带清理过期的记忆条目；</li>
 * <li>挑衅者资格：曾攻击姚永寿或发出被它听到的声音，不随愤怒衰减，离线/死亡/旁观或脱战重置时清除。</li>
 * </ul>
 * 行为参数（每次加多少、间隔多久）仍由实体按 SPEC 传入，这里不写死玩法数值。
 */
public final class AngerLedger {
	/** 愤怒上限，与 SPEC §4.2 一致。 */
	public static final int ANGER_MAX = 100;

	/** 声音分类：脚步、落地、受击是小噪音，其余按大噪音计。 */
	public enum Noise {
		WALK,
		JUMP,
		HURT,
		LOUD
	}

	private final Map<UUID, Integer> anger = new HashMap<>();
	/** 最近一次振动通道收到该玩家 GameEvent 的 tick。 */
	private final Map<UUID, Long> lastGameEvent = new HashMap<>();
	/** 最近一次按音效补充计入愤怒的 tick。 */
	private final Map<UUID, Long> lastSupplement = new HashMap<>();
	/** 三类小噪音各自的上一次计数 tick。 */
	private final Map<UUID, Long> lastWalk = new HashMap<>();
	private final Map<UUID, Long> lastJump = new HashMap<>();
	private final Map<UUID, Long> lastHurt = new HashMap<>();
	/** 曾攻击或发出被听到声音的玩家；Boss 阶段选目标时只考虑这些挑衅者。 */
	private final Set<UUID> provokers = new HashSet<>();
	private int decayTimer;

	/** 当前愤怒值，没有记录时为 0。 */
	public int anger(UUID player) {
		return this.anger.getOrDefault(player, 0);
	}

	/** 加愤怒并标记为挑衅者（能加愤怒的声音都已被听到），返回加完后的值（0~{@link #ANGER_MAX}）。 */
	public int addAnger(UUID player, int amount) {
		this.provokers.add(player);
		int next = Math.clamp(this.anger(player) + amount, 0, ANGER_MAX);
		this.anger.put(player, next);
		return next;
	}

	/** 直接设定愤怒值并标记为挑衅者，越界截断；声波换目标时用。 */
	public void setAnger(UUID player, int value) {
		this.provokers.add(player);
		this.anger.put(player, Math.clamp(value, 0, ANGER_MAX));
	}

	/** 标记玩家曾攻击姚永寿或发出被听到的声音；不改变愤怒值，供 Boss 阶段保持资格。 */
	public void markProvoker(UUID player) {
		this.provokers.add(player);
	}

	/** 该玩家是否攻击过姚永寿或发出过被它听到的声音；未挑衅过的玩家不能被索敌。 */
	public boolean isProvoker(UUID player) {
		return this.provokers.contains(player);
	}

	/** 清空愤怒、挑衅者资格与全部听觉记忆；退回普通形态时调用，避免残留。 */
	public void clearHearing() {
		this.anger.clear();
		this.provokers.clear();
		this.lastGameEvent.clear();
		this.lastSupplement.clear();
		this.lastWalk.clear();
		this.lastJump.clear();
		this.lastHurt.clear();
	}

	/** 记录一次振动通道收到的 GameEvent。 */
	public void markEventHeard(UUID player, long now) {
		this.lastGameEvent.put(player, now);
	}

	/** 该玩家最近是否刚被振动通道接收过（用于排除重复计数）。 */
	public boolean wasEventHeardRecently(UUID player, long now, int windowTicks) {
		Long last = this.lastGameEvent.get(player);
		return last != null && now - last.longValue() <= windowTicks;
	}

	/** 记录一次音效补充。 */
	public void markSupplement(UUID player, long now) {
		this.lastSupplement.put(player, now);
	}

	/**
	 * 音效先到、GameEvent 后到：撤回刚才那次补充的愤怒。
	 *
	 * @return true 表示确实撤回了一次（在窗口内）
	 */
	public boolean rollbackSupplement(UUID player, long now, int windowTicks, int amount) {
		Long last = this.lastSupplement.remove(player);
		if (last == null || now - last.longValue() > windowTicks) {
			return false;
		}
		this.anger.computeIfPresent(player, (uuid, value) -> Math.max(0, value - amount));
		return true;
	}

	/**
	 * 小噪音限频：冷却内返回 false，否则记录本次并返回 true。
	 * 大噪音没有限频，传 {@link Noise#LOUD} 会抛异常，调用方需自己跳过。
	 */
	public boolean allowMinorNoise(Noise noise, UUID player, long now, int cooldownTicks) {
		Map<UUID, Long> ticks = switch (noise) {
			case WALK -> this.lastWalk;
			case JUMP -> this.lastJump;
			case HURT -> this.lastHurt;
			case LOUD -> throw new IllegalArgumentException("大噪音不做限频");
		};
		Long last = ticks.get(player);
		if (last != null && now - last.longValue() < cooldownTicks) {
			return false;
		}
		ticks.put(player, now);
		return true;
	}

	/**
	 * 按固定间隔衰减：每 {@code intervalTicks} 全体 -1，1 分的条目直接移除。
	 *
	 * @return 本 tick 是否触发了衰减
	 */
	public boolean decayIfDue(long now, int intervalTicks, int memoryTicks) {
		if (++this.decayTimer < intervalTicks) {
			return false;
		}
		this.decayTimer = 0;
		this.anger.entrySet().removeIf(entry -> entry.getValue() <= 1);
		this.anger.replaceAll((uuid, value) -> value - 1);
		this.prune(now, memoryTicks);
		return true;
	}

	/** 清掉超过记忆窗口的时间戳，避免长跑服务器上按玩家无限增长。 */
	public void prune(long now, int memoryTicks) {
		pruneMap(this.lastGameEvent, now, memoryTicks);
		pruneMap(this.lastSupplement, now, memoryTicks);
		pruneMap(this.lastWalk, now, memoryTicks);
		pruneMap(this.lastJump, now, memoryTicks);
		pruneMap(this.lastHurt, now, memoryTicks);
	}

	/**
	 * 只保留 {@code keep} 认可的玩家；其余玩家的愤怒、挑衅者资格与配对、限频记忆一并移除。
	 * <p>实体每 tick 用「在线且存活且非旁观」判断：玩家死亡后旧愤怒不能留到复活再被继承，
	 * 离线或切旁观后的残留记忆也不该继续占着账本。
	 *
	 * @return 被移除的条目总数（同一玩家在多个映射里的条目会分别计数，仅用于诊断）
	 */
	public int retainPlayers(Predicate<UUID> keep) {
		int removed = 0;
		removed += retainKeys(this.anger, keep);
		removed += retainKeys(this.lastGameEvent, keep);
		removed += retainKeys(this.lastSupplement, keep);
		removed += retainKeys(this.lastWalk, keep);
		removed += retainKeys(this.lastJump, keep);
		removed += retainKeys(this.lastHurt, keep);
		int provokersBefore = this.provokers.size();
		this.provokers.removeIf(uuid -> !keep.test(uuid));
		removed += provokersBefore - this.provokers.size();
		return removed;
	}

	/** 愤怒大于 0 的玩家快照，供实体解析「主嫌」。 */
	public List<UUID> angeredPlayers() {
		List<UUID> players = new ArrayList<>();
		for (Map.Entry<UUID, Integer> entry : this.anger.entrySet()) {
			if (entry.getValue() > 0) {
				players.add(entry.getKey());
			}
		}
		return players;
	}

	private static void pruneMap(Map<UUID, Long> ticks, long now, int memoryTicks) {
		ticks.entrySet().removeIf(entry -> now - entry.getValue().longValue() > memoryTicks);
	}

	private static int retainKeys(Map<UUID, ?> map, Predicate<UUID> keep) {
		int before = map.size();
		map.keySet().removeIf(uuid -> !keep.test(uuid));
		return before - map.size();
	}
}
