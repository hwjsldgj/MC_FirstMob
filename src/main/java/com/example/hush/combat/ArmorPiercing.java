package com.example.hush.combat;

/**
 * 部分穿甲的纯数值计算：穿甲点数只保护「未被护甲处理前」的原始伤害中对应的那一份。
 * <p>
 * 原版 {@code applyArmorToDamage} 会把局部变量改写成护甲归约后的值，因此有效穿甲必须
 * 在扣除前按原始伤害封顶并保存；护甲结算后再把这份穿甲原样加回，不能按归约值重新封顶。
 */
public final class ArmorPiercing {
	private ArmorPiercing() {
	}

	/** 本次伤害实际可穿甲的点数：按原始总伤害封顶，非法值按 0 处理。 */
	public static float effective(float piercing, float originalDamage) {
		if (!Float.isFinite(piercing) || !Float.isFinite(originalDamage)) {
			return 0.0F;
		}
		return Math.min(Math.max(0.0F, piercing), Math.max(0.0F, originalDamage));
	}

	/** 交给护甲公式的剩余伤害；有效穿甲已经按原始总伤害封顶。 */
	public static float armorSubject(float originalDamage, float effectivePiercing) {
		return Math.max(0.0F, originalDamage - effectivePiercing);
	}

	/** 护甲归约完成后加回穿甲；加回值来自护甲结算前保存的有效穿甲，而不是归约结果。 */
	public static float restore(float armoredDamage, float effectivePiercing) {
		return armoredDamage + effectivePiercing;
	}
}
