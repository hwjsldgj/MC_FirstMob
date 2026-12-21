package com.example.hush.mixin;

import com.example.hush.combat.ArmorPiercing;
import com.example.hush.entity.YaoArmorPiercingDamageSource;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让「N 点无视护甲」只把 N 点排除在护甲减伤之外，其余伤害照常过护甲：
 * 先把入场伤害减去穿刺值，走完原版护甲公式后，再把穿刺值原样加回。
 * 这样抗性、保护、吸收等后续结算仍由原版处理，且只触发一次受伤事件。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityArmorMixin {
	/**
	 * 本次调用在护甲结算前保存的有效穿甲值。方法的 {@code amount} 局部量会被原版改写为
	 * 护甲归约后的值，不能拿它反推穿甲；每次进入 HEAD 都覆盖、RETURN 读完即清零。
	 */
	@Unique
	private float hush$effectivePiercing;

	@ModifyVariable(method = "applyArmorToDamage", at = @At("HEAD"), argsOnly = true)
	private float hush$excludePiercingFromArmor(float amount, DamageSource source) {
		if (source instanceof YaoArmorPiercingDamageSource piercingSource) {
			this.hush$effectivePiercing = ArmorPiercing.effective(piercingSource.getPiercing(), amount);
			return ArmorPiercing.armorSubject(amount, this.hush$effectivePiercing);
		}
		this.hush$effectivePiercing = 0.0F;
		return amount;
	}

	@Inject(method = "applyArmorToDamage", at = @At("RETURN"), cancellable = true)
	private void hush$addPiercingBack(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
		float piercing = this.hush$effectivePiercing;
		this.hush$effectivePiercing = 0.0F;
		if (piercing > 0.0F) {
			cir.setReturnValue(ArmorPiercing.restore(cir.getReturnValue(), piercing));
		}
	}
}
