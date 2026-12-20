package com.example.hush.combat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 入场清场的纯几何：区域以「支撑块」为原点（脚下碰撞箱底面正下方那一格），
 * 中心在其上方第 3/4 格，5×5×5 / 7×7×7 的竖直范围都从支撑块上方第 1 层开始，不含支撑块本身。
 */
public final class ClearArea {
	/** 进入 Boss 形态：5×5×5 的半边长与中心相对支撑块的高度。 */
	public static final int BOSS_HALF_EXTENT = 2;
	public static final int BOSS_CENTER_ABOVE_SUPPORT = 3;
	/** 进入阶段 4：7×7×7 的半边长与中心相对支撑块的高度。 */
	public static final int PHASE4_HALF_EXTENT = 3;
	public static final int PHASE4_CENTER_ABOVE_SUPPORT = 4;

	/** 进入 Boss 清场的 125 个相对支撑块偏移。 */
	public static final List<Offset> BOSS_REGION = region(BOSS_HALF_EXTENT, BOSS_CENTER_ABOVE_SUPPORT);
	/** 进入阶段 4 清场的 343 个相对支撑块偏移。 */
	public static final List<Offset> PHASE4_REGION = region(PHASE4_HALF_EXTENT, PHASE4_CENTER_ABOVE_SUPPORT);

	private ClearArea() {
	}

	/**
	 * 生成立方体区域的相对偏移（相对支撑块）：x/z 为 ±halfExtent，y 为
	 * {@code centerAboveSupport - halfExtent .. centerAboveSupport + halfExtent}（含两端）。
	 */
	public static List<Offset> region(int halfExtent, int centerAboveSupport) {
		if (halfExtent < 0) {
			throw new IllegalArgumentException("halfExtent must be >= 0: " + halfExtent);
		}
		List<Offset> offsets = new ArrayList<>();
		int minY = centerAboveSupport - halfExtent;
		int maxY = centerAboveSupport + halfExtent;
		for (int dy = minY; dy <= maxY; dy++) {
			for (int dz = -halfExtent; dz <= halfExtent; dz++) {
				for (int dx = -halfExtent; dx <= halfExtent; dx++) {
					offsets.add(new Offset(dx, dy, dz));
				}
			}
		}
		return Collections.unmodifiableList(offsets);
	}

	/** 相对支撑块的方块坐标偏移。 */
	public record Offset(int x, int y, int z) {
	}
}
