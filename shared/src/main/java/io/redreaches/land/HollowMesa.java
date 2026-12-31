package io.redreaches.land;

import io.redreaches.Tints;
import io.redreaches.Content;
import io.redreaches.platform.Game;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A mesa that stands by itself. Under an overhang in its face there is a village of adobe, and behind that, in the
 * heart of the rock, a hall that is open to the sun. Across and forward are measured from the middle of it; whoever
 * looks at its face has forward coming towards them.
 */
final class HollowMesa implements Site.Plan {
	private static final int WIDE = 37;
	private static final int SKIRT = 9;
	private static final int HIGH = 42;
	/** Where the face has been cut flat. */
	private static final int FACE = 27;
	/** The floor of the village, above the land. */
	private static final int LEDGE = 11;
	private static final int HALL_FLOOR = 5;
	private static final int HALL_WIDE = 14;
	private static final int HALL_AT = -5;

	@Override
	public @Nullable Plot scout(Ground ground, int x, int z, RandomSource random) {
		if (!ground.isBadlands(x, z)) {
			return null;
		}
		int[] px = new int[8];
		int[] pz = new int[8];
		for (int i = 0; i < 8; i++) {
			px[i] = x + (int) (Math.cos(i * Math.PI / 4) * 32);
			pz[i] = z + (int) (Math.sin(i * Math.PI / 4) * 32);
			if (!ground.isBadlands(px[i], pz[i])) {
				return null;
			}
		}

		int turn = random.nextInt(4);
		int at = ground.height(x, z);
		int sum = 0;
		int low = Integer.MAX_VALUE;
		int high = Integer.MIN_VALUE;
		for (int i = 0; i < 8; i++) {
			int height = ground.height(px[i], pz[i]);
			sum += height;
			low = Math.min(low, height);
			high = Math.max(high, height);
			if (low <= ground.sea() || high - low > 30) {
				return null;
			}
		}
		// It should rise above everything around it.
		int level = sum / 8;
		if (level > 124 || at > level + 20) {
			return null;
		}
		return new Plot(Site.HOLLOW_MESA, new BlockPos(x, level, z), turn, 0, random.nextLong());
	}

	@Override
	public int[] reach(Plot plot) {
		return new int[] {WIDE + SKIRT + 1, 18, HIGH + 10, WIDE + SKIRT + 1};
	}

	private static final class Shape {
		final Grain grain;

		Shape(long seed) {
			this.grain = new Grain(seed);
		}

		/** From the middle to the cliff, at this height and in this direction. */
		double edge(double angle, double up) {
			double x = Math.cos(angle);
			double z = Math.sin(angle);
			double flutes = 2.6 * this.grain.smooth(x * 3.2, 7, z * 3.2) + 1.1 * this.grain.smooth(x * 9, up / 14, z * 9);
			double steps = 1.7 * Math.floor(up / 11 + 0.4 * this.grain.smooth(x * 2, 3, z * 2));
			return 34.5 + flutes - steps;
		}

		boolean isRock(int across, int up, int forward) {
			double out = Math.hypot(across, forward);
			double top = HIGH + 1.8 * this.grain.smooth(across / 11.0, forward / 11.0);
			if (up > top) {
				return false;
			}
			double angle = Math.atan2(forward, across);
			if (out >= this.edge(angle, up)) {
				return false;
			}
			return forward <= FACE + 1.3 * this.grain.smooth(across / 5.0, up / 4.0, 9) || Math.abs(across) > 29;
		}

		/** The heap of fallen rock at the foot of it. */
		double skirt(int across, int forward) {
			double out = Math.hypot(across, forward) - this.edge(Math.atan2(forward, across), 0);
			return 7 * (1 - (out + 2) / SKIRT) + this.grain.smooth(across / 4.0, forward / 4.0);
		}

		/** The overhang the village lies under. */
		boolean isAlcove(int across, int up, int forward) {
			int above = up - LEDGE;
			if (above < 0 || forward < 11) {
				return false;
			}
			double high = 14.5 * Math.sqrt(Math.max(0, 1 - sq(across / 24.5))) * (0.62 + 0.38 * Grain.ramp(10, 25, forward)) + 0.8 * this.grain.smooth(across / 4.0, forward / 4.0);
			double back = 11.5 + 10 * sq(across / 23.0) + 1.2 * this.grain.smooth(across / 4.0, up / 3.0, 5);
			return above < high && forward > back;
		}

