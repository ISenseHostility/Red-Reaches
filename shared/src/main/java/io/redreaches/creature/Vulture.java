package io.redreaches.creature;

import io.redreaches.Noises;
import io.redreaches.land.Grain;
import io.redreaches.land.Plot;
import io.redreaches.land.Site;
import io.redreaches.platform.Beast;
import io.redreaches.platform.Facts;
import io.redreaches.platform.Game;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Goes round in circles, high up. It keeps an eye on whoever is not doing well. Throw it something rotten and it
 * remembers: it flies ahead to the nearest place worth seeing, and waits when you fall behind.
 */
public class Vulture extends Beast implements Motion.Maker {
	private static final EntityDataAccessor<Boolean> GROUNDED = SynchedEntityData.defineId(Vulture.class, EntityDataSerializers.BOOLEAN);
	private static final int GUIDES_FOR = 20 * 240;

	private Vec3 middle = Vec3.ZERO;
	private double wide = 12;
	private float around;
	private int spin = 1;
	private int eating;
	private int guiding;
	/** Places it could mean, nearest first. */
	private final Deque<BlockPos> ideas = new ArrayDeque<>();
	private BlockPos goal;
	private int friend = -1;
	private float bank;
	private float bankO;
	private float flap;
	private float flapO;

	public Vulture(EntityType<? extends Vulture> type, Level level) {
		super(type, level);
		this.setNoGravity(true);
		this.around = this.random.nextFloat() * 360;
		this.spin = this.random.nextBoolean() ? 1 : -1;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.2);
	}

	@Override
	protected void facts(Facts facts) {
		facts.define(GROUNDED, false);
	}

	public boolean isGrounded() {
		return this.entityData.get(GROUNDED);
	}

	public boolean isGuiding() {
		return this.guiding > 0;
	}

	public BlockPos goal() {
		return this.goal;
	}

	@Override
	protected void live(ServerLevel level) {
		if (this.eating > 0) {
			this.eat(level);
			return;
		}

		ItemEntity meal = level.getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(28, 40, 28), item -> item.getItem().is(Items.ROTTEN_FLESH) && item.onGround() && !item.isRemoved()).stream()
			.min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
		if (meal != null && this.guiding == 0) {
			this.steer(meal.position().add(0, 0.2, 0), 0.42, 0.16);
			if (this.distanceToSqr(meal) < 2.4) {
				this.friend = meal.getOwner() != null ? meal.getOwner().getId() : -1;
				ItemStack rest = meal.getItem().copy();
				rest.shrink(1);
				if (rest.isEmpty()) {
					meal.discard();
				} else {
					meal.setItem(rest);
				}
				this.eating = 60;
				this.entityData.set(GROUNDED, true);
				this.goal = null;
				this.ideas.clear();
				if (this.friend != -1) {
					this.ideas.addAll(Game.likelySites(level, this.blockPosition()));
				}
			}
			return;
		}

		this.chooseMiddle(level);
		this.around += this.spin * (float) (0.36 / this.wide * Mth.RAD_TO_DEG);
		Vec3 next = this.middle.add(Math.cos(this.around * Mth.DEG_TO_RAD) * this.wide, 1.5 * Math.sin(this.tickCount * 0.03), Math.sin(this.around * Mth.DEG_TO_RAD) * this.wide);
		this.steer(next, 0.38, 0.07);
	}

	private void eat(ServerLevel level) {
		this.setDeltaMovement(0, this.onGround() ? 0 : -0.15, 0);
		if (--this.eating % 8 == 0) {
			level.sendParticles(Game.crumbs(Items.ROTTEN_FLESH), this.getX(), this.getY() + 0.3, this.getZ(), 5, 0.15, 0.1, 0.15, 0.04);
			this.playSound(Noises.MUNCH, 0.6F, 0.8F);
		}
		// It thinks while it eats, about one place at a time.
		if (this.eating % 6 == 0 && this.goal == null && !this.ideas.isEmpty()) {
			Plot idea = Game.siteFrom(level, this.ideas.poll());
			this.goal = idea != null && (idea.site() == Site.GHOST_TOWN || idea.site() == Site.HOLLOW_MESA) ? idea.at() : null;
			this.eating = this.goal == null && !this.ideas.isEmpty() ? Math.max(this.eating, 7) : this.eating;
		}
		if (this.eating > 0) {
			return;
		}

		this.ideas.clear();
		this.entityData.set(GROUNDED, false);
		this.heal(6);
		if (level.getEntity(this.friend) instanceof ServerPlayer player) {
			if (this.goal != null) {
				this.guiding = GUIDES_FOR;
				this.middle = this.position();
				this.setPersistenceRequired();
				Game.tell(player, Component.translatable("entity.redreaches.vulture.guides"));
				Game.award(player, "guided");
			} else {
				Game.tell(player, Component.translatable("entity.redreaches.vulture.lost"));
			}
		}
	}

	private void chooseMiddle(ServerLevel level) {
		if (this.guiding > 0) {
			this.guiding--;
			this.wide = 5;
			boolean here = Math.hypot(this.goal.getX() - this.getX(), this.goal.getZ() - this.getZ()) < 20;
			if (level.getEntity(this.friend) instanceof Player player && player.isAlive()) {
				double ahead = Math.hypot(player.getX() - this.getX(), player.getZ() - this.getZ());
				// On ahead, or back a little to whoever has lost sight of it.
				Vec3 next = ahead > 44 ? player.position() : !here && ahead < 26 ? Vec3.atCenterOf(this.goal) : null;
				if (next != null) {
					Vec3 way = new Vec3(next.x - this.middle.x, 0, next.z - this.middle.z).normalize();
					this.middle = this.above(level, this.middle.add(way.scale(0.36)), 13);
				}
				if (here && ahead < 24) {
					this.guiding = 0;
				}
			} else {
				this.guiding = 0;
			}
			return;
		}

		if (this.tickCount % 40 != 1 && this.middle != Vec3.ZERO) {
			return;
		}
		// Someone who is nearly done for is the most interesting thing around.
		Player weak = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), 64, other -> other instanceof Player player && !player.isCreative() && !player.isSpectator() && player.getHealth() <= player.getMaxHealth() * 0.4F);
		if (weak != null) {
			this.wide = 6;
			this.middle = this.above(level, weak.position(), 9);
		} else {
			if (this.middle == Vec3.ZERO || this.random.nextInt(14) == 0) {
				this.middle = this.position().add(this.random.nextInt(49) - 24, 0, this.random.nextInt(49) - 24);
				this.wide = 9 + this.random.nextInt(9);
			}
			this.middle = this.above(level, this.middle, 19);
		}
	}

	private Vec3 above(ServerLevel level, Vec3 where, double by) {
		double want = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(where.x), Mth.floor(where.z)) + by;
		double y = this.middle == Vec3.ZERO ? this.getY() : this.middle.y;
		return new Vec3(where.x, y + Grain.clamp(want - y, -3, 3), where.z);
	}

	private void steer(Vec3 to, double speed, double turn) {
		Vec3 way = to.subtract(this.position());
		double far = way.length();
		Vec3 want = far < 0.01 ? Vec3.ZERO : way.scale(Math.min(speed, far) / far);
		this.setDeltaMovement(this.getDeltaMovement().lerp(want, turn));
	}

	@Override
	public void travel(Vec3 input) {
		if (this.level().isClientSide() || !this.isAlive()) {
			if (!this.isAlive()) {
				this.setDeltaMovement(this.getDeltaMovement().multiply(0.95, 1, 0.95).add(0, -0.06, 0));
				this.move(MoverType.SELF, this.getDeltaMovement());
			}
			return;
		}
		this.move(MoverType.SELF, this.getDeltaMovement());
		Vec3 going = this.getDeltaMovement();
		if (going.horizontalDistanceSqr() > 0.002) {
			float yaw = (float) (Mth.atan2(going.z, going.x) * Mth.RAD_TO_DEG) - 90;
			this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 9));
			this.yBodyRot = this.getYRot();
			this.yHeadRot = this.getYRot();
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide()) {
			this.bankO = this.bank;
			this.flapO = this.flap;
			float turned = Mth.wrapDegrees(this.yBodyRot - this.yBodyRotO);
			this.bank += ((float) Grain.clamp(turned * 5, -38, 38) - this.bank) * 0.12F;
			// It would rather not beat its wings at all.
			boolean works = this.getY() > this.yo + 0.05 || this.tickCount % 160 < 24;
			this.flap += ((works ? 1 : 0) - this.flap) * 0.15F;
		}
	}

	@Override
	public void move(Motion motion, float partialTick) {
		motion.on = this.isGrounded();
		motion.a = Mth.lerp(partialTick, this.bankO, this.bank);
		motion.b = Mth.lerp(partialTick, this.flapO, this.flap);
		motion.c = motion.on ? Math.max(0, Mth.sin(motion.age * 0.7F)) : 0;
	}

	@Override
	protected boolean struck(ServerLevel level, DamageSource source, float damage) {
		this.eating = 0;
		this.guiding = 0;
		this.entityData.set(GROUNDED, false);
		this.setDeltaMovement(this.getDeltaMovement().add(0, 0.3, 0));
		return this.suffer(level, source, damage);
	}

	@Override
	protected boolean isLight() {
		return true;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return this.guiding == 0 && !this.hasCustomName();
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return this.random.nextInt(3) == 0 ? SoundEvents.PARROT_IMITATE_VEX : null;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.PARROT_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.PARROT_DEATH;
	}

	@Override
	public float getVoicePitch() {
		return 0.55F;
	}
}
