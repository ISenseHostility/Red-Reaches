package io.redreaches.creature;

import io.redreaches.Noises;
import io.redreaches.platform.Beast;
import io.redreaches.platform.Facts;
import io.redreaches.platform.Game;
import io.redreaches.platform.Notes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The last one left in town. He only fights by the rules: he faces you, a bell tolls three times, and he draws.
 * Step aside when he does, and hit him while his hand is still on the way. Whoever cheats gets little for it.
 */
public class Drifter extends Beast implements Enemy, Motion.Maker {
	private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(Drifter.class, EntityDataSerializers.INT);
	private static final double SEES = 15;
	private static final double LOSES = 34;
	/** From the moment he reaches for it to the shot. */
	private static final int DRAWS_FOR = 18;
	private static final int AIMS_UNTIL = 9;

	public enum Mood {
		RESTING, FACING, DRAWING, RELOADING, STAGGERED
	}

	private int since;
	private int waits;
	private int tolls;
	private int rival = -1;
	private Vec3 aim = Vec3.ZERO;
	private float arm;
	private float armO;

	public Drifter(EntityType<? extends Drifter> type, Level level) {
		super(type, level);
		this.setExperience(20);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 44).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
	}

	@Override
	protected void facts(Facts facts) {
		facts.define(MOOD, 0);
	}

	public Mood mood() {
		return Mood.values()[this.entityData.get(MOOD)];
	}

	private void become(Mood mood) {
		this.entityData.set(MOOD, mood.ordinal());
		this.since = 0;
	}

	/** Accepts, or insists on, a duel with someone. */
	public void challenge(Player player) {
		if (this.mood() != Mood.RESTING) {
			return;
		}
		this.rival = player.getId();
		this.tolls = 0;
		this.waits = 28;
		this.become(Mood.FACING);
		Game.tell(player, Component.translatable("entity.redreaches.drifter.challenge"));
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (this.mood() == Mood.RESTING && hand == InteractionHand.MAIN_HAND && this.isAlive()) {
			if (!this.level().isClientSide()) {
				this.challenge(player);
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	@Override
	protected void live(ServerLevel level) {
		this.since++;
		if (this.mood() == Mood.RESTING) {
			if (this.tickCount % 10 == 0 && !Game.isDay(level)) {
				Player near = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), SEES, other -> other instanceof Player player && !player.isCreative() && !player.isSpectator() && this.hasLineOfSight(player));
				if (near != null) {
					this.challenge(near);
				}
			}
			return;
		}

		if (!(level.getEntity(this.rival) instanceof Player player) || !player.isAlive() || player.isSpectator() || player.isCreative() || this.distanceTo(player) > LOSES) {
			this.become(Mood.RESTING);
			this.heal(this.getMaxHealth());
			this.getNavigation().stop();
			return;
		}

		switch (this.mood()) {
			case FACING -> this.face(level, player);
			case DRAWING -> this.draw(level, player);
			case RELOADING, STAGGERED -> {
				this.getNavigation().stop();
				if (this.since > (this.mood() == Mood.STAGGERED ? 50 : 34)) {
					this.tolls = Math.min(this.tolls, 1);
					this.waits = 24;
					this.become(Mood.FACING);
				}
			}
			default -> {
			}
		}
	}

	private void look(Player player) {
		this.getLookControl().setLookAt(player, 30, 30);
		this.setYRot(Mth.approachDegrees(this.getYRot(), (float) (Mth.atan2(player.getZ() - this.getZ(), player.getX() - this.getX()) * Mth.RAD_TO_DEG) - 90, 15));
		this.yBodyRot = this.getYRot();
	}

	/** Seven to twelve paces, and a clear view. */
	private void face(ServerLevel level, Player player) {
		this.look(player);
		double far = this.distanceTo(player);
		boolean sees = this.hasLineOfSight(player);
		if (far > 13 || !sees) {
			this.getNavigation().moveTo(player, 1.1);
		} else if (far < 5.5) {
			Vec3 back = this.position().add(this.position().subtract(player.position()).multiply(1, 0, 1).normalize().scale(4));
			this.getNavigation().moveTo(back.x, back.y, back.z, 1.25);
		} else {
			this.getNavigation().stop();
		}
		if (!sees || far > 22) {
			this.since = Math.min(this.since, this.waits - 10);
			return;
		}
		if (this.since < this.waits) {
			return;
		}
		if (this.tolls < 3) {
			this.tolls++;
			this.since = 0;
			// Nobody can count on the last one.
			this.waits = this.tolls < 3 ? 24 : 12 + this.random.nextInt(38);
			this.playSound(SoundEvents.BELL_BLOCK, 1.6F, 0.55F + this.tolls * 0.06F);
			return;
		}
		this.getNavigation().stop();
		this.playSound(Noises.CLICK, 1, 0.7F);
		this.become(Mood.DRAWING);
	}

	private void draw(ServerLevel level, Player player) {
		this.getNavigation().stop();
		if (this.since <= AIMS_UNTIL) {
			this.look(player);
			this.aim = player.getEyePosition().add(0, -0.35, 0);
			if (this.since == AIMS_UNTIL) {
				Vec3 gun = this.muzzle();
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, gun.x, gun.y, gun.z, 6, 0.05, 0.05, 0.05, 0.1);
			}
		}
		if (this.since >= DRAWS_FOR) {
			Vec3 gun = this.muzzle();
			this.playSound(Noises.BANG, 2.2F, 1.5F);
			Shots.fire(level, this, gun, this.aim.subtract(gun).normalize(), 36, 7);
			this.become(Mood.RELOADING);
		}
	}

	private Vec3 muzzle() {
		double yaw = this.yBodyRot * Mth.DEG_TO_RAD;
		return this.position().add(-Math.sin(yaw) * 0.7 - Math.cos(yaw) * 0.35, 1.35, Math.cos(yaw) * 0.7 - Math.sin(yaw) * 0.35);
	}

	@Override
	protected boolean struck(ServerLevel level, DamageSource source, float damage) {
		if (!(source.getEntity() instanceof Player player)) {
			return this.suffer(level, source, damage);
		}
		switch (this.mood()) {
			case DRAWING -> {
				// Faster than him.
				this.become(Mood.STAGGERED);
				this.playSound(SoundEvents.ANVIL_LAND, 0.5F, 1.8F);
				level.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 1.3, this.getZ(), 24, 0.3, 0.4, 0.3, 0.4);
				return this.suffer(level, source, damage * 2.5F);
			}
			case RESTING -> this.challenge(player);
			case FACING -> {
				level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_SAND.defaultBlockState()), this.getX(), this.getY() + 1, this.getZ(), 18, 0.3, 0.5, 0.3, 0.05);
				return this.suffer(level, source, damage * 0.3F);
			}
			default -> {
			}
		}
		return this.suffer(level, source, damage);
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (source.getEntity() instanceof ServerPlayer player) {
			Game.award(player, "duel");
		}
		if (this.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 1, this.getZ(), 20, 0.3, 0.6, 0.3, 0.03);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide()) {
			this.armO = this.arm;
			Mood mood = this.mood();
			float want = mood == Mood.DRAWING ? 1 : mood == Mood.FACING ? 0.22F : 0;
			this.arm += (want - this.arm) * (mood == Mood.DRAWING ? 0.35F : 0.2F);
		}
	}

	@Override
	public void move(Motion motion, float partialTick) {
		motion.a = Mth.lerp(partialTick, this.armO, this.arm);
		motion.b = this.mood() == Mood.STAGGERED ? 1 : 0;
		motion.on = this.mood() == Mood.RESTING;
	}

	@Override
	protected void write(Notes notes) {
		notes.put("Tolls", this.tolls);
	}

	@Override
	protected void read(Notes notes) {
		this.tolls = notes.get("Tolls", 0);
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return this.mood() == Mood.RESTING ? null : SoundEvents.STRAY_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.STRAY_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.STRAY_DEATH;
	}

	@Override
	public float getVoicePitch() {
		return 0.7F;
	}

	/** Used where a town is found to have nobody in it any more. */
	public static boolean isHome(ServerLevel level, BlockPos pos) {
		return !level.getEntitiesOfClass(Drifter.class, new net.minecraft.world.phys.AABB(pos).inflate(64)).isEmpty();
	}
}
