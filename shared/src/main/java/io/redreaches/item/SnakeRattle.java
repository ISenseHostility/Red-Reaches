package io.redreaches.item;

import io.redreaches.Noises;
import io.redreaches.creature.Drifter;
import io.redreaches.creature.Fright;
import io.redreaches.creature.SunWarden;
import io.redreaches.platform.Gadget;
import io.redreaches.platform.Game;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Everything knows what this sound means. */
public class SnakeRattle extends Gadget {
	private static final double HEARD = 9;

	public SnakeRattle(Item.Properties properties) {
		super(properties);
	}

	@Override
	protected boolean used(Level level, Player player, ItemStack held, InteractionHand hand) {
		if (!(level instanceof ServerLevel server)) {
			return true;
		}
		this.rest(player, held, 160);
		Game.wear(held, player, hand);
		for (int i = 0; i < 3; i++) {
			server.playSound(null, player.blockPosition(), Noises.RATTLE, SoundSource.PLAYERS, 1.4F, 1.6F + i * 0.17F);
		}
		for (PathfinderMob mob : server.getEntitiesOfClass(PathfinderMob.class, player.getBoundingBox().inflate(HEARD), mob -> mob.isAlive() && !mob.isPassengerOfSameVehicle(player) && !(mob instanceof SunWarden) && !(mob instanceof Drifter))) {
			if (mob instanceof Creeper creeper) {
				creeper.setSwellDir(-1);
			}
			Vec3 way = mob.position().subtract(player.position()).multiply(1, 0, 1);
			way = way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize();
			mob.setDeltaMovement(way.x * 0.75, 0.32, way.z * 0.75);
			Game.nudge(mob);
			if (!Fright.strike(mob, player)) {
				mob.setTarget(null);
				Vec3 to = mob.position().add(way.scale(12));
				mob.getNavigation().moveTo(to.x, to.y, to.z, 1.6);
			}
			Game.scare(mob, Fright.LASTS);
			server.sendParticles(ParticleTypes.NOTE, mob.getX(), mob.getY() + mob.getBbHeight() + 0.3, mob.getZ(), 1, 0, 0, 0, 0);
		}
		return true;
	}
}
