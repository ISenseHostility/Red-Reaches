package io.redreaches.block;

import io.redreaches.plant.Growth;
import io.redreaches.platform.PlainBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Anything small that makes do with sand and rock. */
public class DesertPlantBlock extends PlainBlock {
	private final VoxelShape shape;

	public DesertPlantBlock(BlockBehaviour.Properties properties, int wide, int high) {
		super(properties);
		int from = (16 - wide) / 2;
		this.shape = Block.box(from, 0, from, 16 - from, high, 16 - from);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return this.shape;
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return Growth.isSoil(level.getBlockState(pos.below()));
	}
}
