package io.redreaches.land;

import io.redreaches.Tints;
import io.redreaches.Content;
import io.redreaches.platform.Game;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jspecify.annotations.Nullable;

/** One street, a bell at one end of it, and a graveyard at the other. Nobody lives here, but it is not quite empty. */
final class GhostTown implements Site.Plan {
	private static final int LONG = 29;
	private static final int DEEP = 18;
	private static final int EDGE = 8;

	@Override
	public @Nullable Plot scout(Ground ground, int x, int z, RandomSource random) {
		if (!ground.isBadlands(x, z)) {
			return null;
		}
		int turn = random.nextInt(4);
		for (int a = -2; a <= 2; a++) {
			for (int d = -2; d <= 2; d++) {
				if (!ground.isBadlands(x + (turn % 2 == 0 ? a * 14 : d * 9), z + (turn % 2 == 0 ? d * 9 : a * 14))) {
					return null;
				}
			}
		}
		// Most places are far too steep, and a few heights are enough to tell.
		int middle = ground.height(x, z);
		if (Math.abs(ground.height(x + 28, z) - middle) > 13 || Math.abs(ground.height(x - 28, z) - middle) > 13) {
			return null;
		}
		int[] heights = new int[13];
		int n = 0;
		for (int a = -2; a <= 2; a++) {
			// Every other one, like the black fields of a chessboard.
			for (int d = -2 + Math.floorMod(a, 2); d <= 2; d += 2) {
				heights[n++] = ground.height(x + (turn % 2 == 0 ? a * 14 : d * 9), z + (turn % 2 == 0 ? d * 9 : a * 14));
			}
		}
		java.util.Arrays.sort(heights);
		int level = heights[6];
		if (heights[1] <= ground.sea() || heights[11] - heights[1] > 13) {
			return null;
		}
		return new Plot(Site.GHOST_TOWN, new BlockPos(x, level, z), turn, 0, random.nextLong());
	}

	@Override
	public int[] reach(Plot plot) {
		int a = LONG + EDGE;
		int d = DEEP + EDGE;
		return plot.isTurned() ? new int[] {d, 14, 26, a} : new int[] {a, 14, 26, d};
	}

	@Override
	public void build(Plot plot, Brush brush) {
		Grain grain = new Grain(plot.seed());
		BlockPos at = plot.at();
		Frame town = new Frame(brush, at.getX(), at.getY() + 1, at.getZ(), plot.turn());
		this.level(plot, brush, grain);

		// Three lots on each side, in an order of their own in every town.
		int order = grain.pick(1, 0, 5);
		int[][] orders = {{0, 1, 2, 3, 4, 5}, {3, 0, 5, 1, 2, 4}, {4, 2, 0, 5, 1, 3}, {2, 5, 1, 0, 3, 4}, {5, 3, 4, 2, 0, 1}, {1, 4, 3, 5, 2, 0}};
		for (int lot = 0; lot < 6; lot++) {
			boolean near = lot < 3;
			int from = -21 + (lot % 3) * 14;
			House house = new House(near ? town.at(from, 0, 4, 0) : town.at(from + 12, 0, -4, 2), new Grain(plot.seed() + lot));
			switch (orders[order][lot]) {
				case 0 -> house.saloon();
				case 1 -> house.bank();
				case 2 -> house.sheriff();
				case 3 -> house.store();
				case 4 -> house.stable();
				default -> house.home();
			}
		}
		this.bell(town.at(25, 0, 0, 0));
		this.tower(town.at(22, 0, 9, 0), grain);
		this.graves(town.at(-28, 0, 0, 0), grain);
		this.street(town, grain);
	}

