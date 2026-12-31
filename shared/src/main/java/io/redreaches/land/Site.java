package io.redreaches.land;

import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/** Everything of ours that stands in the badlands. */
public enum Site {
	CANYON(Canyon::new),
	ARCH(Arch::new),
	HOODOOS(Hoodoos::new),
	GHOST_TOWN(GhostTown::new),
	HOLLOW_MESA(HollowMesa::new);

	private static final int[][] HERE = {{0, 0}};
	private static final int[][] AROUND = {{0, 0}, {30, 12}, {-12, 30}, {-30, -12}, {12, -30}};

	private final Supplier<Plan> plan;

	Site(Supplier<Plan> plan) {
		this.plan = plan;
	}

	/** How one kind of site is chosen a place, and built there. */
	public interface Plan {
		/** Looks whether it fits here, and how. */
		@Nullable Plot scout(Ground ground, int x, int z, RandomSource random);

		/** How far it reaches from its middle: along x, down, up, along z. */
		int[] reach(Plot plot);

		/** Builds the part of it that lies in the brush's chunk. */
		void build(Plot plot, Brush brush);
	}

	/** Where to look, from the place that chance has picked. Canyons are too long to be moved about. */
	public int[][] steps() {
		return this == GHOST_TOWN || this == HOLLOW_MESA ? AROUND : HERE;
	}

	public Plan plan() {
		return this.plan.get();
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public static Site of(String id) {
		return valueOf(id.toUpperCase(Locale.ROOT));
	}
}
