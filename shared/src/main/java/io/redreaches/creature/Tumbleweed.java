package io.redreaches.creature;

import io.redreaches.Noises;
import io.redreaches.platform.Beast;
import io.redreaches.weather.Wind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Goes where the wind goes, with whatever got caught in it on the way. */
public class Tumbleweed extends Beast implements Motion.Maker {
	private static final int LASTS = 20 * 100;

	private float rolled;
	private float rolledO;

	public Tumbleweed(EntityType<? extends Tumbleweed> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1);
	}

	@Override
	public void travel(Vec3 input) {
		if (this.level().isClientSide()) {
			return;
		}
		Vec3 going = this.getDeltaMovement();
		Vec3 wind = Wind.at(this.level());
		double y = going.y - 0.035;
		if (this.isInWater()) {
			y = Math.min(0.08, going.y + 0.04);
		}
		going = new Vec3(going.x + (wind.x * 0.27 - going.x) * 0.05, y, going.z + (wind.z * 0.27 - going.z) * 0.05);
		this.setDeltaMovement(going);
		this.move(MoverType.SELF, going);
		if (this.horizontalCollision && this.onGround()) {
			this.setDeltaMovement(going.x, 0.38, going.z);
		} else if (this.onGround()) {
			this.setDeltaMovement(going.x, 0.1 + this.random.nextFloat() * 0.17, going.z);
			this.playSound(Noises.RUSTLE, 0.25F, 1.3F);
		}
	}

	@Override
	protected void live(ServerLevel level) {
		if (this.tickCount > LASTS && !this.hasCustomName() && !this.isPersistenceRequired()) {
			this.scatter(level);
			this.discard();
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide()) {
			this.rolledO = this.rolled;
			double dx = this.getX() - this.xo;
			double dz = this.getZ() - this.zo;
			this.rolled += (float) (Math.hypot(dx, dz) / 0.42);
			if (Math.hypot(dx, dz) > 0.01) {
				float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
				this.setYRot(yaw);
				this.yBodyRot = yaw;
				this.yHeadRot = yaw;
			}
		}
	}

	@Override
	public void move(Motion motion, float partialTick) {
		motion.a = this.rolledO + (this.rolled - this.rolledO) * partialTick;
	}

	private void scatter(ServerLevel level) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEAD_BUSH.defaultBlockState()), this.getX(), this.getY() + 0.4, this.getZ(), 24, 0.25, 0.25, 0.25, 0.05);
	}

	/** There is nothing to fall over. It comes apart at once. */
	@Override
	protected void tickDeath() {
		if (this.level() instanceof ServerLevel level && !this.isRemoved()) {
			this.scatter(level);
			this.remove(Entity.RemovalReason.KILLED);
		}
	}

	@Override
	protected boolean isLight() {
		return true;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return Noises.SNAP;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return Noises.SNAP;
	}
}
