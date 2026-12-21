package com.example.hush.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 部分穿甲的数值拆分：有效穿甲必须在护甲归约前确定，不能被归约后的值再次封顶。 */
class ArmorPiercingTest {
	private static final float EPSILON = 1.0E-6F;

	@Test
	@DisplayName("有效穿甲按原始总伤害封顶，并拒绝负值与非有限值")
	void effectiveIsCappedAndSanitized() {
		assertEquals(3.0F, ArmorPiercing.effective(3.0F, 5.0F), EPSILON);
		assertEquals(5.0F, ArmorPiercing.effective(7.0F, 5.0F), EPSILON);
		assertEquals(3.0F, ArmorPiercing.effective(3.0F, 3.0F), EPSILON);
		assertEquals(0.0F, ArmorPiercing.effective(-2.0F, 5.0F), EPSILON);
		assertEquals(0.0F, ArmorPiercing.effective(Float.NaN, 5.0F), EPSILON);
		assertEquals(0.0F, ArmorPiercing.effective(3.0F, Float.POSITIVE_INFINITY), EPSILON);
	}

	@Test
	@DisplayName("无甲时阶段 3 口水 5 点 / 穿甲 3 点完整结算为 5 点")
	void unarmoredSpitRestoresFullDamage() {
		float original = 5.0F;
		float piercing = ArmorPiercing.effective(3.0F, original);
		float armorSubject = ArmorPiercing.armorSubject(original, piercing);
		assertEquals(2.0F, armorSubject, EPSILON);
		assertEquals(5.0F, ArmorPiercing.restore(armorSubject, piercing), EPSILON);
	}

	@Test
	@DisplayName("有甲时只把原始伤害中不属于穿甲的部分交给护甲归约")
	void armoredPartIsReducedButRestoreKeepsPreArmorPiercing() {
		float original = 6.0F;
		float piercing = ArmorPiercing.effective(4.0F, original);
		float armorSubject = ArmorPiercing.armorSubject(original, piercing);
		// 剩余 2 点被护甲减到 0.4；加回的仍是护甲结算前保存的 4 点，而不是 min(4, 0.4)。
		float armoredResult = 0.4F;
		assertEquals(4.4F, ArmorPiercing.restore(armoredResult, piercing), EPSILON);
	}

	@Test
	@DisplayName("穿甲不小于总伤害时全部伤害不参与护甲，且总伤害不被抬高")
	void fullPiercingIsNotInflated() {
		float original = 4.0F;
		float piercing = ArmorPiercing.effective(9.0F, original);
		float armorSubject = ArmorPiercing.armorSubject(original, piercing);
		assertEquals(0.0F, armorSubject, EPSILON);
		assertEquals(4.0F, ArmorPiercing.restore(0.0F, piercing), EPSILON);
	}

	@Test
	@DisplayName("负伤害不会产生负穿甲，零穿甲不改变护甲结果")
	void negativeAndZeroBoundaries() {
		float piercing = ArmorPiercing.effective(3.0F, -5.0F);
		assertEquals(0.0F, piercing, EPSILON);
		assertEquals(0.0F, ArmorPiercing.armorSubject(-5.0F, piercing), EPSILON);
		assertEquals(2.5F, ArmorPiercing.restore(2.5F, ArmorPiercing.effective(0.0F, 8.0F)), EPSILON);
	}
}
