package com.example.hush.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ClassroomPolicyTest {
	@Test
	void chanceIsExactlyEightyOutOfOneHundredRolls() {
		int selected = 0;
		for (int roll = 0; roll < ClassroomPolicy.ROLL_BOUND; roll++) {
			ClassroomPolicy policy = new ClassroomPolicy();
			if (policy.decide(roll)) {
				selected++;
			}
		}
		assertEquals(80, ClassroomPolicy.CHANCE_PERCENT);
		assertEquals(80, selected, "[0,100) 内应恰有 80 个值命中");
	}

	@Test
	void boundaryRollsFollowChancePercent() {
		assertTrue(new ClassroomPolicy().decide(0));
		assertTrue(new ClassroomPolicy().decide(ClassroomPolicy.CHANCE_PERCENT - 1));
		assertFalse(new ClassroomPolicy().decide(ClassroomPolicy.CHANCE_PERCENT));
		assertFalse(new ClassroomPolicy().decide(ClassroomPolicy.ROLL_BOUND - 1));
	}

	@Test
	void outOfRangeRollsAreRejected() {
		assertThrows(IllegalArgumentException.class, () -> new ClassroomPolicy().decide(-1));
		assertThrows(IllegalArgumentException.class, () -> new ClassroomPolicy().decide(ClassroomPolicy.ROLL_BOUND));
	}

	@Test
	void villageOnlyRollsOnce() {
		ClassroomPolicy lucky = new ClassroomPolicy();
		assertTrue(lucky.decide(0));
		assertTrue(lucky.decide(99), "重复调用应保留第一次命中结果，而不是按新随机数改判");
		assertFalse(lucky.isUndecided());

		ClassroomPolicy unlucky = new ClassroomPolicy();
		assertFalse(unlucky.decide(99));
		assertFalse(unlucky.decide(0), "重复调用应保留第一次未命中结果");
	}

	@Test
	void selectedVillageOffersAtMostOnceUntilBuilt() {
		ClassroomPolicy policy = new ClassroomPolicy();
		assertTrue(policy.decide(0));
		assertTrue(policy.shouldOffer());
		assertFalse(policy.isBuilt());
		policy.markBuilt();
		assertTrue(policy.isBuilt());
		assertFalse(policy.shouldOffer(), "教室建成后不得再次提供");
		policy.markBuilt();
		assertFalse(policy.shouldOffer(), "重复记录建成不应重新打开提供开关");
	}

	@Test
	void rejectedVillageNeverOffersOrMarksBuilt() {
		ClassroomPolicy policy = new ClassroomPolicy();
		assertFalse(policy.decide(ClassroomPolicy.CHANCE_PERCENT));
		assertFalse(policy.shouldOffer());
		assertThrows(IllegalStateException.class, policy::markBuilt);
		assertFalse(policy.isBuilt());
	}
}
