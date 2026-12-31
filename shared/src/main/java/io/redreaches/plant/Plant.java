package io.redreaches.plant;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;

/** Grows at a place, or finds that it cannot. */
@FunctionalInterface
public interface Plant {
	boolean grow(WorldGenLevel level, BlockPos pos, RandomSource random);
}
