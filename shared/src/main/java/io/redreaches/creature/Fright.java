package io.redreaches.creature;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Has a monster think of nothing but getting away from somebody, for a while. */
public final class Fright {
	public static final int LASTS = 100;
	/** Whatever has this much life in it is not afraid of a snake. */
	private static final float TOO_BIG = 100;
	private static final double FAR_ENOUGH = 15;
	private static final double HURRIES = 1.6;

	/** Every creature of the game. */
	public interface Timid {
		void redreaches$scare(Fright fright);
	}

	private final Player of;
	private final int since;
	private boolean running;

	private Fright(PathfinderMob mob, Player of) {
		this.of = of;
		this.since = mob.tickCount;
	}

	/** Returns whether it is one that attacks people, and lets itself be scared. */
	public static boolean strike(PathfinderMob mob, Player of) {
		if (!(mob instanceof Enemy) && mob.getTarget() == null || mob.getMaxHealth() >= TOO_BIG) {
			return false;
		}
		mob.stopUsingItem();
		mob.setAggressive(false);
		mob.getNavigation().stop();
		((Timid) mob).redreaches$scare(new Fright(mob, of));
		return true;
	}

	/** One tick, in place of whatever else it had in mind. Returns false once it has come to itself again. */
	public boolean live(PathfinderMob mob) {
		boolean hit = mob.getLastHurtByMob() != null && mob.getLastHurtByMobTimestamp() > this.since;
		if (hit || mob.tickCount - this.since >= LASTS) {
			mob.getNavigation().stop();
			return false;
		}
		mob.setTarget(null);
		if (!this.running) {
			// Not before it has landed: whoever is thrown past the start of his way goes back for it.
			if (mob.tickCount - this.since > 1 && (mob.onGround() || mob.isInWater())) {
				this.running = true;
				this.turnAway(mob);
			}
		} else if (mob.tickCount % 4 == 0 && mob.getNavigation().isDone() && mob.distanceToSqr(this.of) < FAR_ENOUGH * FAR_ENOUGH) {
			this.goOn(mob);
		}
		mob.getNavigation().tick();
		mob.getMoveControl().tick();
		mob.getLookControl().tick();
		mob.getJumpControl().tick();
		return true;
	}

	private void turnAway(PathfinderMob mob) {
		Vec3 way = mob.position().subtract(this.of.position()).multiply(1, 0, 1);
		Vec3 to = mob.position().add((way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize()).scale(12));
		mob.getNavigation().moveTo(to.x, to.y, to.z, HURRIES);
	}

	/** To the farthest of a few places, but never past the one it runs from. */
	private void goOn(PathfinderMob mob) {
		Vec3 here = mob.position();
		Vec3 best = here;
		for (int i = 0; i < 8; i++) {
			Vec3 to = DefaultRandomPos.getPosAway(mob, 12, 6, this.of.position());
			if (to != null && to.distanceToSqr(this.of.position()) > best.distanceToSqr(this.of.position())) {
				best = to;
			}
		}
		if (best != here) {
			mob.getNavigation().moveTo(best.x, best.y, best.z, HURRIES);
		}
	}
}
