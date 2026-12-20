package com.example.hush.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ClearAreaTest {
	@Test
	void bossRegionIsFiveCubedAboveSupport() {
		assertEquals(125, ClearArea.BOSS_REGION.size());
		assertEquals(5 * 5 * 5, ClearArea.BOSS_REGION.size());
		Set<ClearArea.Offset> unique = new HashSet<>(ClearArea.BOSS_REGION);
		assertEquals(125, unique.size(), "偏移不能重复");
		assertTrue(unique.contains(new ClearArea.Offset(0, 3, 0)), "中心为支撑块上方第 3 格");
		for (ClearArea.Offset offset : ClearArea.BOSS_REGION) {
			assertTrue(offset.x() >= -2 && offset.x() <= 2);
			assertTrue(offset.z() >= -2 && offset.z() <= 2);
			assertTrue(offset.y() >= 1 && offset.y() <= 5, "覆盖支撑块上方 1~5 层");
		}
		assertFalse(unique.contains(new ClearArea.Offset(0, 0, 0)), "不含支撑块本身");
	}

	@Test
	void phase4RegionIsSevenCubedAboveSupport() {
		assertEquals(343, ClearArea.PHASE4_REGION.size());
		assertEquals(7 * 7 * 7, ClearArea.PHASE4_REGION.size());
		Set<ClearArea.Offset> unique = new HashSet<>(ClearArea.PHASE4_REGION);
		assertEquals(343, unique.size());
		assertTrue(unique.contains(new ClearArea.Offset(0, 4, 0)), "中心为支撑块上方第 4 格");
		for (ClearArea.Offset offset : ClearArea.PHASE4_REGION) {
			assertTrue(offset.x() >= -3 && offset.x() <= 3);
			assertTrue(offset.z() >= -3 && offset.z() <= 3);
			assertTrue(offset.y() >= 1 && offset.y() <= 7, "覆盖支撑块上方 1~7 层");
		}
		assertFalse(unique.contains(new ClearArea.Offset(0, 0, 0)), "不含支撑块本身");
	}

	@Test
	void bossRegionIsContainedInPhase4Region() {
		assertTrue(ClearArea.PHASE4_REGION.containsAll(ClearArea.BOSS_REGION),
				"两个区域同基准同方向，5³ 完全包含于 7³");
	}

	@Test
	void regionParametersAreValidatedAndGeneric() {
		assertEquals(1, ClearArea.region(0, 3).size());
		assertTrue(ClearArea.region(0, 3).contains(new ClearArea.Offset(0, 3, 0)));
		assertThrows(IllegalArgumentException.class, () -> ClearArea.region(-1, 3));
		assertThrows(UnsupportedOperationException.class,
				() -> ClearArea.region(1, 2).add(new ClearArea.Offset(0, 0, 0)));
	}
}
