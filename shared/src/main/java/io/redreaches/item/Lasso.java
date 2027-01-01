package io.redreaches.item;

import io.redreaches.Noises;
import io.redreaches.creature.DustDevil;
import io.redreaches.creature.SunWarden;
import io.redreaches.platform.Gadget;
import io.redreaches.platform.Game;
import java.util.Comparator;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Catches whatever walks, rolls or flies in front of you, and brings it here. */
public class Lasso extends Gadget {
	private static final double REACH = 15;

	public Lasso(Item.Properties properties) {
		super(properties);
	}

	@Override
	protected boolean used(Level level, Player player, ItemStack held, InteractionHand hand) {
		if (!(level instanceof ServerLevel server)) {
			return true;
		}
		this.rest(player, held, 24);
		server.playSound(null, player.blockPosition(), Noises.WHIP, SoundSource.PLAYERS, 1, 0.7F);
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(REACH));
		LivingEntity caught = server.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), other -> other instanceof Mob && other.isAlive() && !other.isPassengerOfSameVehicle(player) && !(other instanceof DustDevil)).stream()
			.filter(other -> other.getBoundingBox().inflate(0.45).clip(eye, end).isPresent() && player.hasLineOfSight(other))
			.min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
		Vec3 loop = caught == null ? end : caught.getBoundingBox().getCenter();
		double length = Math.min(REACH, eye.distanceTo(loop));
		for (double at = 1; at < length; at += 0.5) {
			Vec3 point = eye.add(0, -0.3, 0).lerp(loop, at / length);
			server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()), point.x, point.y, point.z, 1, 0, 0, 0, 0);
		}
		if (caught == null) {
			return true;
		}

		Game.wear(held, player, hand);
		server.playSound(null, caught.blockPosition(), Noises.CATCH, SoundSource.PLAYERS, 1, 0.8F);
		if (caught instanceof SunWarden) {
			// He pulls back.
			Vec3 way = caught.position().subtract(player.position()).normalize();
			player.setDeltaMovement(way.x * 1.2, 0.35, way.z * 1.2);
			Game.nudge(player);
			return true;
		}
		Vec3 way = player.position().subtract(caught.position());
		double pull = Math.min(1.6, 0.18 * way.length());
		Vec3 flat = way.normalize().scale(pull);
		caught.setDeltaMovement(flat.x, Math.min(0.75, 0.22 + way.length() * 0.028 + Math.max(0, way.y) * 0.08), flat.z);
		caught.fallDistance = 0;
		Game.nudge(caught);
		Game.hold(caught, 60);
		return true;
	}
}
