package com.example.hush.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.entry.RegistryEntry;

/**
 * 带「部分无视护甲」的伤害源：其中 {@link #getPiercing()} 点伤害不参与护甲减伤，
 * 其余照常结算护甲、抗性与保护。由 {@code LivingEntityArmorMixin} 在
 * {@code LivingEntity#applyArmorToDamage} 里拆开处理。
 */
public class YaoArmorPiercingDamageSource extends DamageSource {
	private final float piercing;
	/**
	 * 本次护甲结算入场的原始伤害，由 {@code LivingEntityArmorMixin} 在 HEAD 记录。
	 * 穿甲在 HEAD 已从 amount 中扣除，RETURN 必须按原始伤害封顶再加回，否则穿甲大于剩余伤害时会被少加。
	 */
	private float armorInput = Float.NaN;

	public YaoArmorPiercingDamageSource(RegistryEntry<DamageType> type, Entity source, Entity attacker,
			float piercing) {
		super(type, source, attacker);
		this.piercing = Math.max(0.0F, piercing);
	}

	public float getPiercing() {
		return this.piercing;
	}

	/** 记录进入护甲公式前的原始伤害（每次伤害源只结算一个目标）。 */
	public void captureArmorInput(float amount) {
		this.armorInput = amount;
	}

	/** 取进入护甲公式前的原始伤害；未被 Mixin 记录时退回调用方给的 amount。 */
	public float capturedArmorInput(float fallback) {
		return Float.isNaN(this.armorInput) ? fallback : this.armorInput;
	}
}
