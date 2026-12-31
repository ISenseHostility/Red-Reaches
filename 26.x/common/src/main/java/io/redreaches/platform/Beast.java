package io.redreaches.platform;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What every creature of ours is built on. It hides what this version of the game does in its own way. */
public abstract class Beast extends PathfinderMob {
	protected Beast(EntityType<? extends Beast> type, Level level) {
		super(type, level);
	}

	/** What players who see it have to know. Called while it is still being put together. */
	protected void facts(Facts facts) {
	}

	/** One tick of its own will, on the server. */
	protected void live(ServerLevel level) {
	}

	/** Somebody hits it. */
	protected boolean struck(ServerLevel level, DamageSource source, float damage) {
		return this.suffer(level, source, damage);
	}

	protected void write(Notes notes) {
	}

	protected void read(Notes notes) {
	}

	/** Whether it never falls hard. */
	protected boolean isLight() {
		return false;
	}

	/** Takes the damage, without asking further. */
	protected final boolean suffer(ServerLevel level, DamageSource source, float damage) {
		return super.hurtServer(level, source, damage);
	}

	protected final boolean bite(ServerLevel level, Entity target) {
		return this.doHurtTarget(level, target);
	}

	protected final void setExperience(int experience) {
		this.xpReward = experience;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		this.facts(builder::define);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		this.live(level);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return this.isAlive() ? this.struck(level, source, damage) : super.hurtServer(level, source, damage);
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
		return !this.isLight() && super.causeFallDamage(distance, multiplier, source);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		this.write(new Saved(null, output));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.read(new Saved(input, null));
	}

	private record Saved(ValueInput input, ValueOutput output) implements Notes {
		@Override
		public void put(String key, int value) {
			this.output.putInt(key, value);
		}

		@Override
		public void put(String key, boolean value) {
			this.output.putBoolean(key, value);
		}

		@Override
		public int get(String key, int otherwise) {
			return this.input.getIntOr(key, otherwise);
		}

		@Override
		public boolean get(String key, boolean otherwise) {
			return this.input.getBooleanOr(key, otherwise);
		}
	}
}
