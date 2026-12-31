package io.redreaches.land;

import io.redreaches.Tints;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** A crowd of thin spires, each with a hat of harder rock. */
final class Hoodoos implements Site.Plan {
	private static final int REACH = 32;
	private static final Block[] HATS = {Tints.BROWN_TERRACOTTA, Tints.WHITE_TERRACOTTA, Tints.LIGHT_GRAY_TERRACOTTA};

	@Override
	public @Nullable Plot scout(Ground ground, int x, int z, RandomSource random) {
		int at = ground.height(x, z);
		return at > ground.sea() && ground.isBadlands(x, z) ? new Plot(Site.HOODOOS, new BlockPos(x, at, z), 0, 0, random.nextLong()) : null;
	}

	@Override
	public int[] reach(Plot plot) {
		return new int[] {REACH, 16, 34, REACH};
	}

	@Override
	public void build(Plot plot, Brush brush) {
		Grain grain = new Grain(plot.seed());
		BlockState hat = HATS[grain.pick(1, 0, HATS.length - 1)].defaultBlockState();
		int count = grain.pick(2, 13, 22);
		for (int i = 0; i < count; i++) {
			// Spread out as the seeds of a sunflower are, so that they never crowd each other.
			double out = 3.5 + 24.5 * Math.sqrt((i + 0.5) / count);
			double angle = i * 2.39996 + grain.pick(100 + i, -0.3, 0.3);
			int x = plot.at().getX() + (int) Math.round(Math.cos(angle) * out);
			int z = plot.at().getZ() + (int) Math.round(Math.sin(angle) * out);
			double size = 1 - 0.45 * out / 28;
			spire(brush, new Grain(plot.seed() + i * 31L), x, plot.at().getY(), z, (int) (grain.pick(200 + i, 12.0, 28.0) * size) + 3, grain.pick(300 + i, 1.9, 3.1) * (0.6 + 0.4 * size), hat);
		}
	}

	private static void spire(Brush brush, Grain grain, int x, int y, int z, int high, double wide, BlockState hat) {
		int reach = (int) Math.ceil(wide * 1.7) + 1;
		if (x + reach < brush.box().minX() || x - reach > brush.box().maxX() || z + reach < brush.box().minZ() || z - reach > brush.box().maxZ()) {
			return;
		}

		double phase = grain.pick(1, 0.0, 6.0);
		double leanX = grain.pick(2, -0.07, 0.07);
		double leanZ = grain.pick(3, -0.07, 0.07);
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				if (!brush.holds(x + dx, brush.box().minY(), z + dz)) {
					continue;
				}

				int ground = brush.ground(x + dx, z + dz);
				for (int at = Math.max(ground + 1, y - 14); at <= y + high; at++) {
					double t = Math.max(0, (at - y) / (double) high);
					double radius = wide * (1.25 - 0.62 * t) * (1 + 0.16 * Math.sin(at * 1.15 + phase));
					boolean top = t > 0.86;
					if (top) {
						radius = wide * (t > 0.97 ? 0.75 : 1.05);
					} else if (t > 0.76) {
						radius = wide * 0.52;
					}
					double off = Math.hypot(dx - leanX * (at - y), dz - leanZ * (at - y)) + 0.35 * grain.smooth(dx / 2.0, at / 2.5, dz / 2.0);
					if (off <= Math.max(0.72, radius)) {
						brush.set(x + dx, at, z + dz, top ? hat : brush.rock(x + dx, at, z + dz));
					}
				}
			}
		}
	}
}
