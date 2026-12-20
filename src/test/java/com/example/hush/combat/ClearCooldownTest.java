package com.example.hush.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ClearCooldownTest {
	@Test
	void bossClearHasFortyFiveSecondCooldown() {
		ClearCooldown cooldown = new ClearCooldown();
		assertEquals(900, ClearCooldown.TICKS);
		assertTrue(cooldown.tryBoss(1000L));
		assertEquals(1900L, cooldown.bossReadyAt());
		assertFalse(cooldown.tryBoss(1899L));
		assertEquals(1900L, cooldown.bossReadyAt(), "冷却中跳过不应推迟冷却");
		assertTrue(cooldown.tryBoss(1900L));
		assertEquals(2800L, cooldown.bossReadyAt());
	}

	@Test
	void phase4AndBossCooldownsAreIndependent() {
		ClearCooldown cooldown = new ClearCooldown();
		assertTrue(cooldown.tryBoss(0L));
		assertEquals(900L, cooldown.bossReadyAt());
		assertEquals(Long.MIN_VALUE, cooldown.phase4ReadyAt());
		assertTrue(cooldown.tryPhase4(100L), "Boss 冷却中不影响阶段 4 清场");
		assertEquals(1000L, cooldown.phase4ReadyAt());
		assertFalse(cooldown.tryBoss(500L));
		assertEquals(900L, cooldown.bossReadyAt());
		assertTrue(cooldown.tryBoss(900L));
		assertEquals(1800L, cooldown.bossReadyAt());
		assertFalse(cooldown.tryPhase4(999L));
		assertEquals(1000L, cooldown.phase4ReadyAt());
		assertTrue(cooldown.tryPhase4(1000L));
		assertEquals(1900L, cooldown.phase4ReadyAt());
	}

	@Test
	void simultaneousBossEntryCanConsumeBothIndependently() {
		ClearCooldown cooldown = new ClearCooldown();
		assertTrue(cooldown.tryBoss(50L));
		assertTrue(cooldown.tryPhase4(50L));
		assertEquals(950L, cooldown.bossReadyAt());
		assertEquals(950L, cooldown.phase4ReadyAt());
		assertFalse(cooldown.tryBoss(51L));
		assertFalse(cooldown.tryPhase4(51L));
	}
}
