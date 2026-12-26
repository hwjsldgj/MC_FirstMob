package com.example.hush.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.TagKey;

/**
 * 处决声波伤害源：死亡提示使用 hush:yao_judgment。
 */
public class YaoJudgmentDamageSource extends DamageSource {
	public YaoJudgmentDamageSource(RegistryEntry<DamageType> type, Entity source, Entity attacker) {
		super(type, source, attacker);
	}

	@Override
	public boolean isIn(TagKey<DamageType> tag) {
		return tag == DamageTypeTags.BYPASSES_ARMOR || tag == DamageTypeTags.BYPASSES_ENCHANTMENTS
				|| tag == DamageTypeTags.BYPASSES_INVULNERABILITY || super.isIn(tag);
	}
}
