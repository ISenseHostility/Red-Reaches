package io.redreaches.plant;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Lets one of our plants come up by itself while the world is made. */
public final class Growing implements Feature {
	private final Plant plant;
	private final MapCodec<Growing> codec = MapCodec.unit(this);

	public Growing(Plant plant) {
		this.plant = plant;
	}

	@Override
	public MapCodec<Growing> codec() {
		return this.codec;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos) {
		return this.plant.grow(level, pos, random);
	}
}
