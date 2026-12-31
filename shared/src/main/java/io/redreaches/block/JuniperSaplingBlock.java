package io.redreaches.block;

import io.redreaches.plant.Growth;
import io.redreaches.platform.Sprout;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class JuniperSaplingBlock extends Sprout {
	public JuniperSaplingBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return Growth.isSoil(level.getBlockState(pos.below()));
	}

	@Override
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.getMaxLocalRawBrightness(pos.above()) >= 9 && random.nextInt(14) == 0) {
			this.grow(level, pos, random);
		}
	}

	@Override
	protected void grow(ServerLevel level, BlockPos pos, RandomSource random) {
		BlockState sapling = level.getBlockState(pos);
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), 4);
		if (!Growth.juniper(level, pos, random)) {
			level.setBlock(pos, sapling, 4);
		}
	}
}
