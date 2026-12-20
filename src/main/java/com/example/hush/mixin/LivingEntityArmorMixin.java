package com.example.hush.mixin;

import com.example.hush.entity.YaoArmorPiercingDamageSource;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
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
	@ModifyVariable(method = "applyArmorToDamage", at = @At("HEAD"), argsOnly = true)
	private float hush$excludePiercingFromArmor(float amount, DamageSource source) {
		if (source instanceof YaoArmorPiercingDamageSource piercingSource) {
			// 先记录入场原始伤害：@ModifyVariable 之后 amount 会变成扣掉穿甲后的值，
			// RETURN 若拿被改小的 amount 去封顶，穿甲大于剩余伤害时会被截短（如 18 点中 10 穿甲只剩 16 点）。
			piercingSource.captureArmorInput(amount);
			return Math.max(0.0F, amount - hush$effectivePiercing(piercingSource, amount));
		}
		return amount;
	}

	@Inject(method = "applyArmorToDamage", at = @At("RETURN"), cancellable = true)
	private void hush$addPiercingBack(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
		if (source instanceof YaoArmorPiercingDamageSource piercingSource) {
			float originalAmount = piercingSource.capturedArmorInput(amount);
			float piercing = hush$effectivePiercing(piercingSource, originalAmount);
			if (piercing > 0.0F) {
				cir.setReturnValue(cir.getReturnValue() + piercing);
			}
		}
	}

	/** 穿甲不能超过本次伤害，也不能是负值或非有限值，否则会把总伤害抬高。 */
	private static float hush$effectivePiercing(YaoArmorPiercingDamageSource source, float amount) {
		float piercing = source.getPiercing();
		if (!Float.isFinite(piercing) || !Float.isFinite(amount)) {
			return 0.0F;
		}
		return Math.min(Math.max(0.0F, piercing), Math.max(0.0F, amount));
	}
}
