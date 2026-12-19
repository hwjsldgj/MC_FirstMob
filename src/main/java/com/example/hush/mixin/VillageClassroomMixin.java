package com.example.hush.mixin;

import java.util.ArrayList;
import java.util.List;

import com.example.hush.Hush;
import com.example.hush.spawn.ClassroomPolicy;
import com.example.hush.spawn.ClassroomStructure;

import net.minecraft.registry.Registry;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 让普通平原村庄按村庄级概率生成且最多生成一间教室。
 * <p>原版 {@code houses.json} 只能按权重反复抽取，无法保证「每村 80%、最多一间」；
 * 所以不覆盖它，而是在每个村庄的 {@code StructurePoolGenerator} 抽取主池候选时介入：
 * 每个生成器（即每个村庄）只掷一次 80%，命中且尚未建成时把教室插到候选首位，
 * 让原版放置/碰撞逻辑照常尝试；放不下就自然落到下一个候选，并在后续房屋槽位继续尝试。
 * <p>只在主池恰为普通平原村庄房屋池时生效：僵尸村庄与其他群系走各自的池，不会被插入。
 */
@Mixin(targets = "net.minecraft.structure.pool.StructurePoolBasedGenerator$StructurePoolGenerator")
public abstract class VillageClassroomMixin {
	/** 诊断日志开关：默认关闭，排查时用系统属性 {@code -Dhush.debug=true} 打开（与实体调试共用）。 */
	@Unique
	private static final boolean DEBUG = Boolean.getBoolean("hush.debug");

	@Shadow
	@Final
	private Registry<StructurePool> registry;

	@Shadow
	@Final
	private List<? super PoolStructurePiece> children;

	/** 每村庄一份判定与建成状态；生成器实例随单次村庄生成创建，不跨村庄共享。 */
	@Unique
	private ClassroomPolicy hush$classroomPolicy;

	/**
	 * 重定向主池的候选列表（generatePiece 中该调用的 ordinal 0）。
	 * 重定向里仍调用原版 {@code getElementIndicesInRandomOrder} 完成洗牌，只在目标池上增删教室。
	 */
	@Redirect(
			method = "generatePiece",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/structure/pool/StructurePool;getElementIndicesInRandomOrder(Lnet/minecraft/util/math/random/Random;)Ljava/util/List;",
					ordinal = 0
			)
	)
	private List<StructurePoolElement> hush$offerClassroom(StructurePool pool, Random random) {
		List<StructurePoolElement> candidates = pool.getElementIndicesInRandomOrder(random);
		if (pool != this.registry.get(ClassroomStructure.PLAINS_HOUSES_POOL)) {
			return candidates;
		}

		ClassroomPolicy policy = this.hush$classroomPolicy;
		if (policy == null) {
			policy = new ClassroomPolicy();
			this.hush$classroomPolicy = policy;
		}
		if (policy.isUndecided()) {
			int roll = random.nextInt(ClassroomPolicy.ROLL_BOUND);
			policy.decide(roll);
			hush$debug("village roll={} -> {} (chance={}%)", roll, policy.shouldOffer() ? "generate" : "skip",
					ClassroomPolicy.CHANCE_PERCENT);
		}
		if (!policy.shouldOffer()) {
			return candidates;
		}

		// 上一轮候选可能已经被原版碰撞检查接受；先按引用确认，确认后永远不再提供。
		if (this.hush$hasClassroom()) {
			policy.markBuilt();
			hush$debug("classroom accepted; no more offers for this village");
			return candidates;
		}

		hush$debug("offering classroom as first candidate");
		List<StructurePoolElement> withClassroom = new ArrayList<>(candidates.size() + 1);
		withClassroom.add(ClassroomStructure.element());
		withClassroom.addAll(candidates);
		return withClassroom;
	}

	@Unique
	private boolean hush$hasClassroom() {
		StructurePoolElement classroom = ClassroomStructure.element();
		for (Object piece : this.children) {
			if (piece instanceof PoolStructurePiece poolPiece && poolPiece.getPoolElement() == classroom) {
				return true;
			}
		}
		return false;
	}

	@Unique
	private static void hush$debug(String message, Object... args) {
		if (DEBUG) {
			Hush.LOGGER.info("[Classroom] " + message, args);
		}
	}
}
