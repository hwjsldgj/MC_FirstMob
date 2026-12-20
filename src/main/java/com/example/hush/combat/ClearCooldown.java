package com.example.hush.combat;

/**
 * 入场清场的两种独立冷却：进入 Boss 形态的 5×5×5 与进入阶段 4 的 7×7×7 各有自己的 45 秒（900 tick）冷却。
 * 只有对应清场实际执行（{@code try*} 返回 true）时才把该冷却推到 {@code now + TICKS}；因冷却跳过时不改。
 * <p>纯 Java 内存态，不写 NBT；新实例视为两种冷却都已好。
 */
public final class ClearCooldown {
	/** 两种清场各自独立维护的冷却时长：45 秒 = 900 tick。 */
	public static final int TICKS = 900;

	private long bossReadyAt = Long.MIN_VALUE;
	private long phase4ReadyAt = Long.MIN_VALUE;

	/** 进入 Boss 形态时调用：5³ 清场不在冷却则返回 true 并开始它的 900 tick 冷却。 */
	public boolean tryBoss(long now) {
		if (now < this.bossReadyAt) {
			return false;
		}
		this.bossReadyAt = now + TICKS;
		return true;
	}

	/** 进入阶段 4 时调用：7³ 清场不在冷却则返回 true 并开始它的 900 tick 冷却；不影响 Boss 清场冷却。 */
	public boolean tryPhase4(long now) {
		if (now < this.phase4ReadyAt) {
			return false;
		}
		this.phase4ReadyAt = now + TICKS;
		return true;
	}

	/** Boss 清场下一次可触发的世界时间；未使用过为 {@link Long#MIN_VALUE}。 */
	public long bossReadyAt() {
		return this.bossReadyAt;
	}

	/** 阶段 4 清场下一次可触发的世界时间；未使用过为 {@link Long#MIN_VALUE}。 */
	public long phase4ReadyAt() {
		return this.phase4ReadyAt;
	}
}