	/** A town needs level ground. Around its edge the land slopes back to where it was. */
	private void level(Plot plot, Brush brush, Grain grain) {
		int level = plot.at().getY();
		for (int x = brush.box().minX(); x <= brush.box().maxX(); x++) {
			for (int z = brush.box().minZ(); z <= brush.box().maxZ(); z++) {
				int a = Math.abs(plot.isTurned() ? z - plot.at().getZ() : x - plot.at().getX());
				int d = Math.abs(plot.isTurned() ? x - plot.at().getX() : z - plot.at().getZ());
				double out = Math.hypot(Math.max(0, a - LONG), Math.max(0, d - DEEP));
				if (out > EDGE) {
					continue;
				}

				int ground = brush.ground(x, z);
				int want = (int) Math.round(level + (ground - level) * Grain.ramp(0, EDGE, out));
				for (int y = Math.max(ground + 3, out == 0 ? level + 6 : 0); y > want; y--) {
					brush.clear(x, y, z);
				}
				for (int y = want; y > Math.min(ground, want) - 5; y--) {
					brush.dress(x, y, z, y > ground || y > want - 4);
				}
				if (out == 0 || ground != want) {
					double patch = grain.smooth(x / 5.0, z / 5.0);
					brush.set(x, want, z, (patch > 0.35 ? Blocks.COARSE_DIRT : patch < -0.6 ? Tints.ORANGE_TERRACOTTA : Blocks.RED_SAND).defaultBlockState());
					if (!brush.isSolid(x, want - 1, z)) {
						brush.set(x, want - 1, z, brush.rock(x, want - 1, z));
					}
				}
			}
		}
	}

	private void street(Frame town, Grain grain) {
		for (int a = -24; a <= 27; a++) {
			for (int d = -3; d <= 3; d++) {
				double worn = grain.at(a, 11, d);
				if (worn < 0.75) {
					town.set(a, -1, d, (worn < 0.12 ? Blocks.GRAVEL : worn < 0.5 ? Blocks.PACKED_MUD : Blocks.COARSE_DIRT).defaultBlockState());
				} else if (worn > 0.985 && Math.abs(d) == 3) {
					town.set(a, 0, d, Content.SAGEBRUSH.defaultBlockState());
					town.set(a, -1, d, Blocks.RED_SAND.defaultBlockState());
				}
			}
		}
	}

