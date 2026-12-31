package io.redreaches.creature;

import io.redreaches.Noises;
import io.redreaches.platform.Beast;
import io.redreaches.platform.Facts;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Says very clearly that it does not want to be stepped on. Whoever creeps past is not even noticed. */
public class Rattlesnake extends Beast implements Motion.Maker {
	private static final EntityDataAccessor<Boolean> COILED = SynchedEntityData.defineId(Rattlesnake.class, EntityDataSerializers.BOOLEAN);
	private static final double WARNS = 6.5;
	private static final double STRIKES = 2.7;

	/** How long someone has been far too close. */
	private int patience;
	private int rests;
	private float coil;
	private float coilO;

	public Rattlesnake(EntityType<? extends Rattlesnake> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.17).add(Attributes.ATTACK_DAMAGE, 2);
	}

	@Override
	protected void facts(Facts facts) {
		facts.define(COILED, false);
	}

	public boolean isCoiled() {
		return this.entityData.get(COILED);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1) {
			@Override
			public boolean canUse() {
				return !Rattlesnake.this.isCoiled() && super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return !Rattlesnake.this.isCoiled() && super.canContinueToUse();
			}
		});
	}

	@Override
	protected void live(ServerLevel level) {
		this.rests = Math.max(0, this.rests - 1);
		Player near = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), WARNS, other -> other instanceof Player player && !player.isCreative() && !player.isSpectator() && !player.isShiftKeyDown());
		if (near == null || !this.hasLineOfSight(near)) {
			if (this.tickCount % 20 == 0) {
				this.entityData.set(COILED, false);
			}
			this.patience = 0;
			return;
		}

		this.entityData.set(COILED, true);
		this.getNavigation().stop();
		this.getLookControl().setLookAt(near, 40, 40);
		this.setYRot(Mth.approachDegrees(this.getYRot(), (float) (Mth.atan2(near.getZ() - this.getZ(), near.getX() - this.getX()) * Mth.RAD_TO_DEG) - 90, 12));
		this.yBodyRot = this.getYRot();
		double far = this.distanceTo(near);
		// Faster and higher, the closer one gets.
		int beat = far < STRIKES + 1 ? 2 : far < 4.8 ? 3 : 5;
		if (this.tickCount % beat == 0) {
			this.playSound(Noises.RATTLE, 0.55F, 1.7F + this.random.nextFloat() * 0.25F);
		}
		this.patience = far < STRIKES ? this.patience + 1 : Math.max(0, this.patience - 1);
		if (this.patience > 14 && this.rests == 0 && level.getDifficulty() != Difficulty.PEACEFUL) {
			this.strike(level, near);
		}
	}

	private void strike(ServerLevel level, LivingEntity at) {
		this.rests = 45;
		this.patience = 0;
		Vec3 way = at.position().subtract(this.position()).normalize();
		this.setDeltaMovement(way.x * 0.45, 0.22, way.z * 0.45);
		this.playSound(Noises.HISS, 1, 1.4F);
		if (this.bite(level, at)) {
			at.addEffect(new MobEffectInstance(MobEffects.POISON, level.getDifficulty() == Difficulty.HARD ? 160 : 100), this);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide()) {
			this.coilO = this.coil;
			this.coil += ((this.isCoiled() ? 1 : 0) - this.coil) * 0.25F;
		}
	}

	@Override
	public void move(Motion motion, float partialTick) {
		motion.a = Mth.lerp(partialTick, this.coilO, this.coil);
	}

	@Override
	protected boolean struck(ServerLevel level, DamageSource source, float damage) {
		this.patience = 15;
		return this.suffer(level, source, damage);
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return !this.hasCustomName();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return Noises.HISS;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.SILVERFISH_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
	}
}
