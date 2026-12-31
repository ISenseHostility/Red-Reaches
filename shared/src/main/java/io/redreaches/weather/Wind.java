package io.redreaches.weather;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Blows everywhere alike, and turns slowly in the course of a day. */
public final class Wind {
	private Wind() {
	}

	public static Vec3 at(Level level) {
		double t = level.getGameTime() / 9000.0;
		double angle = t + 0.9 * Math.sin(t * 2.7);
		double gust = 0.8 + 0.3 * Math.sin(level.getGameTime() / 90.0);
		return new Vec3(Math.cos(angle) * gust, 0, Math.sin(angle) * gust);
	}
}
