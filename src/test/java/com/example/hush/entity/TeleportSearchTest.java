package com.example.hush.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TeleportSearchTest {
	@Test
	void borderFootprintMustBeFullyInside() {
		// 3×3 足迹：中心 x/z 各留 1 格
		assertTrue(TeleportSearch.isInsideBorder(-10.0D, -10.0D, 10.0D, 10.0D, 0, 0));
		assertTrue(TeleportSearch.isInsideBorder(-10.0D, -10.0D, 10.0D, 10.0D, -9, -9));
		assertTrue(TeleportSearch.isInsideBorder(-10.0D, -10.0D, 10.0D, 10.0D, 8, 8));
		// 中心仍在边界内，但 3×3 足迹已经越界
		assertFalse(TeleportSearch.isInsideBorder(-10.0D, -10.0D, 10.0D, 10.0D, -10, 0));
		assertFalse(TeleportSearch.isInsideBorder(-10.0D, -10.0D, 10.0D, 10.0D, 9, 0));
	}
}
