package com.example.hush.spawn;

/**
 * 平原村庄教室的村庄级判定状态。
 * <p>每个村庄生成器各持有一个实例：第一次走到房屋池时掷一次 {@code [0, ROLL_BOUND)} 的随机数，
 * 命中概率固定为 {@link #CHANCE_PERCENT}%。命中后只把教室当作候选提供到它真正成为村庄部件为止，
 * 一旦建成便不再提供；未命中则整个村庄都不提供。因此每个村庄最多一间教室。
 * <p>纯 Java，不依赖 Minecraft；由 {@code ClassroomPolicyTest} 覆盖。
 */
public final class ClassroomPolicy {
	/** 教室生成概率（百分比），固定值，不随房屋池权重变化。 */
	public static final int CHANCE_PERCENT = 80;
	/** 随机数上界（不含）：{@code [0, 100)} 里前 80 个值命中。 */
	public static final int ROLL_BOUND = 100;

	private boolean decided;
	private boolean selected;
	private boolean built;

	/**
	 * 用一次随机数完成判定；同一个实例只认第一次调用，之后忽略新的随机数并返回原结果。
	 *
	 * @param roll {@code [0, ROLL_BOUND)} 的随机整数
	 * @return 本次村庄是否应当生成教室
	 * @throws IllegalArgumentException {@code roll} 越界
	 */
	public boolean decide(int roll) {
		if (roll < 0 || roll >= ROLL_BOUND) {
			throw new IllegalArgumentException("roll out of range: " + roll);
		}
		if (!this.decided) {
			this.decided = true;
			this.selected = roll < CHANCE_PERCENT;
		}
		return this.selected;
	}

	/** 是否还没有为这个村庄掷过随机数。 */
	public boolean isUndecided() {
		return !this.decided;
	}

	/**
	 * 是否应该把教室放进当前房屋池的候选列表：
	 * 只有判定命中且还没有建成时为 true；未命中或已成事后永远为 false。
	 */
	public boolean shouldOffer() {
		return this.selected && !this.built;
	}

	/**
	 * 记录教室已经成为本次村庄的一个部件，此后不再提供。
	 *
	 * @throws IllegalStateException 判定未命中时调用（未命中不应尝试建造）
	 */
	public void markBuilt() {
		if (!this.selected) {
			throw new IllegalStateException("classroom was not selected for this village");
		}
		this.built = true;
	}

	/** 本次村庄是否已经建成了教室。 */
	public boolean isBuilt() {
		return this.built;
	}
}