	private void bell(Frame here) {
		here.fill(-1, -1, -1, 1, -1, 1, Blocks.CUT_RED_SANDSTONE.defaultBlockState());
		for (int side = -1; side <= 1; side += 2) {
			here.fill(0, 0, side, 0, 3, side, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
		}
		here.fill(0, 4, -2, 0, 4, 2, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
		here.set(0, 3, 0, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING).setValue(BellBlock.FACING, Direction.EAST));
	}

	private void tower(Frame here, Grain grain) {
		BlockState leg = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
		for (int a = 0; a <= 4; a += 4) {
			for (int d = 0; d <= 4; d += 4) {
				here.fill(a, 0, d, a, 6, d, leg);
			}
		}
		for (int i = 1; i < 4; i++) {
			for (int side = 0; side <= 4; side += 4) {
				here.set(i, 3, side, Blocks.SPRUCE_FENCE.defaultBlockState());
				here.set(side, 3, i, Blocks.SPRUCE_FENCE.defaultBlockState());
			}
		}
		here.fill(0, 7, 0, 4, 7, 4, Content.WEATHERED_PLANKS.defaultBlockState());
		for (int up = 8; up <= 11; up++) {
			for (int a = 0; a <= 4; a++) {
				for (int d = 0; d <= 4; d++) {
					boolean corner = (a == 0 || a == 4) && (d == 0 || d == 4);
					boolean wall = a == 0 || a == 4 || d == 0 || d == 4;
					if (!corner && wall && !grain.chance(a, up, d, up == 11 ? 0.3 : 0.05)) {
						here.set(a, up, d, (up == 9 ? Blocks.SPRUCE_PLANKS : Content.WEATHERED_PLANKS).defaultBlockState());
					} else if (!corner && !wall && up == 8) {
						here.set(a, up, d, Blocks.MUD.defaultBlockState());
					}
				}
			}
		}
		for (int a = 0; a <= 4; a++) {
			for (int d = 0; d <= 4; d++) {
				if (!grain.chance(a, 12, d, 0.12)) {
					here.set(a, 12, d, Content.WEATHERED_SLAB.defaultBlockState());
				}
			}
		}
		for (int up = 0; up <= 7; up++) {
			here.set(2, up, 0, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
			here.set(2, up, -1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
		}
	}

	private void graves(Frame here, Grain grain) {
		for (int a = -1; a <= 3; a++) {
			for (int d = -8; d <= 8; d++) {
				boolean edge = a == -1 || Math.abs(d) == 8;
				if (edge && !grain.chance(a, 1, d, 0.2)) {
					here.set(a, 0, d, Blocks.SPRUCE_FENCE.defaultBlockState());
				}
			}
		}
		for (int i = 0; i < 5; i++) {
			int d = -6 + i * 3;
			boolean open = i == 2;
			here.set(0, 0, d, open ? Blocks.CHISELED_RED_SANDSTONE.defaultBlockState() : Blocks.SMOOTH_RED_SANDSTONE_SLAB.defaultBlockState());
			if (open) {
				// Dug up from below.
				here.set(1, -1, d, Brush.AIR);
				here.set(2, -1, d, Brush.AIR);
				here.set(1, -2, d, Blocks.COARSE_DIRT.defaultBlockState());
				here.set(2, -2, d, Blocks.COARSE_DIRT.defaultBlockState());
				here.set(1, 0, d + 1, Blocks.COARSE_DIRT.defaultBlockState());
				here.set(0, 1, d, Blocks.CANDLE.defaultBlockState());
			} else {
				here.set(1, -1, d, Blocks.COARSE_DIRT.defaultBlockState());
				here.set(2, -1, d, Blocks.COARSE_DIRT.defaultBlockState());
				if (grain.chance(i, 2, 0, 0.6)) {
					here.set(1, 0, d, Blocks.DEAD_BUSH.defaultBlockState());
				}
			}
		}
	}

	/** One house. The street is in front of it, at deep below zero. Its lot is thirteen wide and thirteen deep. */
	private static final class House {
		private final Frame at;
		private final Grain grain;
		private final BlockState wall;
		private final BlockState trim;

		private House(Frame at, Grain grain) {
			this.at = at;
			this.grain = grain;
			this.wall = (grain.pick(1) < 0.55 ? Content.WEATHERED_PLANKS : grain.pick(1) < 0.8 ? Blocks.SPRUCE_PLANKS : Content.JUNIPER_PLANKS).defaultBlockState();
			this.trim = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
		}

		private void set(int a, int up, int d, BlockState state) {
			this.at.set(a, up, d, state);
		}

		/** Wood that may have rotted away by now. */
		private void old(int a, int up, int d, BlockState state, double gone) {
			if (!this.grain.chance(a, up, d, gone)) {
				this.at.set(a, up, d, state);
			}
		}

		private void loot(int a, int up, int d, String table) {
			if (this.at.holds(a, up, d)) {
				Game.stock(this.at.brush().level(), this.at.pos(a, up, d), "chests/" + table, (long) (this.grain.at(a, up, d) * Long.MAX_VALUE));
			}
		}

		private void chest(int a, int up, int d, Direction facing, String table) {
			this.set(a, up, d, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
			this.loot(a, up, d, table);
		}

		private void barrel(int a, int up, int d, Direction facing, @Nullable String table) {
			this.set(a, up, d, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, facing));
			// Not everything was taken along.
			this.loot(a, up, d, table == null ? "ghost_town_scraps" : table);
		}

		private static BlockState stair(Block block, Direction facing, boolean upsideDown) {
			return block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM);
		}

		private void cobwebs(int a0, int a1, int up, int d0, int d1) {
			for (int a = a0; a <= a1; a++) {
				for (int d = d0; d <= d1; d++) {
					if (this.grain.chance(a, up + 50, d, 0.12) && this.at.holds(a, up, d) && this.at.get(a, up, d).isAir() && this.isCorner(a, up, d)) {
						this.set(a, up, d, Blocks.COBWEB.defaultBlockState());
					}
				}
			}
		}

		/** Whether there is something here for a web to hang on. */
		private boolean isCorner(int a, int up, int d) {
			return !this.at.get(a, up + 1, d).isAir() || !this.at.get(a - 1, up, d).isAir() || !this.at.get(a + 1, up, d).isAir() || !this.at.get(a, up, d - 1).isAir() || !this.at.get(a, up, d + 1).isAir();
		}

		/** Four walls with posts at the corners, a floor, a flat roof, and a tall front that makes it look bigger than it is. */
		private void shell(int a0, int a1, int d1, int high, int front, BlockState wall) {
			for (int a = a0; a <= a1; a++) {
				for (int d = 0; d <= d1; d++) {
					this.set(a, -1, d, Blocks.SPRUCE_PLANKS.defaultBlockState());
					for (int up = 0; up < high; up++) {
						boolean side = a == a0 || a == a1;
						boolean end = d == 0 || d == d1;
						if (side && end) {
							this.set(a, up, d, this.trim);
						} else if (side || end) {
							this.old(a, up, d, wall, up == 0 ? 0 : 0.035);
						} else {
							this.at.clear(a, up, d);
						}
					}
					this.old(a, high, d, (d + (int) this.grain.pick(3, 0, 1)) % 4 == 0 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Content.WEATHERED_PLANKS.defaultBlockState(), 0.07);
				}
			}
			for (int a = a0; a <= a1; a++) {
				for (int up = high; up <= front; up++) {
					boolean shoulder = up == front && (a < a0 + 2 || a > a1 - 2);
					if (!shoulder) {
						this.old(a, up, 0, up == front ? this.trim.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X) : wall, 0.05);
					}
				}
			}
		}

		/** A covered walk along the street. */
		private void porch(int a0, int a1, int high) {
			for (int a = a0; a <= a1; a++) {
				for (int d = -2; d < 0; d++) {
					this.old(a, -1, d, Content.WEATHERED_PLANKS.defaultBlockState(), 0.06);
					this.old(a, high, d, Content.WEATHERED_SLAB.defaultBlockState(), 0.1);
				}
			}
			for (int a : new int[] {a0, (a0 + a1) / 2 + (a1 - a0 > 7 ? 2 : 20), a1}) {
				if (a <= a1) {
					for (int up = 0; up < high; up++) {
						this.set(a, up, -2, Blocks.SPRUCE_FENCE.defaultBlockState());
					}
				}
			}
		}

		private void door(int a, int up, Block door) {
			BlockState state = door.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT).setValue(DoorBlock.OPEN, door != Blocks.IRON_DOOR && this.grain.pick(9) < 0.5);
			this.set(a, up, 0, state.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
			this.set(a, up + 1, 0, state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		}

		private void window(int a, int up) {
			if (this.grain.chance(a, up, 60, 0.45)) {
				this.at.clear(a, up, 0);
			} else {
				this.set(a, up, 0, Blocks.GLASS_PANE.defaultBlockState());
			}
			if (this.grain.chance(a, up, 61, 0.5)) {
				this.set(a, up, -1, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.NORTH).setValue(TrapDoorBlock.OPEN, true));
			}
		}

		private void lantern(int a, int up, int d) {
			this.set(a, up, d, (this.grain.chance(a, up, d, 0.5) ? Blocks.SOUL_LANTERN : Blocks.LANTERN).defaultBlockState().setValue(LanternBlock.HANGING, true));
		}

		private void saloon() {
			this.shell(0, 12, 11, 4, 9, this.wall);
			// Upstairs, above the front half
			for (int a = 1; a < 12; a++) {
				for (int d = 1; d <= 6; d++) {
					for (int up = 5; up <= 7; up++) {
						this.at.clear(a, up, d);
					}
				}
			}
			for (int d = 0; d <= 7; d++) {
				for (int up = 5; up <= 7; up++) {
					this.old(0, up, d, d == 7 ? this.trim : this.wall, 0.05);
					this.old(12, up, d, d == 7 ? this.trim : this.wall, 0.05);
				}
				for (int a = 0; a <= 12; a++) {
					this.old(a, 8, d, Content.WEATHERED_PLANKS.defaultBlockState(), 0.1);
				}
			}
			for (int a = 1; a < 12; a++) {
				for (int up = 5; up <= 7; up++) {
					this.old(a, up, 7, this.wall, a == 6 ? 1 : 0.05);
				}
			}
			this.porch(0, 12, 4);
			for (int a = 0; a <= 12; a++) {
				this.old(a, 5, -2, Blocks.SPRUCE_FENCE.defaultBlockState(), 0.15);
			}
			// Swinging doors
			for (int a = 5; a <= 7; a++) {
				for (int up = 0; up <= 2; up++) {
					this.at.clear(a, up, 0);
				}
			}
			this.set(5, 0, 0, Blocks.SPRUCE_FENCE_GATE.defaultBlockState());
			this.set(6, 0, 0, Brush.AIR);
			this.set(7, 0, 0, Blocks.SPRUCE_FENCE_GATE.defaultBlockState());
			this.window(2, 1);
			this.window(3, 1);
			this.window(9, 1);
			this.window(10, 1);
			for (int a = 2; a <= 10; a += 4) {
				this.at.clear(a, 6, 0);
				this.set(a, 6, 0, Blocks.GLASS_PANE.defaultBlockState());
			}
			this.at.clear(6, 5, 0);
			this.at.clear(6, 6, 0);
			// The bar
			for (int a = 2; a <= 8; a++) {
				this.set(a, 0, 8, stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, true));
				this.set(a, 1, 8, this.grain.chance(a, 1, 8, 0.25) ? Blocks.CANDLE.defaultBlockState() : Brush.AIR);
				this.barrel(a, 0, 10, Direction.NORTH, a == 5 ? "ghost_town_common" : null);
				if (a % 2 == 0) {
					this.barrel(a, 1, 10, Direction.NORTH, null);
				} else {
					this.set(a, 1, 10, Blocks.BOOKSHELF.defaultBlockState());
				}
			}
			this.set(8, 0, 9, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST));
			for (int[] table : new int[][] {{2, 3}, {10, 3}, {4, 6}}) {
				this.set(table[0], 0, table[1], Blocks.SPRUCE_FENCE.defaultBlockState());
				this.set(table[0], 1, table[1], Tints.BROWN_CARPET.defaultBlockState());
				this.old(table[0] - 1, 0, table[1], stair(Blocks.SPRUCE_STAIRS, Direction.WEST, false), 0.3);
				this.old(table[0] + 1, 0, table[1], stair(Blocks.SPRUCE_STAIRS, Direction.EAST, false), 0.3);
			}
			this.set(10, 0, 9, Blocks.NOTE_BLOCK.defaultBlockState());
			this.set(11, 0, 9, Blocks.NOTE_BLOCK.defaultBlockState());
			this.set(10, 0, 8, stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
			this.lantern(3, 3, 4);
			this.lantern(9, 3, 5);
			// A ladder up, and what someone left there
			for (int up = 0; up <= 4; up++) {
				this.set(11, up, 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
			}
			this.bed(1, 5, 5, Direction.SOUTH);
			this.chest(3, 5, 6, Direction.NORTH, "ghost_town_saloon");
			this.set(4, 5, 6, Blocks.BOOKSHELF.defaultBlockState());
			this.cobwebs(1, 11, 3, 1, 10);
			this.cobwebs(1, 11, 7, 1, 6);
		}

		private void bed(int a, int up, int d, Direction facing) {
			BlockState bed = Tints.BROWN_BED.defaultBlockState().setValue(BedBlock.FACING, facing);
			this.set(a, up, d, bed.setValue(BedBlock.PART, BedPart.FOOT));
			this.set(a, up, d + 1, bed.setValue(BedBlock.PART, BedPart.HEAD));
		}

		private void bank() {
			BlockState brick = Content.ADOBE.defaultBlockState();
			this.shell(1, 11, 10, 5, 7, brick);
			for (int d = 0; d <= 10; d += 10) {
				for (int a = 1; a <= 11; a += 10) {
					for (int up = 0; up <= 5; up++) {
						this.set(a, up, d, Blocks.CUT_RED_SANDSTONE.defaultBlockState());
					}
				}
			}
			for (int a = 3; a <= 9; a++) {
				this.set(a, 7, 0, Content.PAINTED_ADOBE.defaultBlockState());
			}
			this.at.clear(6, 2, 0);
			this.door(6, 0, Blocks.SPRUCE_DOOR);
			for (int a : new int[] {3, 4, 8, 9}) {
				this.set(a, 1, 0, Blocks.IRON_BARS.defaultBlockState());
				this.set(a, 2, 0, Blocks.IRON_BARS.defaultBlockState());
			}
			for (int a = 2; a <= 10; a++) {
				this.set(a, 0, 4, a == 9 ? Blocks.SPRUCE_FENCE_GATE.defaultBlockState() : Blocks.CUT_RED_SANDSTONE.defaultBlockState());
				if (a != 9) {
					this.set(a, 1, 4, Blocks.IRON_BARS.defaultBlockState());
				}
			}
			// The vault. Somebody has been here with gunpowder.
			for (int a = 1; a <= 11; a++) {
				for (int up = 0; up < 5; up++) {
					boolean blown = Math.hypot(a - 6, up - 1) < 1.9 || this.grain.chance(a, up, 7, 0.06) && Math.abs(a - 6) < 4;
					if (blown) {
						this.at.clear(a, up, 7);
					} else {
						this.set(a, up, 7, Blocks.CUT_RED_SANDSTONE.defaultBlockState());
					}
				}
			}
			this.set(4, 0, 6, Blocks.RED_SANDSTONE_SLAB.defaultBlockState());
			this.set(8, 0, 6, Blocks.RED_SANDSTONE_SLAB.defaultBlockState());
			this.set(7, 0, 5, Blocks.IRON_TRAPDOOR.defaultBlockState());
			this.chest(6, 0, 9, Direction.NORTH, "ghost_town_vault");
			this.barrel(3, 0, 9, Direction.NORTH, "ghost_town_common");
			this.set(9, 0, 9, Blocks.GOLD_BLOCK.defaultBlockState());
			this.set(10, 0, 9, Blocks.RAW_GOLD_BLOCK.defaultBlockState());
			this.lantern(6, 4, 3);
			this.cobwebs(2, 10, 4, 1, 9);
		}

		private void sheriff() {
			this.shell(1, 11, 9, 4, 6, this.wall);
			this.porch(1, 11, 3);
			this.door(3, 0, Blocks.SPRUCE_DOOR);
			this.window(7, 1);
			this.window(8, 1);
			// Two cells
			for (int up = 0; up < 4; up++) {
				for (int a = 2; a <= 10; a++) {
					this.set(a, up, 6, Blocks.IRON_BARS.defaultBlockState());
				}
				for (int d = 7; d <= 8; d++) {
					this.set(6, up, d, Blocks.CUT_RED_SANDSTONE.defaultBlockState());
				}
			}
			BlockState cell = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.OPEN, true);
			this.set(4, 0, 6, cell);
			this.set(4, 1, 6, cell.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
			this.set(8, 0, 6, cell.setValue(DoorBlock.OPEN, false));
			this.set(8, 1, 6, cell.setValue(DoorBlock.OPEN, false).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
			this.set(2, 0, 8, Blocks.HAY_BLOCK.defaultBlockState());
			this.set(10, 0, 8, Blocks.SKELETON_SKULL.defaultBlockState());
			this.set(9, 0, 8, Blocks.HAY_BLOCK.defaultBlockState());
			// The desk
			this.set(7, 0, 3, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH, true));
			this.set(8, 0, 3, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH, true));
			this.set(8, 0, 4, stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
			this.set(7, 1, 3, Blocks.CANDLE.defaultBlockState());
			this.chest(10, 0, 4, Direction.WEST, "ghost_town_sheriff");
			this.barrel(10, 0, 3, Direction.UP, null);
			this.lantern(5, 3, 3);
			this.cobwebs(2, 10, 3, 1, 8);
		}

		private void store() {
			this.shell(0, 11, 10, 4, 7, this.wall);
			this.porch(0, 11, 3);
			this.at.clear(5, 2, 0);
			this.door(5, 0, Blocks.SPRUCE_DOOR);
			for (int a : new int[] {2, 3, 8, 9}) {
				this.window(a, 1);
			}
			for (int d = 2; d <= 8; d++) {
				this.barrel(1, 0, d, Direction.EAST, d == 3 || d == 7 ? "ghost_town_common" : null);
				this.old(1, 1, d, Blocks.BOOKSHELF.defaultBlockState(), 0.35);
				if (d % 2 == 0) {
					this.old(10, 0, d, Blocks.HAY_BLOCK.defaultBlockState(), 0.25);
				} else {
					this.barrel(10, 0, d, Direction.WEST, null);
				}
				this.old(10, 1, d, Blocks.SPRUCE_SLAB.defaultBlockState(), 0.4);
			}
			for (int a = 4; a <= 8; a++) {
				this.set(a, 0, 7, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
			}
			this.set(6, 1, 7, Blocks.CANDLE.defaultBlockState());
			this.chest(6, 0, 9, Direction.NORTH, "ghost_town_common");
			this.set(4, 0, 4, Blocks.PUMPKIN.defaultBlockState());
			this.barrel(5, 0, 4, Direction.UP, null);
			this.set(7, 0, 4, Blocks.MELON.defaultBlockState());
			this.lantern(4, 3, 5);
			this.lantern(8, 3, 5);
			this.cobwebs(1, 10, 3, 1, 9);
		}

		private void stable() {
			for (int a = 0; a <= 12; a++) {
				for (int d = 0; d <= 10; d++) {
					boolean side = a == 0 || a == 12;
					boolean back = d == 10;
					this.set(a, -1, d, (this.grain.chance(a, 0, d, 0.5) ? Blocks.COARSE_DIRT : Blocks.PACKED_MUD).defaultBlockState());
					for (int up = 0; up <= 3; up++) {
						if ((side || a == 4 || a == 8) && (d == 0 || back)) {
							this.set(a, up, d, this.trim);
						} else if (side || back) {
							this.old(a, up, d, this.wall, up < 2 ? 0.04 : 0.12);
						} else {
							this.at.clear(a, up, d);
						}
					}
				}
			}
			// A pitched roof
			for (int d = -1; d <= 11; d++) {
				for (int i = 0; i <= 6; i++) {
					double gone = 0.08;
					if (i == 6) {
						this.old(6, 7, d, Blocks.SPRUCE_SLAB.defaultBlockState(), gone);
						continue;
					}
					this.old(i, 4 + i / 2, d, Content.WEATHERED_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, i % 2 == 0 ? SlabType.BOTTOM : SlabType.TOP), gone);
					this.old(12 - i, 4 + i / 2, d, Content.WEATHERED_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, i % 2 == 0 ? SlabType.BOTTOM : SlabType.TOP), gone);
				}
			}
			for (int d = 5; d <= 9; d++) {
				for (int a = 4; a <= 8; a += 4) {
					this.set(a, 0, d, Blocks.SPRUCE_FENCE.defaultBlockState());
					this.set(a, 1, d, Blocks.SPRUCE_FENCE.defaultBlockState());
				}
			}
			for (int a : new int[] {2, 6, 10}) {
				this.set(a, 0, 9, Blocks.HAY_BLOCK.defaultBlockState());
				this.old(a + 1, 0, 9, Blocks.HAY_BLOCK.defaultBlockState(), 0.4);
				this.old(a, 0, 5, Blocks.SPRUCE_FENCE_GATE.defaultBlockState(), 0.5);
			}
			this.chest(1, 0, 2, Direction.EAST, "ghost_town_stable");
			this.set(11, 0, 2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 1));
			this.set(11, 0, 3, Blocks.ANVIL.defaultBlockState());
			this.cobwebs(1, 11, 3, 1, 9);
		}

