package io.redreaches.creature;

import io.redreaches.platform.Game;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Things that go in a straight line, and arrive at once. */
public final class Shots {
	private Shots() {
	}

	private static DamageSource source(ServerLevel level, LivingEntity from) {
		return from instanceof Player player ? level.damageSources().playerAttack(player) : level.damageSources().mobAttack(from);
	}

	/** Whoever is in the way, except for the one who shoots, the horse underneath and anyone else on it. */
	private static List<LivingEntity> inLine(ServerLevel level, LivingEntity from, Vec3 start, Vec3 end, double wide) {
		return level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(wide + 0.5), other -> !other.isPassengerOfSameVehicle(from) && other.isAlive() && !other.isSpectator() && !(other instanceof DustDevil)).stream()
			.filter(other -> {
				AABB body = other.getBoundingBox().inflate(wide + 0.1);
				return body.contains(start) || body.clip(start, end).isPresent();
			})
			.sorted(Comparator.comparingDouble(other -> other.distanceToSqr(start)))
			.toList();
	}

	private static void trail(ServerLevel level, Vec3 start, Vec3 end, double step, ParticleOptions what, int each, double spread) {
		double length = start.distanceTo(end);
		for (double at = 0.8; at < length; at += step) {
			Vec3 point = start.lerp(end, at / length);
			level.sendParticles(what, point.x, point.y, point.z, each, spread, spread, spread, 0);
		}
	}

	/** One bullet. Returns whom it hit. */
	public static LivingEntity fire(ServerLevel level, LivingEntity from, Vec3 start, Vec3 along, double range, float damage) {
		Vec3 end = level.clip(new ClipContext(start, start.add(along.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, from)).getLocation();
		List<LivingEntity> hit = inLine(level, from, start, end, 0.05);
		LivingEntity first = hit.isEmpty() ? null : hit.get(0);
		if (first != null) {
			end = start.add(along.scale(start.distanceTo(first.getBoundingBox().getCenter())));
			Game.hurt(level, first, source(level, from), damage);
			Game.shove(first, 0.5, -along.x, -along.z, source(level, from), damage);
		}
		trail(level, start, end, 1.1, ParticleTypes.SMOKE, 1, 0.01);
		level.sendParticles(ParticleTypes.POOF, start.x + along.x * 0.7, start.y + along.y * 0.7, start.z + along.z * 0.7, 6, 0.06, 0.06, 0.06, 0.02);
		level.sendParticles(ParticleTypes.CRIT, end.x, end.y, end.z, 5, 0.1, 0.1, 0.1, 0.1);
		return first;
	}

	/** A beam of sunlight. It goes through everyone in its way and sets them on fire. */
	public static void burn(ServerLevel level, LivingEntity from, Vec3 start, Vec3 along, double range, float damage, double wide) {
		Vec3 end = level.clip(new ClipContext(start, start.add(along.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, from)).getLocation();
		for (LivingEntity other : inLine(level, from, start, end, wide)) {
			if (Game.hurt(level, other, source(level, from), damage)) {
				Game.burn(other, 4);
			}
		}
		trail(level, start, end, 0.45, ParticleTypes.FLAME, 3, wide * 0.35);
		trail(level, start, end, 0.9, ParticleTypes.END_ROD, 1, wide * 0.2);
		level.sendParticles(ParticleTypes.LAVA, end.x, end.y, end.z, 8, 0.2, 0.2, 0.2, 0);
	}

	/** Whether two of them can see each other over this distance. */
	static boolean sees(LivingEntity one, Entity other, double within) {
		return one.distanceToSqr(other) < within * within && one.hasLineOfSight(other);
	}
}
