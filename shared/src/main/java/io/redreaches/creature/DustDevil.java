package io.redreaches.creature;

import io.redreaches.land.Grain;
import io.redreaches.platform.Beast;
import io.redreaches.platform.Game;
import io.redreaches.weather.Wind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** A thin whirlwind. It throws things about without hurting them, and now and then it uncovers something. */
public class DustDevil extends Beast implements Motion.Maker {
	private static final int LASTS = 20 * 70;
	private static final int MOST_FINDS = 2;

	private int found;
	private float grown;
	private float grownO;

	public DustDevil(EntityType<? extends DustDevil> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20);
	}

	@Override
	protected void live(ServerLevel level) {
		if (this.tickCount > LASTS && !this.isPersistenceRequired()) {
			this.discard();
			return;
		}
		if (this.tickCount % 2 == 0) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_SAND.defaultBlockState()), this.getX(), this.getY() + 0.3, this.getZ(), 5, 0.6, 0.2, 0.6, 0.15);
		}
		if (this.tickCount % 22 == 0) {
			this.playSound(SoundEvents.PHANTOM_FLAP, 0.7F, 0.5F);
		}

		for (Entity other : level.getEntities(this, this.getBoundingBox().inflate(0.7, 0.5, 0.7), other -> !(other instanceof SunWarden) && !(other instanceof DustDevil) && !other.isSpectator())) {
			Vec3 off = other.position().subtract(this.position());
			Vec3 round = new Vec3(-off.z, 0, off.x).normalize().scale(0.13).subtract(off.x * 0.11, 0, off.z * 0.11);
			Vec3 going = other.getDeltaMovement();
			other.setDeltaMovement(going.x * 0.9 + round.x, Math.min(0.42, going.y + 0.17), going.z * 0.9 + round.z);
			other.fallDistance = 0;
			Game.nudge(other);
			if (other instanceof ServerPlayer player && off.y > 2.2) {
				Game.award(player, "dust_devil");
			}
		}

		if (this.tickCount % 160 == 150 && this.found < MOST_FINDS && this.random.nextInt(2) == 0) {
			this.uncover(level);
		}
	}

	/** Whether this has always been here. What somebody has built has other colours, or something else under it. */
	private static boolean isRock(ServerLevel level, BlockPos pos) {
		return isLayer(level, pos) && isLayer(level, pos.below());
	}

	private static boolean isLayer(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).equals(Game.layers(level).redreaches$layer(pos.getX(), pos.getY(), pos.getZ()));
	}

	/** Blows the sand off something that has been lying here for a long time. */
	public void uncover(ServerLevel level) {
		BlockPos pos = this.blockPosition().below();
		BlockState there = level.getBlockState(pos);
		if (!there.is(BlockTags.SAND) && !isRock(level, pos) || there.hasBlockEntity() || !level.getBlockState(pos.above()).isAir() || !level.getBlockState(pos.below()).isSolid()) {
			return;
		}
		level.setBlockAndUpdate(pos, Blocks.SUSPICIOUS_SAND.defaultBlockState());
		Game.stock(level, pos, "archaeology/dust_devil", this.random.nextLong());
		level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.3, 0.1, 0.3, 0);
		this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 0.7F);
		this.found++;
	}

	@Override
	public void travel(Vec3 input) {
		if (this.level().isClientSide()) {
			return;
		}
		Vec3 wind = Wind.at(this.level());
		double sway = this.tickCount * 0.045 + this.getId();
		double x = wind.x * 0.07 + Math.cos(sway) * 0.09;
		double z = wind.z * 0.07 + Math.sin(sway * 1.3) * 0.09;
		// It hugs the ground, whatever the ground does.
		int ground = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(this.getX() + x * 4), Mth.floor(this.getZ() + z * 4));
		this.setDeltaMovement(x, Grain.clamp(ground - this.getY(), -0.3, 0.3), z);
		this.move(MoverType.SELF, this.getDeltaMovement());
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide()) {
			this.grownO = this.grown;
			this.grown = Math.min(1, this.grown + 0.03F);
		}
	}

	@Override
	public void move(Motion motion, float partialTick) {
		motion.a = Mth.lerp(partialTick, this.grownO, this.grown);
	}

	/** One cannot hit the wind. */
	@Override
	protected boolean struck(ServerLevel level, DamageSource source, float damage) {
		return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && this.suffer(level, source, damage);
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
	public boolean isPickable() {
		return false;
	}
}
