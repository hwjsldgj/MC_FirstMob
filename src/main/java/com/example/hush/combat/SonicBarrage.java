package com.example.hush.combat;

import java.util.Objects;
import java.util.UUID;

/**
 * 无伤声波状态机：按当前目标累计「没有造成实际伤害」的时间，满 60 秒进入声波攻击状态，
 * 直到声波实际命中该目标 2 次，或目标失效被 {@link #observe(UUID)} / {@link #reset()} 清空。
 * <p>升级与处决状态同样只在内存中：激活后连续 50 秒未造成实际伤害进入升级，
 * 升级后声波伤害逐次翻倍（不设上限），连续 3 次未造成伤害后等待下一次冷却处决。
 */
public final class SonicBarrage {
	/** 对当前目标连续 60 秒（1200 tick）没有实际伤害即触发。 */
	public static final int NO_DAMAGE_TICKS = 1200;
	/** 声波实际命中该目标 2 次后退出。 */
	public static final int REQUIRED_HITS = 2;
	/** 声波状态激活后连续 50 秒（1000 tick）没有实际伤害，进入升级阶段。 */
	public static final int ESCALATION_TICKS = 1000;
	/** 升级后连续 3 发声波未造成实际伤害，触发处决。 */
	public static final int EXECUTION_SHOTS = 3;
	/** 各阶段激活阈值（tick）：阶段 1 60 秒、阶段 2 50 秒、阶段 3 40 秒、阶段 4 30 秒。 */
	private static final int[] ACTIVATION_TICKS_BY_PHASE = { 1200, 1200, 1000, 800, 600 };
	/** 各阶段升级阈值（tick）：阶段 1 50 秒、阶段 2 40 秒、阶段 3 30 秒、阶段 4 20 秒。 */
	private static final int[] ESCALATION_TICKS_BY_PHASE = { 1000, 1000, 800, 600, 400 };

	private UUID target;
	private int noDamageTicks;
	private int activeTicks;
	private int noDamageShots;
	private float damageMultiplier = 1.0F;
	private boolean escalated;
	private boolean executionPending;
	private int hits;
	private boolean active;
	private int activationPhase = 1;
	private int escalationPhase = 1;

	/** 阶段 1~4 的激活阈值（tick）。 */
	public static int activationTicks(int phase) {
		return ACTIVATION_TICKS_BY_PHASE[phaseIndex(phase)];
	}

	/** 阶段 1~4 的升级阈值（tick）。 */
	public static int escalationTicks(int phase) {
		return ESCALATION_TICKS_BY_PHASE[phaseIndex(phase)];
	}

	private static int phaseIndex(int phase) {
		return Math.max(1, Math.min(4, phase));
	}

	/**
	 * 同步当前攻击目标。目标 UUID 变化（含变成 null）会整体清零：计时、命中次数、升级与处决状态。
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
		this.resetEscalation();
	}

	/**
	 * 每个未冲刺的服务端 tick 调用一次：当前目标存在且尚未激活时计时 +1；
	 * 达到 {@link #NO_DAMAGE_TICKS} 立即激活。激活后继续累计无伤时间，
	 * 满 {@link #ESCALATION_TICKS} 进入升级阶段。返回本 tick 结束时是否处于无伤声波状态。
	 */
	public boolean advance() {
		return this.advance(1);
	}

	/**
	 * 按阶段推进；激活计时与升级计时分别使用各自计时开始时的阶段阈值。
	 * 阶段在计时开始后变化不会改变本次阈值。
	 */
	public boolean advance(int phase) {
		int p = phaseIndex(phase);
		if (this.target == null) {
			return false;
		}
		if (this.active) {
			if (this.activeTicks == 0 && this.noDamageTicks == 0) {
				this.escalationPhase = p;
			}
			int escalationThreshold = escalationTicks(this.escalationPhase);
			if (this.activeTicks < escalationThreshold) {
				this.activeTicks++;
			}
			if (!this.escalated && this.activeTicks >= escalationThreshold) {
				this.escalated = true;
				this.damageMultiplier = 2.0F;
			}
			return true;
		}
		if (this.noDamageTicks == 0) {
			this.activationPhase = p;
		}
		int activationThreshold = activationTicks(this.activationPhase);
		if (this.noDamageTicks < activationThreshold) {
			this.noDamageTicks++;
		}
		if (this.noDamageTicks >= activationThreshold) {
			this.active = true;
			this.hits = 0;
			this.activeTicks = 0;
			this.resetEscalation();
			this.escalationPhase = p;
		}
		return this.active;
	}

	/**
	 * 记录姚永寿对某个玩家造成了一次经 {@code damage()} 确认的实际伤害。
	 * 只认当前目标；任意实际伤害把 60 秒计时与升级状态归零；仅 {@code sonic = true}（声波实际命中）
	 * 且处于声波状态时累加命中次数，达到 {@link #REQUIRED_HITS} 立即退出并保留目标。
	 */
	public void onDamageDealt(UUID victim, boolean sonic) {
		if (victim == null || !victim.equals(this.target)) {
			return;
		}
		this.noDamageTicks = 0;
		this.resetEscalation();
		if (!this.active || !sonic) {
			return;
		}
		this.hits++;
		if (this.hits >= REQUIRED_HITS) {
			this.active = false;
			this.hits = 0;
		}
	}

	/** 清空升级计时、伤害倍率与未命中计数；目标/实际伤害变化时调用。 */
	private void resetEscalation() {
		this.activeTicks = 0;
		this.noDamageShots = 0;
		this.damageMultiplier = 1.0F;
		this.escalated = false;
		this.executionPending = false;
	}

	/**
	 * 记录一次声波未造成实际伤害。升级后累计 3 次触发处决；
	 * 前两次把下一次声波伤害再翻倍，第三次后保持当前倍率等待处决。
	 */
	public void onSonicMiss() {
		if (!this.active || !this.escalated || this.executionPending) {
			return;
		}
		this.noDamageShots++;
		if (this.noDamageShots >= EXECUTION_SHOTS) {
			this.executionPending = true;
		} else {
			this.damageMultiplier = Math.min(Float.MAX_VALUE, this.damageMultiplier * 2.0F);
		}
	}

	/** 处决声波已经打出：退出无伤声波状态并清空升级状态。 */
	public void completeExecution() {
		this.active = false;
		this.hits = 0;
		this.noDamageTicks = 0;
		this.resetEscalation();
	}

	/** 清空目标、计时、命中次数与状态；目标死亡/离线/旁观/脱锁时调用。 */
	public void reset() {
		this.target = null;
		this.noDamageTicks = 0;
		this.hits = 0;
		this.active = false;
		this.resetEscalation();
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

	/** 是否已进入 50 秒升级阶段。 */
	public boolean isEscalated() {
		return this.escalated;
	}

	/** 当前声波伤害倍率：升级后从 2 倍开始，每次未命中再翻倍。 */
	public float damageMultiplier() {
		return this.damageMultiplier;
	}

	/** 是否已经累计 3 次未命中、等待下一次冷却结束处决。 */
	public boolean isExecutionPending() {
		return this.executionPending;
	}

	/** 升级后已累计的未命中次数。 */
	public int noDamageShots() {
		return this.noDamageShots;
	}
}
