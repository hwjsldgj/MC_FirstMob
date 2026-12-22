package com.example.hush.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DashStateTest {
	private static boolean runStationary(DashState state, int calls) {
		boolean started = false;
		for (int i = 0; i < calls; i++) {
			started |= state.tickChase(true, 0.0D, 0.0D);
		}
		return started;
	}

	@Test
	void stationaryChaseTriggersAfterFullTenSecondWindow() {
		DashState state = new DashState();
		// 第 1 个样本到第 201 个样本相隔 200 tick（10 秒）；前 200 次调用只填窗口。
		assertFalse(runStationary(state, DashState.STUCK_WINDOW_TICKS));
		assertFalse(state.isDashing(), "样本数不足 200 tick 间隔不应触发");
		assertTrue(state.tickChase(true, 0.0D, 0.0D));
		assertTrue(state.isDashing());
		assertEquals(0, state.dashTicks());
	}

	@Test
	void movingTenSecondsOrMoreNeverTriggers() {
		DashState state = new DashState();
		boolean started = false;
		for (int i = 0; i < 1200; i++) {
			started |= state.tickChase(true, i * 0.001D, 0.0D);
		}
		assertFalse(started);
		assertFalse(state.isDashing());
	}

	@Test
	void displacementJustBelowThresholdTriggers() {
		DashState state = new DashState();
		boolean started = false;
		for (int i = 0; i < DashState.STUCK_WINDOW_TICKS; i++) {
			started |= state.tickChase(true, 0.0D, 0.0D);
		}
		assertFalse(started);
		started = state.tickChase(true, 0.099D, 0.0D);
		assertTrue(started, "200 tick 间水平位移 0.099 < 0.1 应触发");
		assertTrue(state.isDashing());
	}

	@Test
	void displacementExactlyAtThresholdDoesNotTrigger() {
		DashState state = new DashState();
		assertFalse(runStationary(state, DashState.STUCK_WINDOW_TICKS));
		assertFalse(state.tickChase(true, DashState.STUCK_DISPLACEMENT, 0.0D));
		assertFalse(state.isDashing());
	}

	@Test
	void pathLengthDoesNotMatterOnlyWindowDisplacement() {
		DashState state = new DashState();
		// 先在原点；然后每 tick 走 0.05 格来回绕圈，200 tick 后又回到原点附近。
		for (int i = 0; i < DashState.STUCK_WINDOW_TICKS; i++) {
			double offset = (i % 2 == 0) ? 0.0D : 0.05D;
			assertFalse(state.tickChase(true, offset, 0.0D), "窗口未满 200 个间隔");
		}
		// 当前在 0.05（i=199 为奇数）；最旧样本是 i=0 的 0.0，位移 0.05 < 0.1。
		assertTrue(state.tickChase(true, 0.05D, 0.0D));
	}

	@Test
	void interruptionResetsWindow() {
		DashState state = new DashState();
		assertFalse(runStationary(state, 150));
		assertFalse(state.tickChase(false, 0.0D, 0.0D));
		assertFalse(runStationary(state, DashState.STUCK_WINDOW_TICKS));
		assertFalse(state.isDashing(), "中断后必须重新连续采满 200 tick 间隔");
		assertTrue(state.tickChase(true, 0.0D, 0.0D));
	}

	@Test
	void resetStuckWindowRestartsTenSecondWindow() {
		DashState state = new DashState();
		assertFalse(runStationary(state, 150));
		state.resetStuckWindow();
		assertFalse(runStationary(state, DashState.STUCK_WINDOW_TICKS));
		assertFalse(state.isDashing(), "清空窗口后必须重新采满 200 tick 间隔");
		assertTrue(state.tickChase(true, 0.0D, 0.0D));
	}

	@Test
	void dashTicksCountAndEndResetsEverything() {
		DashState state = new DashState();
		assertEquals(0, state.tickDash(), "未冲刺时 tickDash 不加");
		assertTrue(runStationary(state, DashState.STUCK_WINDOW_TICKS + 1));
		for (int i = 1; i <= DashState.MAX_DASH_TICKS; i++) {
			assertEquals(i, state.tickDash());
			assertFalse(state.tickChase(true, 0.0D, 0.0D), "冲刺中不再累计停滞窗口");
		}
		assertEquals(DashState.MAX_DASH_TICKS, state.dashTicks());
		state.endDash();
		assertFalse(state.isDashing());
		assertEquals(0, state.dashTicks());
		assertEquals(0, state.tickDash());
		assertFalse(runStationary(state, DashState.STUCK_WINDOW_TICKS));
		assertTrue(state.tickChase(true, 0.0D, 0.0D), "结束后重新连续 10 秒才可再次触发");
	}

	@Test
	void sidewaysDisplacementCountsAsMovement() {
		DashState state = new DashState();
		assertFalse(runStationary(state, DashState.STUCK_WINDOW_TICKS));
		assertTrue(state.tickChase(true, 0.0D, 0.08D), "轴向位移 0.08 < 0.1 也应触发");
	}
}
