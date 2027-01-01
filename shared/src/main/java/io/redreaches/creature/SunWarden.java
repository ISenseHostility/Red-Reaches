package io.redreaches.creature;

import io.redreaches.Noises;
import io.redreaches.Tints;
import io.redreaches.Content;
import io.redreaches.platform.Beast;
import io.redreaches.platform.Facts;
import io.redreaches.platform.Game;
import io.redreaches.platform.Notes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Has stood in the hall for as long as there has been a hall. Arrows do little to him, but he is made of clay, and
 * clay does not like pickaxes. He shows what he is about to do, and always takes his time over it.
 */
public class SunWarden extends Beast implements Enemy, Motion.Maker {
	private static final EntityDataAccessor<Integer> DOING = SynchedEntityData.defineId(SunWarden.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> CRACKS = SynchedEntityData.defineId(SunWarden.class, EntityDataSerializers.INT);
	private static final int WAKES_FOR = 50;
	private static final int SLAMS_FOR = 22;
	private static final int BURNS_FOR = 36;
	private static final int AIMS_UNTIL = 27;
	private static final double HALL = 26;

	public enum Doing {
		SLEEPING, WAKING, WALKING, SLAMMING, BURNING
	}

	private final ServerBossEvent bar = Game.bossBar(this);
	private BlockPos home = BlockPos.ZERO;
	private int since;
	private int rests;
	private int alone;
	private Vec3 aim = Vec3.ZERO;
	private float raise;
	private float raiseO;
	private float glow;
	private float glowO;

	public SunWarden(EntityType<? extends SunWarden> type, Level level) {
		super(type, level);
		this.setExperience(120);
		this.bar.setVisible(false);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 180).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ATTACK_DAMAGE, 11).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 4).add(Attributes.FOLLOW_RANGE, 32);
	}

	@Override
	protected void facts(Facts facts) {
		facts.define(DOING, 0);
		facts.define(CRACKS, 0);
	}

	public Doing doing() {
		return Doing.values()[this.entityData.get(DOING)];
	}

	/** Nothing that is only one block high holds up someone of his size, least of all his own seal. */
	@Override
	public float maxUpStep() {
		return 1.25F;
	}

	private void begin(Doing what) {
		this.entityData.set(DOING, what.ordinal());
		this.since = 0;
	}

	public boolean isAsleep() {
		return this.doing() == Doing.SLEEPING;
	}

	/** Somebody has put the disc back. */
	public void wake(BlockPos seal) {
		this.home = seal;
		this.alone = 0;
		this.begin(Doing.WAKING);
		this.playSound(SoundEvents.IRON_GOLEM_REPAIR, 3, 0.4F);
	}

	private void sleepAgain(ServerLevel level) {
		// Whoever left can come back and try again.
		popDisc(level, this.home);
		this.setHealth(this.getMaxHealth());
		this.entityData.set(CRACKS, 0);
		this.bar.setVisible(false);
		this.getNavigation().stop();
		this.begin(Doing.SLEEPING);
	}

	private static void popDisc(ServerLevel level, BlockPos seal) {
		ItemEntity disc = new ItemEntity(level, seal.getX() + 0.5, seal.getY() + 0.7, seal.getZ() + 0.5, new ItemStack(Content.SUN_DISC));
		disc.setDeltaMovement(Vec3.ZERO);
		disc.setDefaultPickUpDelay();
		Game.keep(disc);
		level.addFreshEntity(disc);
	}

	private Player rival(ServerLevel level) {
		return level.getNearestPlayer(this.home.getX() + 0.5, this.home.getY(), this.home.getZ() + 0.5, HALL, other -> other instanceof Player player && !player.isCreative() && !player.isSpectator() && player.isAlive());
	}

	@Override
	protected void live(ServerLevel level) {
		this.since++;
		this.bar.setProgress(this.getHealth() / this.getMaxHealth());
		Doing doing = this.doing();
		if (doing == Doing.SLEEPING) {
			this.setDeltaMovement(0, Math.min(0, this.getDeltaMovement().y), 0);
			return;
		}
		if (doing == Doing.WAKING) {
			if (this.since % 12 == 0) {
				this.dust(level, 14, 1);
				this.playSound(Noises.CRUMBLE, 2, 0.5F);
			}
			if (this.since > WAKES_FOR) {
				this.bar.setVisible(true);
				this.playSound(SoundEvents.RAVAGER_ROAR, 3, 0.5F);
				this.begin(Doing.WALKING);
			}
			return;
		}

		Player player = this.rival(level);
		if (player == null) {
			this.getNavigation().stop();
			if (doing != Doing.WALKING) {
				this.begin(Doing.WALKING);
			}
			if (++this.alone > 200) {
				this.sleepAgain(level);
			}
			return;
		}
		this.alone = 0;
		switch (doing) {
			case WALKING -> this.walk(level, player);
			case SLAMMING -> this.slam(level);
			case BURNING -> this.burn(level, player);
			default -> {
			}
		}
	}

	private boolean isAngry() {
		return this.getHealth() < this.getMaxHealth() * 0.45F;
	}

	private void turnTo(Player player, float by) {
		this.getLookControl().setLookAt(player, 30, 30);
		this.setYRot(Mth.approachDegrees(this.getYRot(), (float) (Mth.atan2(player.getZ() - this.getZ(), player.getX() - this.getX()) * Mth.RAD_TO_DEG) - 90, by));
		this.yBodyRot = this.getYRot();
	}

	private void walk(ServerLevel level, Player player) {
		this.getLookControl().setLookAt(player, 30, 30);
		if (this.since % 5 == 0) {
			this.getNavigation().moveTo(player, this.isAngry() ? 1.45 : 1.1);
		}
		this.rests--;
		if (this.rests > 0) {
			return;
		}
		double far = this.distanceTo(player);
		if (far < 4.4) {
			this.getNavigation().stop();
			this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 2, 0.5F);
			this.begin(Doing.SLAMMING);
		} else if (Shots.sees(this, player, 24) && (far > 7 || this.random.nextInt(30) == 0)) {
			this.getNavigation().stop();
			this.playSound(SoundEvents.BEACON_POWER_SELECT, 2.5F, 0.7F);
			this.begin(Doing.BURNING);
		}
	}

	private void slam(ServerLevel level) {
		if (this.since < SLAMS_FOR) {
			return;
		}
		this.playSound(Noises.BANG, 1.6F, 0.6F);
		for (int i = 0; i < 40; i++) {
			double angle = i * Math.PI / 20;
			double out = 1.5 + i % 3 * 1.9;
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Tints.ORANGE_TERRACOTTA.defaultBlockState()), this.getX() + Math.cos(angle) * out, this.getY() + 0.1, this.getZ() + Math.sin(angle) * out, 4, 0.2, 0.1, 0.2, 0.1);
		}
		// Whoever is in the air when the ground shakes feels nothing.
		for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.6, 1, 4.6), other -> other != this && other.isAlive() && other.onGround())) {
			if (this.bite(level, near)) {
				near.push(0, 0.55, 0);
				Game.nudge(near);
			}
		}
		this.rests = this.isAngry() ? 14 : 30;
		this.begin(Doing.WALKING);
	}

	private void burn(ServerLevel level, Player player) {
		if (this.since <= AIMS_UNTIL) {
			this.turnTo(player, 10);
			this.aim = player.getEyePosition().add(0, -0.4, 0);
			if (this.since % 3 == 0) {
				Vec3 heart = this.heart();
				level.sendParticles(ParticleTypes.FLAME, heart.x, heart.y, heart.z, 3, 0.25, 0.25, 0.25, 0.01);
			}
		}
		if (this.since >= BURNS_FOR) {
			Vec3 heart = this.heart();
			this.playSound(Noises.SCORCH, 3, 0.5F);
			this.playSound(SoundEvents.BEACON_DEACTIVATE, 2, 1.4F);
			Shots.burn(level, this, heart, this.aim.subtract(heart).normalize(), 28, 9, 0.7);
			this.rests = this.isAngry() ? 18 : 36;
			this.begin(Doing.WALKING);
		}
	}

	private Vec3 heart() {
		double yaw = this.yBodyRot * Mth.DEG_TO_RAD;
		return this.position().add(-Math.sin(yaw), 2.1, Math.cos(yaw));
	}

	private void dust(ServerLevel level, int count, double wide) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TERRACOTTA.defaultBlockState()), this.getX(), this.getY() + 1.8, this.getZ(), count, wide * 0.7, 0.9, wide * 0.7, 0.1);
	}

	@Override
	protected boolean struck(ServerLevel level, DamageSource source, float damage) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return this.suffer(level, source, damage);
		}
		if (this.isAsleep() || this.doing() == Doing.WAKING) {
			this.playSound(Noises.CHIP, 1, 0.6F);
			return false;
		}
		if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FALL)) {
			return false;
		}
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			this.playSound(SoundEvents.ANVIL_LAND, 0.4F, 1.9F);
			damage *= 0.3F;
		} else if (source.getEntity() instanceof LivingEntity who && source.getDirectEntity() == who && who.getMainHandItem().is(ItemTags.PICKAXES)) {
			damage *= 2;
			this.dust(level, 24, 0.8);
			this.playSound(Noises.CRUMBLE, 1.5F, 0.8F);
		}
		boolean hurt = this.suffer(level, source, damage);
		int cracks = this.getHealth() < this.getMaxHealth() * 0.33F ? 2 : this.getHealth() < this.getMaxHealth() * 0.67F ? 1 : 0;
		if (cracks > this.entityData.get(CRACKS)) {
			this.entityData.set(CRACKS, cracks);
			this.dust(level, 90, 1.2);
			this.playSound(SoundEvents.TURTLE_EGG_CRACK, 3, 0.4F);
			this.playSound(SoundEvents.IRON_GOLEM_DAMAGE, 2, 0.6F);
		}
		return hurt;
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		this.bar.setVisible(false);
		this.dust(level, 200, 1.5);
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(32))) {
			Game.award(player, "sun_warden");
		}
		// What he kept is open now.
		BlockPos middle = this.home.equals(BlockPos.ZERO) ? this.blockPosition() : this.home;
		boolean opened = false;
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-22, -4, -22), middle.offset(22, 8, 22))) {
			if (level.getBlockState(pos).is(Content.SUN_DOOR)) {
				level.levelEvent(2001, pos, net.minecraft.world.level.block.Block.getId(level.getBlockState(pos)));
				level.setBlockAndUpdate(pos.immutable(), Blocks.AIR.defaultBlockState());
				opened = true;
			}
		}
		if (opened) {
			this.playSound(SoundEvents.PISTON_EXTEND, 3, 0.4F);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide()) {
			this.raiseO = this.raise;
			this.glowO = this.glow;
			Doing doing = this.doing();
			this.raise += ((doing == Doing.SLAMMING ? 1 : 0) - this.raise) * (doing == Doing.SLAMMING ? 0.14F : 0.5F);
			this.glow += ((doing == Doing.BURNING ? 1 : 0) - this.glow) * 0.12F;
		}
	}

	@Override
	public void move(Motion motion, float partialTick) {
		motion.a = Mth.lerp(partialTick, this.raiseO, this.raise);
		motion.b = Mth.lerp(partialTick, this.glowO, this.glow);
		motion.on = this.isAsleep();
		motion.look = motion.on ? 3 : this.entityData.get(CRACKS);
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		this.bar.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.bar.removePlayer(player);
	}

	@Override
	protected void write(Notes notes) {
		notes.put("Doing", this.isAsleep() ? 0 : 2);
		notes.put("Cracks", this.entityData.get(CRACKS));
		notes.put("HomeX", this.home.getX());
		notes.put("HomeY", this.home.getY());
		notes.put("HomeZ", this.home.getZ());
	}

	@Override
	protected void read(Notes notes) {
		this.entityData.set(DOING, notes.get("Doing", 0));
		this.entityData.set(CRACKS, notes.get("Cracks", 0));
		this.home = new BlockPos(notes.get("HomeX", 0), notes.get("HomeY", 0), notes.get("HomeZ", 0));
		this.bar.setVisible(!this.isAsleep());
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return !this.isAsleep();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.IRON_GOLEM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.IRON_GOLEM_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.2F, 0.6F);
	}

	@Override
	public float getVoicePitch() {
		return 0.6F;
	}
}
