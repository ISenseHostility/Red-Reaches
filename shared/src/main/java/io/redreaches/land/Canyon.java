package io.redreaches.land;

import io.redreaches.Tints;
import io.redreaches.platform.Game;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.jspecify.annotations.Nullable;

/**
 * A river canyon, cut down to the level of the sea, with walls that go up in steps. Slot canyons lead off to the sides,
 * and a railway bridge once crossed it. In here, along is measured down the river and across from its middle line.
 */
final class Canyon implements Site.Plan {
	static final int LENGTH = 118;
	private static final int HALF = 64;
	private static final int WALLS = 38;
	private static final int SLOTS = 3;

	/** The river's course, and the lie of its bed and walls. */
	static final class Shape {
		final Grain grain;
		final int water;
		final double wide;
		final double bend;
		final int bridge;

		Shape(Plot plot) {
			this.grain = new Grain(plot.seed());
			this.water = plot.at().getY();
			this.wide = this.grain.pick(1, 3.4, 4.8);
			this.bend = this.grain.pick(2, 10.0, 15.0);
			this.bridge = this.grain.pick(3, -40, 40);
		}

		double middle(double along) {
			return this.bend * Math.sin(along / 33 + this.grain.pick(4, 0.0, 6.0)) + 4 * Math.sin(along / 13.5 + this.grain.pick(5, 0.0, 6.0));
		}

		/** How far from the middle of the river, as the crow flies. */
		double off(double along, double across) {
			double slope = (this.middle(along + 1) - this.middle(along - 1)) / 2;
			return Math.abs(across - this.middle(along)) / Math.sqrt(1 + slope * slope);
		}

		/** 0 along most of the canyon, and 1 where it has come up to the land around it. */
		double end(double along) {
			return Grain.ramp(LENGTH - 34, LENGTH - 4, Math.abs(along));
		}

		double river(double along) {
			return this.wide * (1 - 1.15 * Grain.ramp(LENGTH - 48, LENGTH - 28, Math.abs(along))) + 0.8 * this.grain.smooth(along / 9, 3);
		}

		/** The highest block that is left standing here. Below the water line it is the bed of the river. */
		double floor(double along, double across) {
			double off = this.off(along, across);
			double river = this.river(along);
			double lift = this.end(along) * 62;
			if (off < river) {
				return this.water - 1 - Math.min(2.4, (river - off) * 0.9);
			}

			double flat = 8.5 + 2.8 * this.grain.smooth(along / 17, across / 17);
			if (off < flat) {
				return this.water + 0.3 + Math.min(1.2, (off - river) * 0.35) + lift;
			}

			// Hard layers make cliffs, soft ones make ledges.
			double steps = (off - flat) / 4.3 + 0.35 * this.grain.smooth(along / 8, across / 8);
			double whole = Math.floor(Math.max(0, steps));
			double part = Math.max(0, steps) - whole;
			return this.water + 1.5 + 7 * (whole + Grain.ramp(0, 0.34, part)) + 0.8 * this.grain.smooth(along / 4, across / 4) + lift;
		}

		/** How far from the middle the bridge ends, on either side. */
		int broken(boolean far) {
			return 5 + (int) (3 * this.grain.at(far ? 1 : 0, 77, 0));
		}

		int slotAt(int n) {
			// Clear of the bridge and of each other.
			return new int[] {-68, 4, 62}[n] + this.grain.pick(20 + n, -8, 8) + (n == 1 ? (this.bridge > 0 ? -34 : 34) : 0);
		}

		int slotSide(int n) {
			return this.grain.pick(30 + n) < 0.5 ? -1 : 1;
		}

		static final int SLOT_END = 53;

		/** The middle line of a slot canyon, along the river. */
		double slotMiddle(int n, double reach) {
			return this.slotAt(n) + 3.4 * Math.sin(reach / 6.5 + n) + 1.6 * Math.sin(reach / 2.9);
		}

