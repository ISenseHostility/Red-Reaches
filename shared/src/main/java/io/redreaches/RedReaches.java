package io.redreaches;

import net.minecraft.server.level.ServerLevel;

public final class RedReaches {
	public static final String ID = "redreaches";

	private RedReaches() {
	}

	/** After each tick of each world. */
	public static void ticked(ServerLevel level) {
		io.redreaches.weather.Reaches.ticked(level);
	}
}
