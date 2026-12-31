package io.redreaches.land;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/** A bridge of rock that the wind has left standing. */
final class Arch implements Site.Plan {
	private static final int REACH = 36;

	@Override
	public @Nullable Plot scout(Ground ground, int x, int z, RandomSource random) {
		if (!ground.isBadlands(x, z)) {
			return null;
		}
		int at = ground.height(x, z);
		if (at <= ground.sea()) {
			return null;
		}

		int first = random.nextInt(4);
		long seed = random.nextLong();
		for (int i = 0; i < 4; i++) {
			int turn = (first + i) % 4;
			if (fits(ground, new Shape(seed, turn), x, at, z)) {
				return new Plot(Site.ARCH, new BlockPos(x, at, z), turn, 0, seed);
			}
		}
		return null;
	}

	/** Both feet have to stand on something, and there must be open sky to see on the other side. */
	private static boolean fits(Ground ground, Shape shape, int x, int at, int z) {
		for (int side = -1; side <= 1; side += 2) {
			int foot = ground.height(x + shape.x(side * shape.span, 0), z + shape.z(side * shape.span, 0));
			if (Math.abs(foot - at) > 9 || foot <= ground.sea()) {
				return false;
			}
			for (int far = 12; far <= 36; far += 12) {
				if (ground.height(x + shape.x(0, side * far), z + shape.z(0, side * far)) > at + 6) {
					return false;
				}
			}
		}
		return true;
	}

	@Override
	public int[] reach(Plot plot) {
		return new int[] {REACH, 14, 38, REACH};
	}

	private static final class Shape {
		final Grain grain;
		final double cos;
		final double sin;
		/** From the middle to the middle of a foot. */
		final double span;
		final double rise;
		final double thick;
		final double lean;

		Shape(long seed, int turn) {
			this.grain = new Grain(seed);
			double angle = turn * Math.PI / 2 + this.grain.pick(1, -0.6, 0.6);
			this.cos = Math.cos(angle);
			this.sin = Math.sin(angle);
			this.span = this.grain.pick(2, 14.0, 24.0);
			this.rise = this.span * this.grain.pick(3, 0.85, 1.2);
			this.thick = this.grain.pick(4, 3.4, 4.6);
			this.lean = this.grain.pick(5, -0.12, 0.12);
		}

		int x(double along, double across) {
			return (int) Math.round(along * this.cos - across * this.sin);
		}

		int z(double along, double across) {
			return (int) Math.round(along * this.sin + across * this.cos);
		}

		boolean isRock(int x, double y, int z) {
			double high = Math.max(0, y);
			double along = x * this.cos + z * this.sin;
			double across = -x * this.sin + z * this.cos - high * this.lean;
			double r = Math.hypot(along / this.span, high / this.rise);
			if (r < 0.3) {
				return false;
			}

			double steep = Math.hypot(along / (this.span * this.span), high / (this.rise * this.rise)) / r;
			double off = Math.abs(r - 1) / steep;
			double up = Math.min(1, high / this.rise);
			// Broad at the feet, thin at the crown, with the softer layers worn back.
			double thick = this.thick * (1.55 - 0.75 * up) + Math.max(0, -y) * 0.25;
			double worn = 0.24 * this.grain.smooth(x / 5.0, y / 3.0, z / 5.0) + 0.1 * Math.sin(y * 1.3);
			double deep = this.thick * (1.35 - 0.4 * up);
			return sq(off / thick) + sq(across / deep) < 1 + worn;
		}
	}

	private static double sq(double v) {
		return v * v;
	}

	@Override
	public void build(Plot plot, Brush brush) {
		Shape shape = new Shape(plot.seed(), plot.turn());
		BlockPos at = plot.at();
		for (int x = Math.max(brush.box().minX(), at.getX() - REACH); x <= Math.min(brush.box().maxX(), at.getX() + REACH); x++) {
			for (int z = Math.max(brush.box().minZ(), at.getZ() - REACH); z <= Math.min(brush.box().maxZ(), at.getZ() + REACH); z++) {
				int ground = brush.ground(x, z);
				for (int y = at.getY() + 36; y > Math.max(ground, at.getY() - 14); y--) {
					if (shape.isRock(x - at.getX(), y - at.getY(), z - at.getZ())) {
						brush.set(x, y, z, brush.rock(x, y, z));
					}
				}
			}
		}
	}
}