		int slotFloor(double reach) {
			return this.water + 1 + (int) (Math.max(0, reach - 12) / 9);
		}

		/** Whether a slot canyon leaves nothing here, at this height. */
		boolean isSlot(double along, double across, int y) {
			for (int n = 0; n < SLOTS; n++) {
				double reach = across * this.slotSide(n);
				if (reach < 6 || reach > SLOT_END + 7 || Math.abs(along - this.slotAt(n)) > 14 || y <= this.slotFloor(Math.min(reach, SLOT_END))) {
					continue;
				}

				double high = y - this.slotFloor(reach);
				double wide = 1.5 + 0.75 * this.grain.smooth(along / 60 + n * 9, y / 4.5, reach / 9) + Math.max(0, high - 14) * 0.06;
				if (reach <= SLOT_END && Math.abs(along - this.slotMiddle(n, reach) - 1.1 * Math.sin(y / 5.0)) < wide) {
					return true;
				}

				// A small room at the end, open to the sky only through a crack.
				double room = Math.hypot(along - this.slotMiddle(n, SLOT_END), reach - SLOT_END);
				if (room < 5.6 - Math.max(0, high - 4) * 0.55 && high < 14) {
					return true;
				}
			}
			return false;
		}
	}

	@Override
	public @Nullable Plot scout(Ground ground, int x, int z, RandomSource random) {
		if (!ground.isBadlands(x, z)) {
			return null;
		}
		int water = ground.sea() - 1;
		int turn = random.nextInt(2);
		long seed = random.nextLong();
		for (int i = 0; i < 2; i++) {
			int facing = (turn + i) % 2;
			int red = 0;
			for (int step = -4; step <= 4; step++) {
				red += ground.isBadlands(x + (facing == 0 ? step * 26 : 0), z + (facing == 0 ? 0 : step * 26)) ? 1 : 0;
			}
			if (red < 7) {
				continue;
			}

			int sum = 0;
			int low = Integer.MAX_VALUE;
			for (int step = -4; step <= 4; step++) {
				int along = step * 26;
				int height = ground.height(x + (facing == 0 ? along : 0), z + (facing == 0 ? 0 : along));
				sum += height;
				low = Math.min(low, height);
				if (low < water) {
					break;
				}
			}
			if (low < water || sum / 9 < water + 16) {
				continue;
			}

			// The bridge goes from rim to rim, so it is as high as the lower one.
			Shape shape = new Shape(new Plot(Site.CANYON, new BlockPos(x, water, z), facing, 0, seed));
			int middle = (int) shape.middle(shape.bridge);
			int near = facing == 0 ? ground.height(x + shape.bridge, z + middle - 30) : ground.height(x + middle - 30, z + shape.bridge);
			int far = facing == 0 ? ground.height(x + shape.bridge, z + middle + 30) : ground.height(x + middle + 30, z + shape.bridge);
			return new Plot(Site.CANYON, new BlockPos(x, water, z), facing, Math.min(water + 34, Math.min(near, far)), seed);
		}
		return null;
	}

	@Override
	public int[] reach(Plot plot) {
		return plot.isTurned() ? new int[] {HALF, 12, 130, LENGTH} : new int[] {LENGTH, 12, 130, HALF};
	}

	@Override
	public void build(Plot plot, Brush brush) {
		Shape shape = new Shape(plot);
		BlockPos at = plot.at();
		boolean turned = plot.isTurned();
		for (int x = brush.box().minX(); x <= brush.box().maxX(); x++) {
			for (int z = brush.box().minZ(); z <= brush.box().maxZ(); z++) {
				int along = turned ? z - at.getZ() : x - at.getX();
				int across = turned ? x - at.getX() : z - at.getZ();
				if (Math.abs(along) <= LENGTH && Math.abs(across) <= HALF) {
					this.column(shape, brush, x, z, along, across);
				}
			}
		}

		this.bridge(shape, plot, brush);
		this.camp(shape, plot, brush);
		this.rooms(shape, plot, brush);
	}

