package com.example.hush.spawn;

import com.example.hush.Hush;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.util.Identifier;

/**
 * 教室模板与它要插入的原版池元素。
 * <p>教室不是独立的 {@code worldgen/structure}，而是平原村庄房屋池里的一个模板；
 * 它只在普通平原村庄（非僵尸村庄）抽取 {@link #PLAINS_HOUSES_POOL} 时由 Mixin 提供。
 */
public final class ClassroomStructure {
	/** 模板路径：{@code data/hush/structure/classroom.nbt}。用户之后可直接用自己制作的 NBT 覆盖。 */
	public static final String TEMPLATE_PATH = "classroom";
	/** 普通平原村庄的房屋池；僵尸村庄用的是 {@code village/plains/zombie/houses}，不会经过这里。 */
	public static final RegistryKey<StructurePool> PLAINS_HOUSES_POOL =
			RegistryKey.of(RegistryKeys.TEMPLATE_POOL, Identifier.ofVanilla("village/plains/houses"));

	/**
	 * 教室池元素：无额外处理器、刚性投影，和原版普通房屋同一类 {@code legacy_single_pool_element}，
	 * 这样既保留原版房屋的放置方式，也能在存档里通过模板 ID {@code hush:classroom} 识别。
	 */
	private static final StructurePoolElement CLASSROOM = StructurePoolElement
			.ofLegacySingle(Hush.id(TEMPLATE_PATH).toString())
			.apply(StructurePool.Projection.RIGID);

	/** 本次生成临时插入房屋池候选列表的教室元素（单例，便于按引用确认它已被接受）。 */
	public static StructurePoolElement element() {
		return CLASSROOM;
	}

	private ClassroomStructure() {
	}
}
