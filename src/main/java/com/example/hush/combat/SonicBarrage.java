package com.example.hush.combat;

import java.util.Objects;
import java.util.UUID;

/**
 * 无伤声波状态机：按当前目标累计「没有造成实际伤害」的时间，满 60 秒进入声波攻击状态，
 * 直到声波实际命中该目标 2 次，或目标失效被 {@link #observe(UUID)} / {@link #reset()} 清空。
 * <p>不依赖 Minecraft 类型；计时与命中数都是内存态，不写 NBT。
 */
public final class SonicBarrage {
	/** 对当前目标连续 60 秒（1200 tick）没有实际伤害即触发。 */
	public static final int NO_DAMAGE_TICKS = 1200;
	/** 声波实际命中该目标 2 次后退出。 */
	public static final int REQUIRED_HITS = 2;

	private UUID target;
	private int noDamageTicks;
	private int hits;
	private boolean active;

	/**
	 * 同步当前攻击目标。目标 UUID 变化（含变成 null）会整体清零：计时、已命中次数与状态。
	 * 同一目标重复调用无副作用。
	 */
	public void observe(UUID currentTarget) {
		if (Objects.equals(this.target, currentTarget)) {
			return;
		}
		this.target = currentTarget;
		this.noDamageTicks = 0;
		this.hits = 0;
		this.active = false;
	}

	/**
	 * 每个未冲刺的服务端 tick 调用一次：当前目标存在且尚未激活时计时 +1；
	 * 达到 {@link #NO_DAMAGE_TICKS} 立即激活。返回本 tick 结束时是否处于无伤声波状态。
	 */
	public boolean advance() {
		if (this.target == null) {
			return false;
		}
		if (this.active) {
			return true;
		}
		if (this.noDamageTicks < NO_DAMAGE_TICKS) {
			this.noDamageTicks++;
		}
		if (this.noDamageTicks >= NO_DAMAGE_TICKS) {
			this.active = true;
			this.hits = 0;
		}
		return this.active;
	}

	/**
	 * 记录姚永寿对某个玩家造成了一次经 {@code damage()} 确认的实际伤害。
	 * 只认当前目标；任意实际伤害把 60 秒计时归零；仅 {@code sonic = true}（声波实际命中）
	 * 且处于声波状态时累加命中次数，达到 {@link #REQUIRED_HITS} 立即退出并保留目标。
	 */
	public void onDamageDealt(UUID victim, boolean sonic) {
		if (victim == null || !victim.equals(this.target)) {
			return;
		}
		this.noDamageTicks = 0;
		if (!this.active || !sonic) {
			return;
		}
		this.hits++;
		if (this.hits >= REQUIRED_HITS) {
			this.active = false;
			this.hits = 0;
		}
	}

	/** 清空目标、计时、命中次数与状态；目标死亡/离线/旁观/脱锁时调用。 */
	public void reset() {
		this.target = null;
		this.noDamageTicks = 0;
		this.hits = 0;
		this.active = false;
	}

	/** 当前是否处于无伤声波攻击状态。 */
	public boolean isActive() {
		return this.active;
	}

	/** 当前跟踪的目标 UUID；没有则为 null。 */
	public UUID target() {
		return this.target;
	}

	/** 当前连续无实际伤害的 tick 数（激活后停在阈值，实际伤害后归零）。 */
	public int noDamageTicks() {
		return this.noDamageTicks;
	}

	/** 本轮无伤声波已实际命中的次数（退出后归零）。 */
	public int hits() {
		return this.hits;
	}
}