		private void home() {
			this.shell(2, 10, 8, 4, 4, this.wall);
			for (int d = -1; d <= 9; d++) {
				for (int i = 0; i <= 5; i++) {
					this.old(1 + i, 4 + i, d, i == 5 ? Content.WEATHERED_PLANKS.defaultBlockState() : stair(Content.WEATHERED_STAIRS, Direction.EAST, false), 0.05);
					this.old(11 - i, 4 + i, d, i == 5 ? Content.WEATHERED_PLANKS.defaultBlockState() : stair(Content.WEATHERED_STAIRS, Direction.WEST, false), 0.05);
				}
			}
			for (int d = 0; d <= 8; d += 8) {
				for (int up = 5; up <= 8; up++) {
					for (int a = up - 2; a <= 14 - up; a++) {
						this.old(a, up, d, this.wall, 0.05);
					}
				}
			}
			this.door(6, 0, Blocks.SPRUCE_DOOR);
			this.window(4, 1);
			this.window(8, 1);
			this.bed(3, 0, 5, Direction.SOUTH);
			this.chest(5, 0, 7, Direction.NORTH, "ghost_town_common");
			this.set(9, 0, 7, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.NORTH));
			this.set(9, 0, 5, Blocks.CRAFTING_TABLE.defaultBlockState());
			this.set(8, 0, 3, Blocks.SPRUCE_FENCE.defaultBlockState());
			this.set(8, 1, 3, Tints.WHITE_CARPET.defaultBlockState());
			this.set(7, 0, 3, stair(Blocks.SPRUCE_STAIRS, Direction.WEST, false));
			this.set(3, 0, 2, Blocks.FLOWER_POT.defaultBlockState());
			this.lantern(6, 3, 4);
			this.cobwebs(3, 9, 3, 1, 7);
		}
	}
}