	private void column(Shape shape, Brush brush, int x, int z, int along, int across) {
		int ground = brush.ground(x, z);
		double off = shape.off(along, across);
		boolean inside = off < WALLS;
		int floor = inside ? (int) Math.floor(shape.floor(along, across)) : ground;
		int stands = Math.min(floor, ground);
		boolean river = off < shape.river(along);

		for (int y = ground + 1; y > stands; y--) {
			if (river && y <= shape.water) {
				brush.set(x, y, z, Blocks.WATER.defaultBlockState());
			} else {
				brush.clear(x, y, z);
			}
		}
		// Trees and the like that stood on what is gone.
		for (int y = ground + 2; inside && stands < ground && y < ground + 4; y++) {
			brush.clear(x, y, z);
		}

		if (inside) {
			// Nothing may run out through a cave below, and where a wall comes upon one it is closed all the way down.
			int fill = stands == ground ? 0 : river || off < shape.river(along) + 3 ? 5 : 1;
			fill = Math.max(fill, stands - this.lowest(shape, along, across));
			for (int y = stands; y > stands - Math.max(9, fill); y--) {
				brush.dress(x, y, z, stands - y < fill);
			}
			if (stands < ground) {
				this.cover(shape, brush, x, stands, z, along, across, off, river);
			}
		}

		if (Math.abs(across) > 6) {
			for (int y = Math.min(ground + 2, stands + 2); y > shape.water + 1; y--) {
				if (shape.isSlot(along, across, y)) {
					brush.clear(x, y, z);
				} else if (shape.isSlot(along + 2, across, y) || shape.isSlot(along - 2, across, y) || shape.isSlot(along, across + 2, y) || shape.isSlot(along, across - 2, y) || shape.isSlot(along, across, y + 1)) {
					brush.dress(x, y, z, false);
					if (shape.isSlot(along, across, y + 1) && brush.isSolid(x, y, z)) {
						brush.set(x, y, z, Blocks.RED_SAND.defaultBlockState());
						brush.dress(x, y - 1, z, true);
					}
				}
			}
		}
	}

	/** How far down one can see into this place from the four next to it. */
	private int lowest(Shape shape, int along, int across) {
		double low = 1000;
		for (int side = -1; side <= 1; side += 2) {
			if (shape.off(along + side, across) < WALLS) {
				low = Math.min(low, shape.floor(along + side, across));
			}
			if (shape.off(along, across + side) < WALLS) {
				low = Math.min(low, shape.floor(along, across + side));
			}
		}
		return (int) Math.floor(low);
	}

	private void cover(Shape shape, Brush brush, int x, int y, int z, int along, int across, double off, boolean river) {
		double patch = shape.grain.smooth(along / 6.0, 40, across / 6.0);
		if (river) {
			brush.set(x, y, z, (patch > 0.3 ? Blocks.CLAY : patch > -0.35 ? Blocks.GRAVEL : Blocks.RED_SAND).defaultBlockState());
		} else if (off < 12) {
			brush.set(x, y, z, (patch > 0.45 ? Blocks.COARSE_DIRT : patch < -0.55 && off < shape.river(along) + 2.5 ? Blocks.GRAVEL : Blocks.RED_SAND).defaultBlockState());
		} else if (patch > 0.1 && brush.get(x, y + 1, z).isAir()) {
			brush.set(x, y, z, Blocks.RED_SAND.defaultBlockState());
		}
	}

	private static BlockPos place(Plot plot, int along, int up, int across) {
		return plot.isTurned() ? plot.at().offset(across, up, along) : plot.at().offset(along, up, across);
	}

	private static Direction.Axis axis(Plot plot, boolean down) {
		return plot.isTurned() == down ? Direction.Axis.Z : Direction.Axis.X;
	}

	private static void put(Brush brush, BlockPos pos, BlockState state) {
		brush.set(pos.getX(), pos.getY(), pos.getZ(), state);
	}

