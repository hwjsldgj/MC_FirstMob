package com.example.hush.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class SonicBarrageTest {
	private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-000000000001");
	private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-000000000002");

	@Test
	void noTargetNeverActivates() {
		SonicBarrage barrage = new SonicBarrage();
		for (int i = 0; i < SonicBarrage.NO_DAMAGE_TICKS * 2; i++) {
			assertFalse(barrage.advance());
		}
		assertFalse(barrage.isActive());
		assertEquals(0, barrage.noDamageTicks());
	}

	@Test
	void activatesExactlyAtSixtySeconds() {
		SonicBarrage barrage = new SonicBarrage();
		barrage.observe(ALICE);
		for (int i = 1; i < SonicBarrage.NO_DAMAGE_TICKS; i++) {
			assertFalse(barrage.advance(), "第 " + i + " tick 不应触发");
		}
		assertEquals(SonicBarrage.NO_DAMAGE_TICKS - 1, barrage.noDamageTicks());
		assertTrue(barrage.advance(), "第 1200 tick 应触发");
		assertTrue(barrage.isActive());
		assertEquals(SonicBarrage.NO_DAMAGE_TICKS, barrage.noDamageTicks());
		assertEquals(ALICE, barrage.target());
		assertEquals(0, barrage.hits());
	}

	@Test
	void anyActualDamageResetsTimerBeforeActivation() {
		SonicBarrage barrage = new SonicBarrage();
		barrage.observe(ALICE);
		for (int i = 0; i < 700; i++) {
			barrage.advance();
		}
		barrage.onDamageDealt(ALICE, false);
		assertEquals(0, barrage.noDamageTicks());
		for (int i = 1; i < SonicBarrage.NO_DAMAGE_TICKS; i++) {
			assertFalse(barrage.advance());
		}
		assertTrue(barrage.advance());
	}

	@Test
	void damageToAnotherPlayerIsIgnored() {
		SonicBarrage barrage = new SonicBarrage();
		barrage.observe(ALICE);
		for (int i = 0; i < 300; i++) {
			barrage.advance();
		}
		barrage.onDamageDealt(BOB, true);
		assertEquals(300, barrage.noDamageTicks());
		assertEquals(0, barrage.hits());
		assertFalse(barrage.isActive());
	}

	@Test
	void twoActualSonicHitsExitBarrage() {
		SonicBarrage barrage = new SonicBarrage();
		barrage.observe(ALICE);
		for (int i = 0; i < SonicBarrage.NO_DAMAGE_TICKS; i++) {
			barrage.advance();
		}
		assertTrue(barrage.isActive());
		barrage.onDamageDealt(ALICE, true);
		assertEquals(1, barrage.hits());
		assertTrue(barrage.isActive(), "第 1 次实际命中后仍继续声波");
		assertEquals(0, barrage.noDamageTicks());
		for (int i = 0; i < 300; i++) {
			barrage.advance();
		}
		assertTrue(barrage.isActive());
		barrage.onDamageDealt(ALICE, true);
		assertFalse(barrage.isActive(), "第 2 次实际命中后退出");
		assertEquals(0, barrage.hits());
		assertEquals(ALICE, barrage.target(), "退出不等于丢失目标");
	}

	@Test
	void nonSonicActualDamageResetsTimerButDoesNotCount() {
		SonicBarrage barrage = new SonicBarrage();
		barrage.observe(ALICE);
		for (int i = 0; i < SonicBarrage.NO_DAMAGE_TICKS; i++) {
			barrage.advance();
		}
		barrage.onDamageDealt(ALICE, false);
		barrage.onDamageDealt(ALICE, false);
		assertTrue(barrage.isActive());
		assertEquals(0, barrage.hits());
		assertEquals(0, barrage.noDamageTicks());
	}

	@Test
	void sonicDamageBeforeActivationDoesNotCount() {
		SonicBarrage barrage = new SonicBarrage();
		barrage.observe(ALICE);
		barrage.advance();
		barrage.onDamageDealt(ALICE, true);
		barrage.onDamageDealt(ALICE, true);
		assertFalse(barrage.isActive());
		assertEquals(0, barrage.hits());
		assertEquals(0, barrage.noDamageTicks());
	}

	@Test
	void switchingOrLosingTargetClearsEverything() {
		SonicBarrage barrage = new SonicBarrage();
		barrage.observe(ALICE);
		for (int i = 0; i < SonicBarrage.NO_DAMAGE_TICKS; i++) {
			barrage.advance();
		}
		barrage.onDamageDealt(ALICE, true);
		assertEquals(1, barrage.hits());
		barrage.observe(BOB);
		assertFalse(barrage.isActive());
		assertEquals(BOB, barrage.target());
		assertEquals(0, barrage.noDamageTicks());
		assertEquals(0, barrage.hits());

		for (int i = 0; i < 400; i++) {
			barrage.advance();
		}
		barrage.observe(null);
		assertNull(barrage.target());
		assertEquals(0, barrage.noDamageTicks());
		barrage.observe(BOB);
		assertEquals(0, barrage.noDamageTicks(), "重新锁定从 0 开始计");
	}

	@Test
	void observingSameTargetDoesNotResetTimer() {
		SonicBarrage barrage = new SonicBarrage();
		barrage.observe(ALICE);
		for (int i = 0; i < 500; i++) {
			barrage.advance();
			barrage.observe(ALICE);
		}
		assertEquals(500, barrage.noDamageTicks());
	}

	@Test
	void resetClearsActiveState() {
		SonicBarrage barrage = new SonicBarrage();
		barrage.observe(ALICE);
		for (int i = 0; i < SonicBarrage.NO_DAMAGE_TICKS; i++) {
			barrage.advance();
		}
		barrage.reset();
		assertFalse(barrage.isActive());
		assertNull(barrage.target());
		assertEquals(0, barrage.noDamageTicks());
		assertEquals(0, barrage.hits());
	}

	@Test
	void fiftySecondsEscalatesAndThreeMissesRequestExecution() {
		SonicBarrage barrage = new SonicBarrage();
		barrage.observe(ALICE);
		for (int i = 0; i < SonicBarrage.NO_DAMAGE_TICKS; i++) {
			barrage.advance();
		}
		assertTrue(barrage.isActive());
		assertFalse(barrage.isEscalated());
		for (int i = 0; i < SonicBarrage.ESCALATION_TICKS; i++) {
			barrage.advance();
		}
		assertTrue(barrage.isEscalated());
		assertEquals(2.0F, barrage.damageMultiplier(), 0.0001F);
		barrage.onSonicMiss();
		assertEquals(4.0F, barrage.damageMultiplier(), 0.0001F);
		barrage.onSonicMiss();
		assertEquals(8.0F, barrage.damageMultiplier(), 0.0001F);
		barrage.onSonicMiss();
		assertTrue(barrage.isExecutionPending());
		assertEquals(SonicBarrage.EXECUTION_SHOTS, barrage.noDamageShots());
	}

	@Test
	void actualDamageResetsEscalation() {
		SonicBarrage barrage = new SonicBarrage();
		barrage.observe(ALICE);
		for (int i = 0; i < SonicBarrage.NO_DAMAGE_TICKS + SonicBarrage.ESCALATION_TICKS; i++) {
			barrage.advance();
		}
		assertTrue(barrage.isEscalated());
		barrage.onSonicMiss();
		barrage.onSonicMiss();
		barrage.onDamageDealt(ALICE, false);
		assertFalse(barrage.isEscalated());
		assertFalse(barrage.isExecutionPending());
		assertEquals(0, barrage.noDamageShots());
		assertEquals(1.0F, barrage.damageMultiplier(), 0.0001F);
	}
}
