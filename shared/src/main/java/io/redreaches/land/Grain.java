package io.redreaches.land;

/** Smooth noise that only depends on a seed and a place, so that every chunk agrees on what is there. */
public final class Grain {
	private final long seed;

	public Grain(long seed) {
		this.seed = seed;
	}

	/** From 0 to 1, different for every place. */
	public double at(int x, int y, int z) {
		long h = this.seed + x * 0x9E3779B97F4A7C15L + y * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L;
		h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
		h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
		return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
	}

	public boolean chance(int x, int y, int z, double of) {
		return this.at(x, y, z) < of;
	}

	/** A number for the nth of something, from 0 to 1. */
	public double pick(int n) {
		return this.at(n * 7919, 104729, n);
	}

	public double pick(int n, double from, double to) {
		return from + (to - from) * this.pick(n);
	}

	public int pick(int n, int from, int to) {
		return from + (int) (this.pick(n) * (to - from + 1));
	}

	/** From -1 to 1, changing gently. */
	public double smooth(double x, double y, double z) {
		int x0 = (int) Math.floor(x);
		int y0 = (int) Math.floor(y);
		int z0 = (int) Math.floor(z);
		double fx = ease(x - x0);
		double fy = ease(y - y0);
		double fz = ease(z - z0);
		double sum = 0;
		for (int i = 0; i < 8; i++) {
			int dx = i & 1;
			int dy = i >> 1 & 1;
			int dz = i >> 2;
			sum += this.at(x0 + dx, y0 + dy, z0 + dz) * (dx == 0 ? 1 - fx : fx) * (dy == 0 ? 1 - fy : fy) * (dz == 0 ? 1 - fz : fz);
		}
		return sum * 2 - 1;
	}

	public double smooth(double x, double z) {
		return this.smooth(x, 0.5, z);
	}

	static double ease(double t) {
		return t * t * (3 - 2 * t);
	}

	/** 0 up to from, 1 beyond to, and a slope between them. */
	static double ramp(double from, double to, double value) {
		return ease(Math.max(0, Math.min(1, (value - from) / (to - from))));
	}

	public static double clamp(double value, double least, double most) {
		return Math.max(least, Math.min(most, value));
	}
}
