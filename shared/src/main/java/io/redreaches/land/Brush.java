package io.redreaches.land;

import io.redreaches.platform.Game;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Changes the world one chunk at a time: whatever lies outside of it is quietly left out, and drawn with its own chunk. */
public final class Brush {
	public static final BlockState AIR = Blocks.AIR.defaultBlockState();

	private final WorldGenLevel level;
	private final BoundingBox box;
	private final Layers layers;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

	public Brush(WorldGenLevel level, BoundingBox box) {
		this.level = level;
		this.box = box;
		this.layers = Game.layers(level.getLevel());
	}

	public WorldGenLevel level() {
		return this.level;
	}

	public BoundingBox box() {
		return this.box;
	}

	public boolean holds(int x, int y, int z) {
		return x >= this.box.minX() && x <= this.box.maxX() && z >= this.box.minZ() && z <= this.box.maxZ() && y >= this.box.minY() && y <= this.box.maxY();
	}

	/** The colour the rock has at this height, the same as in the badlands around it. */
	public BlockState rock(int x, int y, int z) {
		return this.layers.redreaches$layer(x, y, z);
	}

	public BlockState get(int x, int y, int z) {
		return this.level.getBlockState(this.pos.set(x, y, z));
	}

	public boolean isSolid(int x, int y, int z) {
		BlockState state = this.get(x, y, z);
		return !state.isAir() && state.getFluidState().isEmpty() && state.isSolid();
	}

	public void set(int x, int y, int z, BlockState state) {
		if (!this.holds(x, y, z)) {
			return;
		}

		this.pos.set(x, y, z);
		this.level.setBlock(this.pos, state, Block.UPDATE_CLIENTS);
		if (state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof StairBlock) {
			// Joins up with its neighbours once those are all there.
			Game.joinLater(this.level, this.pos);
		}
	}

	public void clear(int x, int y, int z) {
		if (this.holds(x, y, z) && !this.get(x, y, z).isAir()) {
			this.set(x, y, z, AIR);
			this.loosen(x - 1, y, z);
			this.loosen(x + 1, y, z);
			this.loosen(x, y, z - 1);
			this.loosen(x, y, z + 1);
		}
	}

	/** The chunk next door may be done already, with lichen or vines on what has just gone. */
	private void loosen(int x, int y, int z) {
		if (this.holds(x, y, z)) {
			return;
		}

		BlockState there = this.get(x, y, z);
		if ((there.getBlock() instanceof MultifaceBlock || there.getBlock() instanceof VineBlock) && !there.canSurvive(this.level, this.pos)) {
			this.level.setBlock(this.pos, there.getFluidState().createLegacyBlock(), Block.UPDATE_CLIENTS);
		}
	}

	/** The highest block of the land as it was before anything was built. */
	public int ground(int x, int z) {
		return this.level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
	}

	/** Turns bare stone, soil and holes into layered rock, and leaves everything else alone. */
	public void dress(int x, int y, int z, boolean fill) {
		if (!this.holds(x, y, z)) {
			return;
		}

		BlockState there = this.get(x, y, z);
		if (there.isAir() || !there.getFluidState().isEmpty() ? fill : there.is(Blocks.STONE) || there.is(Blocks.DEEPSLATE) || there.is(Blocks.DIRT) || there.is(Blocks.GRANITE) || there.is(Blocks.DIORITE) || there.is(Blocks.ANDESITE) || there.is(Blocks.GRAVEL) || there.is(Blocks.TUFF)) {
			this.set(x, y, z, this.rock(x, y, z));
		}
	}
}
