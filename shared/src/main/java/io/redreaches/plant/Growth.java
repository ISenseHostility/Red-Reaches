package io.redreaches.plant;

import io.redreaches.Content;
import io.redreaches.block.SaguaroBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** How the plants of the badlands grow, whether with the land or from a sapling. */
public final class Growth {
	private Growth() {
	}

	/** Whatever a desert plant can put its roots in. */
	public static boolean isSoil(BlockState state) {
		return state.is(BlockTags.SAND) || state.is(BlockTags.DIRT) || state.is(BlockTags.TERRACOTTA) || state.is(Blocks.GRAVEL) || state.is(Blocks.PACKED_MUD) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.GRASS_BLOCK);
	}

	private static boolean isFree(LevelReader level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isAir() || state.is(Content.JUNIPER_LEAVES) || state.is(Content.JUNIPER_SAPLING) || state.is(Blocks.DEAD_BUSH);
	}

	/** A trunk with up to four arms that reach out and then up. */
	public static boolean saguaro(LevelAccessor level, BlockPos root, RandomSource random) {
		if (!isSoil(level.getBlockState(root.below()))) {
			return false;
		}
		int high = 4 + random.nextInt(4);
		for (int up = 0; up <= high + 1; up++) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				if (!level.getBlockState(root.above(up)).isAir() || up > 0 && !level.getBlockState(root.above(up).relative(side)).isAir()) {
					return false;
				}
			}
		}

		List<BlockPos> parts = new ArrayList<>();
		for (int up = 0; up < high; up++) {
			parts.add(root.above(up));
		}
		int first = random.nextInt(4);
		int arms = high < 5 ? random.nextInt(2) : 1 + random.nextInt(3);
		for (int i = 0; i < arms; i++) {
			Direction side = Direction.from2DDataValue(first + i * (arms == 2 ? 2 : 1));
			int from = 2 + random.nextInt(Math.max(1, high - 4));
			BlockPos elbow = root.above(from).relative(side);
			int reach = 1 + random.nextInt(Math.max(1, high - from));
			if (!level.getBlockState(elbow.below()).isAir()) {
				continue;
			}
			for (int up = 0; up <= reach; up++) {
				parts.add(elbow.above(up));
			}
		}
		for (BlockPos part : parts) {
			BlockState state = Content.SAGUARO.defaultBlockState();
			for (Direction side : Direction.values()) {
				boolean trunk = side.getAxis().isVertical() || part.getX() == root.getX() && part.getZ() == root.getZ() || part.relative(side).getX() == root.getX() && part.relative(side).getZ() == root.getZ() && !parts.contains(part.below());
				state = state.setValue(SaguaroBlock.side(side), trunk && parts.contains(part.relative(side)) && (side.getAxis().isVertical() || isElbow(parts, root, part, side)));
			}
			if (part.equals(root)) {
				state = state.setValue(SaguaroBlock.side(Direction.DOWN), true);
			}
			boolean top = !parts.contains(part.above());
			level.setBlock(part, state.setValue(SaguaroBlock.BLOOMING, top && random.nextInt(3) == 0), Block.UPDATE_CLIENTS);
		}
		return true;
	}

	/** Arms only touch the trunk at their lowest part. */
	private static boolean isElbow(List<BlockPos> parts, BlockPos root, BlockPos part, Direction side) {
		boolean onTrunk = part.getX() == root.getX() && part.getZ() == root.getZ();
		BlockPos arm = onTrunk ? part.relative(side) : part;
		return !parts.contains(arm.below());
	}

	/** A low, twisted tree with its leaves in flat clouds. */
	public static boolean juniper(LevelAccessor level, BlockPos root, RandomSource random) {
		if (!isSoil(level.getBlockState(root.below()))) {
			return false;
		}
		int high = 3 + random.nextInt(3);
		for (int up = 0; up <= high + 1; up++) {
			if (!isFree(level, root.above(up))) {
				return false;
			}
		}

		List<BlockPos> logs = new ArrayList<>();
		List<BlockPos> crowns = new ArrayList<>();
		Direction lean = Direction.from2DDataValue(random.nextInt(4));
		BlockPos.MutableBlockPos at = root.mutable();
		for (int up = 0; up < high; up++) {
			log(level, at, Direction.Axis.Y, logs);
			if (up > 0 && up < high - 1 && random.nextInt(3) == 0) {
				at.move(lean);
				log(level, at, Direction.Axis.Y, logs);
			}
			at.move(Direction.UP);
		}
		crowns.add(at.below().immutable());
		int branches = 1 + random.nextInt(3);
		for (int i = 0; i < branches; i++) {
			Direction side = Direction.from2DDataValue(lean.get2DDataValue() + 1 + i);
			BlockPos from = logs.get(Math.min(logs.size() - 1, 1 + random.nextInt(high - 1)));
			BlockPos to = from;
			int out = 1 + random.nextInt(2);
			for (int n = 0; n < out; n++) {
				to = to.relative(side);
				log(level, to, side.getAxis(), logs);
			}
			crowns.add(to.above());
		}

		for (BlockPos crown : crowns) {
			int wide = crown.equals(crowns.get(0)) ? 2 : 1 + random.nextInt(2);
			for (int dy = -1; dy <= 1; dy++) {
				double radius = wide + 0.6 - Math.abs(dy) * 0.9;
				for (int dx = -3; dx <= 3; dx++) {
					for (int dz = -3; dz <= 3; dz++) {
						BlockPos leaf = crown.offset(dx, dy, dz);
						if (Math.hypot(dx, dz) < radius + random.nextFloat() * 0.5 && level.getBlockState(leaf).isAir()) {
							int far = logs.stream().mapToInt(log -> log.distManhattan(leaf)).min().orElse(7);
							if (far < 7) {
								level.setBlock(leaf, Content.JUNIPER_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, Math.max(1, far)), 3);
							}
						}
					}
				}
			}
		}
		return true;
	}

	private static void log(LevelAccessor level, BlockPos pos, Direction.Axis axis, List<BlockPos> logs) {
		if (isFree(level, pos)) {
			level.setBlock(pos, Content.JUNIPER_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), 3);
			logs.add(pos.immutable());
		}
	}
}