		boolean isHall(int across, int up, int forward) {
			double out = Math.hypot(across, forward - HALL_AT);
			int above = up - HALL_FLOOR;
			if (above < 0) {
				return false;
			}
			if (out < 2.7 && above >= 0) {
				return true;
			}
			double wide = above < 9 ? HALL_WIDE : HALL_WIDE * Math.sqrt(Math.max(0, 1 - sq((above - 9) / 9.0)));
			return out < wide + 0.3;
		}
	}

	private static double sq(double v) {
		return v * v;
	}

	@Override
	public void build(Plot plot, Brush brush) {
		Shape shape = new Shape(plot.seed());
		BlockPos at = plot.at();
		// In a frame deep runs away from whoever looks at the face, so forward is its opposite.
		Frame mesa = new Frame(brush, at.getX(), at.getY() + 1, at.getZ(), plot.turn());
		for (int across = -WIDE - SKIRT; across <= WIDE + SKIRT; across++) {
			for (int forward = -WIDE - SKIRT; forward <= WIDE + SKIRT; forward++) {
				int x = mesa.x(across, -forward);
				int z = mesa.z(across, -forward);
				if (brush.holds(x, brush.box().minY(), z)) {
					this.column(shape, mesa, x, z, across, forward);
				}
			}
		}
		this.steps(shape, mesa);
		this.village(shape, mesa, plot);
		this.hall(shape, mesa, plot);
	}

	private void column(Shape shape, Frame mesa, int x, int z, int across, int forward) {
		Brush brush = mesa.brush();
		int ground = brush.ground(x, z) - mesa.y(0);
		double skirt = Math.hypot(across, forward) > 26 ? shape.skirt(across, forward) : 0;
		int highest = -100;
		for (int up = HIGH + 3; up > Math.min(ground, 0) - 3; up--) {
			boolean rock = shape.isRock(across, up, forward);
			boolean open = rock && (shape.isAlcove(across, up, forward) || shape.isHall(across, up, forward));
			int y = mesa.y(up);
			if (open) {
				brush.clear(x, y, z);
			} else if (rock || up < skirt && up > ground) {
				if (up > ground) {
					brush.set(x, y, z, brush.rock(x, y, z));
				} else {
					brush.dress(x, y, z, true);
				}
				highest = Math.max(highest, up);
			} else if (up > ground && up > 0 && forward > FACE - 3 && Math.abs(across) < 30) {
				brush.clear(x, y, z);
			}
		}

		// What the wind has carried up, and what grows on it
		if (highest > HIGH - 6 && Math.hypot(across, forward - HALL_AT) > 4) {
			double patch = shape.grain.smooth(across / 6.0, 50, forward / 6.0);
			int y = mesa.y(highest);
			if (patch > 0) {
				brush.set(x, y, z, (patch > 0.4 ? Blocks.COARSE_DIRT : Blocks.RED_SAND).defaultBlockState());
				double grows = shape.grain.at(across, 90, forward);
				if (grows < 0.06) {
					brush.set(x, y + 1, z, (grows < 0.025 ? Content.AGAVE : Content.SAGEBRUSH).defaultBlockState());
				}
			}
		} else if (highest > ground && highest < 9 && shape.grain.smooth(across / 4.0, 51, forward / 4.0) > 0.1) {
			brush.set(x, mesa.y(highest), z, Blocks.RED_SAND.defaultBlockState());
		}
	}

	/** A way up to the ledge, along the foot of the face. */
	private void steps(Shape shape, Frame mesa) {
		for (int across = -26; across <= -9; across++) {
			int up = Math.min(LEDGE, (int) Math.round((across + 26) * LEDGE / 14.0));
			for (int forward = FACE - 3; forward <= FACE + 3; forward++) {
				Brush brush = mesa.brush();
				int x = mesa.x(across, -forward);
				int z = mesa.z(across, -forward);
				if (!brush.holds(x, brush.box().minY(), z)) {
					continue;
				}
				for (int y = up - 1; y > -14 && (y > 0 || !brush.isSolid(x, mesa.y(y), z)); y--) {
					brush.set(x, mesa.y(y), z, brush.rock(x, mesa.y(y), z));
				}
				for (int y = up; y <= up + 4 && y < LEDGE + 6; y++) {
					brush.clear(x, mesa.y(y), z);
				}
				int next = Math.min(LEDGE, (int) Math.round((across + 1 + 26) * LEDGE / 14.0));
				if (forward > FACE - 3 && forward < FACE + 3) {
					if (next > up) {
						mesa.set(across, up, -forward, Blocks.RED_SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
					} else if (shape.grain.chance(across, up, forward, 0.4)) {
						mesa.set(across, up - 1, -forward, Blocks.CUT_RED_SANDSTONE.defaultBlockState());
					}
				}
			}
		}
	}

	private static final BlockState VIGA = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);

