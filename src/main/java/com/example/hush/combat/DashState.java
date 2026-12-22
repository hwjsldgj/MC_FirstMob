package com.example.hush.combat;

/**
 * 冲刺状态机：连续追击时记录水平位置，200 tick（10 秒）滑动窗口两端位移小于 0.1 格即触发冲刺；
 * 冲刺持续到调用方报告追上/失效（{@link #endDash()}）或满 30 秒（600 tick）。
 * <p>只做计数与几何比较，不依赖 Minecraft 类型，不负责移动或增益。
 */
public final class DashState {
	/** 停滞窗口：连续追击 10 秒（200 tick）。 */
	public static final int STUCK_WINDOW_TICKS = 200;
	/** 窗口两端水平位移小于 0.1 格算“位置仍然没有移动”。 */
	public static final double STUCK_DISPLACEMENT = 0.1D;
	/** 冲刺最长 30 秒（600 tick）。 */
	public static final int MAX_DASH_TICKS = 600;

	private static final double STUCK_DISPLACEMENT_SQUARED = STUCK_DISPLACEMENT * STUCK_DISPLACEMENT;

	private final double[] recentX = new double[STUCK_WINDOW_TICKS];
	private final double[] recentZ = new double[STUCK_WINDOW_TICKS];
	/** 已连续采样的 tick 数，最大为 STUCK_WINDOW_TICKS。 */
	private int samples;
	/** 下一个写入位置；窗口满时它正好指向最旧（200 tick 前）的样本。 */
	private int nextWrite;
	private boolean dashing;
	private int dashTicks;

	/**
	 * 每个未冲刺的服务端 tick 调用一次。
	 *
	 * @param chasing 当前是否满足“主动追击当前玩家目标”（且未处于无伤声波状态）
	 * @param x       实体当前 X
	 * @param z       实体当前 Z
	 * @return 本 tick 是否刚好触发冲刺；触发后 {@link #isDashing()} 为 true、{@link #dashTicks()} 为 0
	 */
	public boolean tickChase(boolean chasing, double x, double z) {
		if (this.dashing) {
			return false;
		}
		if (!chasing) {
			this.clearSamples();
			return false;
		}
		if (this.samples < STUCK_WINDOW_TICKS) {
			this.recentX[this.nextWrite] = x;
			this.recentZ[this.nextWrite] = z;
			this.nextWrite = (this.nextWrite + 1) % STUCK_WINDOW_TICKS;
			this.samples++;
			return false;
		}
		// 窗口已满：nextWrite 指向 200 tick 前采样的最旧位置，先比较再覆盖。
		double dx = x - this.recentX[this.nextWrite];
		double dz = z - this.recentZ[this.nextWrite];
		this.recentX[this.nextWrite] = x;
		this.recentZ[this.nextWrite] = z;
		this.nextWrite = (this.nextWrite + 1) % STUCK_WINDOW_TICKS;
		if (dx * dx + dz * dz < STUCK_DISPLACEMENT_SQUARED) {
			this.dashing = true;
			this.dashTicks = 0;
			this.clearSamples();
			return true;
		}
		return false;
	}

	/**
	 * 冲刺中的每个服务端 tick 调用一次，使已冲刺 tick 数 +1。
	 *
	 * @return 已冲刺的 tick 数；未在冲刺时返回 0。达到 {@link #MAX_DASH_TICKS} 后由调用方结束冲刺。
	 */
	public int tickDash() {
		if (!this.dashing) {
			return 0;
		}
		this.dashTicks++;
		return this.dashTicks;
	}

	/** 结束冲刺（追上、超时、目标失效或死亡）并清空停滞窗口，之后需重新连续计满 200 tick。 */
	public void endDash() {
		this.dashing = false;
		this.dashTicks = 0;
		this.clearSamples();
	}

	/**
	 * 目标切换时清空 200 tick 滑动窗口，但保留冲刺状态；用于重新计算新目标的 10 秒停滞。
	 */
	public void resetStuckWindow() {
		this.clearSamples();
	}

	private void clearSamples() {
		this.samples = 0;
		this.nextWrite = 0;
	}

	public boolean isDashing() {
		return this.dashing;
	}

	/** 本次冲刺已持续的 tick 数（触发当 tick 为 0）。 */
	public int dashTicks() {
		return this.dashTicks;
	}
}