	/** Whether time has left a board of the bridge here. */
	private static boolean isBoard(Shape shape, int middle, int side, int across) {
		int along = shape.bridge + side;
		int gap = Math.abs(across - middle);
		int broken = shape.broken(across > middle);
		return gap >= broken && !(gap < broken + 4 && shape.grain.chance(along, 5, across, 0.4)) && !shape.grain.chance(along, 6, across, 0.07);
	}

	/** A trestle bridge. The middle of it has long since gone. */
	private void bridge(Shape shape, Plot plot, Brush brush) {
		int deck = plot.mark() - plot.at().getY();
		if (deck < 12) {
			return;
		}

		BlockState post = Blocks.SPRUCE_LOG.defaultBlockState();
		BlockState beam = post.setValue(RotatedPillarBlock.AXIS, axis(plot, false));
		BlockState tie = post.setValue(RotatedPillarBlock.AXIS, axis(plot, true));
		BlockState boards = Blocks.SPRUCE_PLANKS.defaultBlockState();
		BlockState rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, axis(plot, false) == Direction.Axis.X ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH);
		int middle = (int) shape.middle(shape.bridge);
		for (int across = middle - 36; across <= middle + 36; across++) {
			int land = (int) Math.floor(shape.floor(shape.bridge, across));
			int gap = Math.abs(across - middle);
			int broken = shape.broken(across > middle);
			for (int side = -1; side <= 1; side++) {
				int along = shape.bridge + side;
				BlockPos top = place(plot, along, deck, across);
				if (!brush.holds(top.getX(), top.getY(), top.getZ()) || brush.isSolid(top.getX(), top.getY(), top.getZ()) && land >= plot.mark()) {
					continue;
				}

				// None that would hang on nothing
				int out = across > middle ? 1 : -1;
				if (isBoard(shape, middle, side, across) && (isBoard(shape, middle, side, across + out) || side != 0 && isBoard(shape, middle, 0, across))) {
					put(brush, top, side == 0 || shape.grain.chance(along, 7, across, 0.75) ? boards : tie);
					if (side == 0 && !shape.grain.chance(along, 8, across, 0.12)) {
						put(brush, top.above(), rail);
					}
				}
			}

			// Every seven blocks a pair of legs, down to whatever is below.
			if (Math.floorMod(across - middle, 7) != 3 || land >= plot.mark() - 2) {
				continue;
			}
			boolean fell = gap < broken;
			int from = fell ? land + 3 + (int) (6 * shape.grain.at(across, 9, 1)) : plot.mark() - 1;
			for (int side = -2; side <= 2; side++) {
				int along = shape.bridge + side;
				for (int y = from; y > plot.at().getY() - 6; y--) {
					BlockPos pos = place(plot, along, y - plot.at().getY(), across);
					if (!brush.holds(pos.getX(), pos.getY(), pos.getZ())) {
						continue;
					}
					if (Math.abs(side) == 2) {
						if (brush.isSolid(pos.getX(), pos.getY(), pos.getZ())) {
							break;
						}
						put(brush, pos, post);
					} else if (Math.floorMod(y - plot.mark(), 6) == 5 && y > land + 1 && !brush.isSolid(pos.getX(), pos.getY(), pos.getZ())) {
						put(brush, pos, tie);
					}
				}
			}
			if (!fell) {
				BlockPos cap = place(plot, shape.bridge, deck - 1, across);
				put(brush, cap, beam);
			}
		}
	}

	/** Someone was looking for gold here, not so long ago. */
	private void camp(Shape shape, Plot plot, Brush brush) {
		int along = shape.bridge + 12;
		int side = shape.grain.pick(50) < 0.5 ? -1 : 1;
		int across = (int) Math.round(shape.middle(along) + side * 8);
		int y = plot.at().getY() + 2;
		Frame frame = new Frame(brush, place(plot, along, 0, across).getX(), y, place(plot, along, 0, across).getZ(), plot.isTurned() ? 1 : 0);
		if (!brush.holds(frame.x(0, 0), y, frame.z(0, 0)) && !brush.box().intersects(frame.x(0, 0) - 6, frame.z(0, 0) - 6, frame.x(0, 0) + 6, frame.z(0, 0) + 6)) {
			return;
		}

		frame.hollow(-4, 0, -2, 4, 4, 2);
		for (int a = -4; a <= 4; a++) {
			for (int d = -2; d <= 2; d++) {
				for (int down = -1; down >= -3; down--) {
					if (frame.holds(a, down, d) && !brush.isSolid(frame.x(a, d), y + down, frame.z(a, d))) {
						frame.set(a, down, d, Blocks.RED_SAND.defaultBlockState());
					}
				}
			}
		}
		// A tent of old sailcloth over a pole
		for (int d = -1; d <= 1; d++) {
			frame.set(-4, 0, d, Tints.WHITE_WOOL.defaultBlockState());
			frame.set(-3, 1, d, Tints.WHITE_WOOL.defaultBlockState());
			frame.set(-2, 2, d, Tints.LIGHT_GRAY_WOOL.defaultBlockState());
			frame.set(-1, 1, d, Tints.WHITE_WOOL.defaultBlockState());
			frame.set(0, 0, d, Tints.WHITE_WOOL.defaultBlockState());
		}
		frame.set(-2, 0, 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
		fill(frame, -2, 0, 1, "prospector_camp", shape);
		frame.set(2, 0, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		frame.set(4, 0, 1, Blocks.CRAFTING_TABLE.defaultBlockState());
		frame.set(4, 0, 0, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
		fill(frame, 4, 0, 0, "prospector_barrel", shape);
		frame.set(2, 0, 2, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
		frame.set(3, 0, 2, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
	}

	private static void fill(Frame frame, int a, int up, int d, String loot, Shape shape) {
		if (frame.holds(a, up, d)) {
			Game.stock(frame.brush().level(), frame.pos(a, up, d), "chests/" + loot, (long) (shape.grain.at(a, up, d) * Long.MAX_VALUE));
		}
	}

	/** What the oldest people here left at the ends of the slot canyons. */
	private void rooms(Shape shape, Plot plot, Brush brush) {
		for (int n = 0; n < SLOTS; n++) {
			int along = (int) Math.round(shape.slotMiddle(n, Shape.SLOT_END));
			int floor = shape.slotFloor(Shape.SLOT_END);
			for (int i = 0; i < 4; i++) {
				double angle = i * Math.PI / 2 + n;
				BlockPos pos = place(plot, along + (int) Math.round(Math.cos(angle) * 2.6), floor - plot.at().getY(), shape.slotSide(n) * (Shape.SLOT_END + (int) Math.round(Math.sin(angle) * 2.6)));
				if (!brush.holds(pos.getX(), pos.getY(), pos.getZ())) {
					continue;
				}
				if (!brush.isSolid(pos.getX(), pos.getY() - 1, pos.getZ())) {
					brush.set(pos.getX(), pos.getY() - 1, pos.getZ(), brush.rock(pos.getX(), pos.getY() - 1, pos.getZ()));
				}
				brush.level().setBlock(pos, Blocks.SUSPICIOUS_SAND.defaultBlockState(), Block.UPDATE_CLIENTS);
				Game.stock(brush.level(), pos, "archaeology/slot_canyon", plot.seed() + n * 10L + i);
			}
			BlockPos post = place(plot, along, floor - plot.at().getY() + 1, shape.slotSide(n) * Shape.SLOT_END);
			put(brush, post.below(), Blocks.CHISELED_RED_SANDSTONE.defaultBlockState());
			put(brush, post, io.redreaches.Content.SUN_CARVING.defaultBlockState());
			put(brush, post.above(), Blocks.CANDLE.defaultBlockState());
		}
	}
}