	/** One room. Its door looks forward, unless it is entered from its roof. */
	private void room(Shape shape, Frame mesa, int a0, int a1, int f0, int f1, int floor, int high, boolean door) {
		BlockState wall = Content.ADOBE.defaultBlockState();
		for (int across = a0; across <= a1; across++) {
			for (int forward = f0; forward <= f1; forward++) {
				boolean edge = across == a0 || across == a1 || forward == f0 || forward == f1;
				mesa.set(across, floor - 1, -forward, Blocks.PACKED_MUD.defaultBlockState());
				for (int up = 0; up < high; up++) {
					if (edge) {
						mesa.set(across, floor + up, -forward, up == high - 2 && shape.grain.pick(a0 + 400) < 0.5 ? Content.PAINTED_ADOBE.defaultBlockState() : wall);
					} else {
						mesa.clear(across, floor + up, -forward);
					}
				}
				mesa.set(across, floor + high, -forward, wall);
				if (edge && (across + forward) % 2 == 0) {
					mesa.set(across, floor + high + 1, -forward, Content.ADOBE_SLAB.defaultBlockState());
				} else {
					mesa.clear(across, floor + high + 1, -forward);
				}
			}
			if ((across - a0) % 2 == 1 && across < a1) {
				mesa.set(across, floor + high, -(f1 + 1), VIGA);
			}
		}
		int middle = (a0 + a1) / 2;
		if (door) {
			mesa.clear(middle, floor, -f1);
			mesa.clear(middle, floor + 1, -f1);
			if (a1 - a0 >= 6) {
				mesa.clear(a0 + 1, floor + 1, -f1);
			}
		} else {
			mesa.clear(middle, floor + 1, -f1);
			mesa.clear(a0 + 1, floor + high, -(f0 + 1));
			mesa.clear(a0 + 1, floor + high + 1, -(f0 + 1));
			for (int up = 0; up <= high; up++) {
				mesa.set(a0 + 1, floor + up, -(f0 + 1), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
			}
		}
	}

	private void village(Shape shape, Frame mesa, Plot plot) {
		// The ledge itself
		for (int across = -24; across <= 24; across++) {
			for (int forward = 10; forward <= FACE + 1; forward++) {
				if (shape.isRock(across, LEDGE - 1, forward) && shape.isAlcove(across, LEDGE, forward)) {
					double worn = shape.grain.at(across, 60, forward);
					mesa.set(across, LEDGE - 1, -forward, (worn < 0.35 ? Blocks.PACKED_MUD : worn < 0.5 ? Blocks.RED_SAND : Blocks.SMOOTH_RED_SANDSTONE).defaultBlockState());
				}
			}
		}

		this.room(shape, mesa, -20, -14, 18, 23, LEDGE, 3, true);
		this.room(shape, mesa, -12, -6, 15, 20, LEDGE, 3, true);
		this.room(shape, mesa, -12, -7, 15, 19, LEDGE + 4, 3, false);
		this.room(shape, mesa, 6, 12, 15, 20, LEDGE, 3, true);
		this.room(shape, mesa, 7, 12, 15, 19, LEDGE + 4, 3, false);
		this.room(shape, mesa, 14, 20, 18, 23, LEDGE, 3, true);

		// Ladders to the upper rooms
		for (int up = 0; up <= 4; up++) {
			mesa.set(-5, LEDGE + up, -17, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
			mesa.set(5, LEDGE + up, -17, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
		}

		// Everyday things
		this.chest(shape, mesa, -18, LEDGE, 19, Direction.NORTH, "cliff_dwelling");
		this.pot(mesa, -15, LEDGE, 19);
		this.pot(mesa, -11, LEDGE, 16);
		mesa.set(-8, LEDGE, -16, Blocks.FURNACE.defaultBlockState());
		mesa.set(-9, LEDGE, -16, Blocks.CAULDRON.defaultBlockState());
		this.chest(shape, mesa, -8, LEDGE + 4, 16, Direction.NORTH, "cliff_dwelling");
		mesa.set(-9, LEDGE + 4, -17, Tints.ORANGE_CARPET.defaultBlockState());
		mesa.set(8, LEDGE, -16, Blocks.LOOM.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
		mesa.set(10, LEDGE, -16, Tints.WHITE_WOOL.defaultBlockState());
		mesa.set(11, LEDGE, -16, Tints.RED_WOOL.defaultBlockState());
		mesa.set(11, LEDGE + 1, -16, Tints.LIGHT_BLUE_CARPET.defaultBlockState());
		this.chest(shape, mesa, 11, LEDGE + 4, 16, Direction.NORTH, "cliff_dwelling");
		this.pot(mesa, 10, LEDGE + 4, 16);
		this.pot(mesa, 18, LEDGE, 19);
		this.pot(mesa, 19, LEDGE, 19);
		this.chest(shape, mesa, 15, LEDGE, 19, Direction.EAST, "cliff_dwelling");

		// A round room for gatherings, sunk into the ledge
		for (int across = -4; across <= 4; across++) {
			for (int forward = 19; forward <= 25; forward++) {
				double out = Math.hypot(across, forward - 22);
				if (out < 3.4) {
					mesa.set(across, LEDGE - 3, -forward, Blocks.SMOOTH_RED_SANDSTONE.defaultBlockState());
					for (int up = -2; up <= 0; up++) {
						if (out < 2.4) {
							mesa.clear(across, LEDGE + up, -forward);
						} else {
							mesa.set(across, LEDGE + up, -forward, up == 0 ? Content.ADOBE_SLAB.defaultBlockState() : up == -1 ? Content.PAINTED_ADOBE.defaultBlockState() : Content.ADOBE.defaultBlockState());
						}
					}
				}
			}
		}
		mesa.set(0, LEDGE - 2, -22, Blocks.CAMPFIRE.defaultBlockState());
		mesa.set(2, LEDGE - 2, -22, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
		mesa.set(2, LEDGE - 1, -22, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
	}

	private void chest(Shape shape, Frame mesa, int across, int up, int forward, Direction facing, String table) {
		mesa.set(across, up, -forward, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
		if (mesa.holds(across, up, -forward)) {
			Game.stock(mesa.brush().level(), mesa.pos(across, up, -forward), "chests/" + table, (long) (shape.grain.at(across, up, forward) * Long.MAX_VALUE));
		}
	}

	private void pot(Frame mesa, int across, int up, int forward) {
		mesa.set(across, up, -forward, Blocks.DECORATED_POT.defaultBlockState());
	}

	private void hall(Shape shape, Frame mesa, Plot plot) {
		Brush brush = mesa.brush();
		// The way in, behind the round room
		for (int forward = 6; forward <= 13; forward++) {
			for (int across = -2; across <= 2; across++) {
				int floor = Math.max(HALL_FLOOR, LEDGE - Math.max(0, 13 - forward));
				boolean side = Math.abs(across) == 2;
				mesa.set(across, floor - 1, -forward, Blocks.CUT_RED_SANDSTONE.defaultBlockState());
				for (int up = floor; up <= LEDGE + 4; up++) {
					if (up < LEDGE + 3 && !side) {
						mesa.clear(across, up, -forward);
					} else if (forward > 8) {
						mesa.set(across, up, -forward, (up == LEDGE + 2 ? Content.PAINTED_ADOBE : Content.ADOBE).defaultBlockState());
					}
				}
				if (!side && forward < 13 && floor > HALL_FLOOR) {
					mesa.set(across, floor - 1, -forward, Blocks.RED_SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
				}
			}
		}
		mesa.set(0, LEDGE + 3, -13, Content.SUN_CARVING.defaultBlockState());

		for (int across = -HALL_WIDE - 1; across <= HALL_WIDE + 1; across++) {
			for (int forward = HALL_AT - HALL_WIDE - 1; forward <= HALL_AT + HALL_WIDE + 1; forward++) {
				double out = Math.hypot(across, forward - HALL_AT);
				if (out < HALL_WIDE + 0.3 && forward < 6) {
					// A sun, laid out on the floor
					double angle = Math.atan2(forward - HALL_AT, across);
					boolean ray = Math.cos(angle * 8) > 0.15 + out * 0.03;
					BlockState tile = (out < 2.5 ? Tints.YELLOW_TERRACOTTA
						: out < 9.5 && ray ? Tints.ORANGE_TERRACOTTA
						: out < 9.5 ? Blocks.CUT_RED_SANDSTONE
						: out < 10.6 ? Content.TURQUOISE_BLOCK
						: Blocks.SMOOTH_RED_SANDSTONE).defaultBlockState();
					mesa.set(across, HALL_FLOOR - 1, -forward, tile);
				} else if (out < HALL_WIDE + 1.6 && !(Math.abs(across) <= 2 && forward > 0)) {
					mesa.set(across, HALL_FLOOR + 3, -forward, Content.PAINTED_ADOBE.defaultBlockState());
					mesa.set(across, HALL_FLOOR + 2, -forward, Content.ADOBE.defaultBlockState());
					mesa.set(across, HALL_FLOOR + 4, -forward, Content.ADOBE.defaultBlockState());
				}
			}
		}
		for (int i = 0; i < 8; i++) {
			double angle = (i + 0.5) * Math.PI / 4;
			int across = (int) Math.round(Math.cos(angle) * 11.6);
			int forward = HALL_AT + (int) Math.round(Math.sin(angle) * 11.6);
			for (int up = 0; up <= 13; up++) {
				if (mesa.holds(across, HALL_FLOOR + up, -forward) && (up < 9 || !brush.isSolid(mesa.x(across, -forward), mesa.y(HALL_FLOOR + up), mesa.z(across, -forward)))) {
					mesa.set(across, HALL_FLOOR + up, -forward, (up == 3 ? Content.SUN_CARVING : up == 0 || up == 6 ? Blocks.CHISELED_RED_SANDSTONE : Blocks.CUT_RED_SANDSTONE).defaultBlockState());
				}
			}
		}
		mesa.set(0, HALL_FLOOR, -HALL_AT, Content.SUN_SEAL.defaultBlockState());

		// Behind him, what he keeps
		int door = HALL_AT - HALL_WIDE;
		for (int across = -3; across <= 3; across++) {
			for (int forward = door - 6; forward <= door + 1; forward++) {
				for (int up = -1; up <= 4; up++) {
					boolean shell = Math.abs(across) == 3 || forward == door - 6 || up == -1 || up == 4;
					boolean gate = forward >= door - 1 && forward <= door;
					if (forward > door && (up < 0 || Math.abs(across) > 1 || up > 2)) {
						continue;
					}
					if (gate && Math.abs(across) <= 1 && up >= 0 && up <= 2) {
						mesa.set(across, HALL_FLOOR + up, -forward, forward == door ? Content.SUN_DOOR.defaultBlockState() : Brush.AIR);
					} else if (forward > door) {
						mesa.clear(across, HALL_FLOOR + up, -forward);
					} else if (shell || gate) {
						mesa.set(across, HALL_FLOOR + up, -forward, (up == 3 ? Content.PAINTED_ADOBE : Content.ADOBE).defaultBlockState());
					} else {
						mesa.clear(across, HALL_FLOOR + up, -forward);
					}
				}
			}
		}
		this.chest(shape, mesa, -1, HALL_FLOOR, door - 5, Direction.NORTH, "reliquary");
		this.chest(shape, mesa, 1, HALL_FLOOR, door - 5, Direction.NORTH, "cliff_dwelling");
		mesa.set(0, HALL_FLOOR, -(door - 5), Content.TURQUOISE_BLOCK.defaultBlockState());
		mesa.set(0, HALL_FLOOR + 1, -(door - 5), Blocks.CANDLE.defaultBlockState());
		this.pot(mesa, -2, HALL_FLOOR, door - 4);
		this.pot(mesa, 2, HALL_FLOOR, door - 4);

		// He stands with his back to the door, looking at whoever comes down the steps.
		BlockPos stand = mesa.pos(0, HALL_FLOOR, -(HALL_AT - 9));
		if (brush.holds(stand.getX(), stand.getY(), stand.getZ())) {
			Game.settle(brush.level(), Content.SUN_WARDEN, stand, mesa.yaw());
		}
	}
}
