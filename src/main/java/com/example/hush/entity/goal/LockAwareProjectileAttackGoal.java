package com.example.hush.entity.goal;

import com.example.hush.entity.YaoYongshouEntity;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ProjectileAttackGoal;

/** Boss 阶段的走位/攻击由实体统一接管，原版远程 AI 只负责盯着目标。 */
public class LockAwareProjectileAttackGoal extends ProjectileAttackGoal {
	private final YaoYongshouEntity yao;

	public LockAwareProjectileAttackGoal(YaoYongshouEntity yao, double speed, int attackInterval, float range) {
		super(yao, speed, attackInterval, range);
		this.yao = yao;
	}

	/** 冲刺禁用一切攻击；无伤声波只放声波、不走近也不吐口水。 */
	private boolean attackDisabled() {
		return this.yao.isDashing() || this.yao.isSonicBarrageActive();
	}

	@Override
	public boolean canStart() {
		return !this.attackDisabled() && super.canStart();
	}

	@Override
	public boolean shouldContinue() {
		return !this.attackDisabled() && super.shouldContinue();
	}

	@Override
	public void tick() {
		if (this.attackDisabled()) {
			return;
		}
		// Boss 阶段的走位与攻击由实体自己接管，只留视线
		if (!this.yao.isBossForm()) {
			super.tick();
			return;
		}
		LivingEntity target = this.yao.getTarget();
		if (target != null) {
			this.yao.getLookControl().lookAt(target, 30.0F, 30.0F);
		}
	}
}
