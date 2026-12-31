package io.redreaches.land;

import net.minecraft.core.BlockPos;

/**
 * Where a site stands.
 *
 * @param at the middle of it, on the ground
 * @param turn which way it faces, in quarters of a circle
 * @param mark one more height the site needs to know. Each has its own use for it
 */
public record Plot(Site site, BlockPos at, int turn, int mark, long seed) {
	public boolean isTurned() {
		return this.turn % 2 == 1;
	}
}
