package io.redreaches.platform;

import io.redreaches.RedReaches;
import io.redreaches.land.Layers;
import io.redreaches.land.Plot;
import io.redreaches.land.Site;
import io.redreaches.land.SitePiece;
import io.redreaches.land.SiteStructure;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Everything we ask of the game that its versions answer in different ways. */
public final class Game {
	private static final ResourceKey<StructureSet> LANDMARKS = ResourceKey.create(Registries.STRUCTURE_SET, id("landmarks"));
	/** In cells of the grid that landmarks are spread over. */
	private static final int LOOKS_FOR = 5;

	private Game() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(RedReaches.ID, path);
	}

	/** One of the game's own blocks, by its name. */
	public static Block block(String name) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(name));
	}

	/** One of the game's own sounds, by its name. */
	public static SoundEvent sound(String name) {
		return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(name));
	}

	// The world

	public static Layers layers(ServerLevel level) {
		return (Layers) level.getChunkSource().randomState().materialSystem();
	}

	public static boolean isDay(Level level) {
		return level.isBrightOutside();
	}

	public static boolean mobsMaySpawn(ServerLevel level) {
		return level.getGameRules().get(GameRules.SPAWN_MOBS);
	}

	/** Fences, panes and stairs look at their neighbours once those have been built as well. */
	public static void joinLater(WorldGenLevel level, BlockPos pos) {
		level.getChunk(pos).markPosForPostProcessing(pos);
	}

	/** Which of our sites is here, or right next to here. */
	public static @Nullable Site siteAt(ServerLevel level, BlockPos pos) {
		List<StructureStart> starts = level.structureManager().startsForStructure(pos.getX() >> 4, pos.getZ() >> 4, structure -> structure instanceof SiteStructure);
		for (StructureStart start : starts) {
			for (StructurePiece piece : start.getPieces()) {
				if (piece instanceof SitePiece site && piece.getBoundingBox().inflatedBy(6).isInside(pos)) {
					return site.plot().site();
				}
			}
		}
		return null;
	}

	/**
	 * Where one of our landmarks might stand, nearest first. Whether one really does takes a while to find out, so
	 * nobody should ask that about all of them at once.
	 */
	public static List<BlockPos> likelySites(ServerLevel level, BlockPos from) {
		StructureSet landmarks = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValue(LANDMARKS);
		if (landmarks == null || !(landmarks.placement() instanceof RandomSpreadStructurePlacement grid)) {
			return List.of();
		}
		List<BlockPos> all = new ArrayList<>();
		int x = Math.floorDiv(from.getX() >> 4, grid.spacing());
		int z = Math.floorDiv(from.getZ() >> 4, grid.spacing());
		for (int i = -LOOKS_FOR; i <= LOOKS_FOR; i++) {
			for (int j = -LOOKS_FOR; j <= LOOKS_FOR; j++) {
				BlockPos spot = grid.getPotentialStructureChunk(level.getSeed(), (x + i) * grid.spacing(), (z + j) * grid.spacing()).getMiddleBlockPosition(from.getY());
				boolean red = level.getUncachedBiome(spot.getX(), 160, spot.getZ()).is(BiomeTags.IS_BADLANDS);
				if (red && spot.distSqr(from) > 90 * 90 && grid.isStructureChunk(level.getChunkSource().getGeneratorState(), spot.getX() >> 4, spot.getZ() >> 4)) {
					all.add(spot);
				}
			}
		}
		all.sort(Comparator.comparingDouble(from::distSqr));
		return all;
	}

	/** The site of ours that begins in this chunk. */
	public static @Nullable Plot siteFrom(ServerLevel level, BlockPos pos) {
		for (StructureStart start : level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values()) {
			for (StructurePiece piece : start.getPieces()) {
				if (piece instanceof SitePiece site) {
					return site.plot();
				}
			}
		}
		return null;
	}

	/** Has a chest, or sand with something in it, filled from a loot table when it is first opened. */
	public static void stock(WorldGenLevel level, BlockPos pos, String table, long seed) {
		BlockEntity there = level.getBlockEntity(pos);
		if (there instanceof RandomizableContainerBlockEntity container) {
			container.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, id(table)), seed);
		} else if (there instanceof BrushableBlockEntity sand) {
			sand.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, id(table)), seed);
		}
	}

	public static List<ItemStack> roll(ServerLevel level, String table, Vec3 where) {
		LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, where).create(LootContextParamSets.CHEST);
		return level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id(table))).getRandomItems(params);
	}

	// Creatures

	/** Puts a creature that belongs to a place there, for good. */
	public static void settle(WorldGenLevel level, EntityType<? extends Mob> type, BlockPos pos, float yaw) {
		place(level, type, pos, yaw, true);
	}

	/** Lets a creature loose that may leave again. */
	public static void release(ServerLevel level, EntityType<? extends Mob> type, BlockPos pos, float yaw) {
		place(level, type, pos, yaw, false);
	}

	private static void place(WorldGenLevel level, EntityType<? extends Mob> type, BlockPos pos, float yaw, boolean stays) {
		Mob mob = type.create(level.getLevel(), stays ? EntitySpawnReason.STRUCTURE : EntitySpawnReason.NATURAL);
		if (mob == null) {
			return;
		}
		mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Mth.wrapDegrees(yaw), 0);
		mob.yBodyRot = mob.getYRot();
		mob.yHeadRot = mob.getYRot();
		if (stays) {
			mob.setPersistenceRequired();
		}
		level.addFreshEntity(mob);
	}

	public static boolean hurt(ServerLevel level, Entity target, DamageSource source, float damage) {
		return target.hurtServer(level, source, damage);
	}

	public static void burn(Entity target, int seconds) {
		target.igniteForSeconds(seconds);
	}

	public static void shove(LivingEntity target, double power, double x, double z, DamageSource source, float damage) {
		target.knockback(power, x, z, source, damage);
	}

	/** Tells everyone, itself included, that something has just been given a push. */
	public static void nudge(Entity entity) {
		entity.syncVelocity = true;
	}

	public static void hold(LivingEntity target, int ticks) {
		target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 4));
	}

	public static void scare(LivingEntity target, int ticks) {
		target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 1));
	}

	/** Has something that lies around stay there until somebody takes it. */
	public static void keep(ItemEntity item) {
		item.setUnlimitedLifetime();
		item.setPermanentlyInvulnerable(true);
	}

	public static ServerBossEvent bossBar(LivingEntity boss) {
		return new ServerBossEvent(Mth.createInsecureUUID(boss.getRandom()), boss.getType().getDescription(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_6);
	}

	// Players and what they hold

	/** A line above the hotbar. */
	public static void tell(Player player, Component message) {
		if (player instanceof ServerPlayer there) {
			there.sendOverlayMessage(message);
		}
	}

	/** Awards one of our advancements. They use a single criterion called "done" that only code can meet. */
	public static void award(ServerPlayer player, String name) {
		AdvancementHolder advancement = player.level().getServer().getAdvancements().get(id("reaches/" + name));
		if (advancement != null) {
			player.getAdvancements().award(advancement, "done");
		}
	}

	public static void use(ItemStack stack, int count, Player by) {
		if (!by.isCreative()) {
			stack.shrink(count);
		}
	}

	public static void wear(ItemStack stack, Player by, InteractionHand hand) {
		stack.hurtAndBreak(1, by, hand);
	}

	public static ParticleOptions crumbs(Item item) {
		return new ItemParticleOption(ParticleTypes.ITEM, item);
	}

	// Saved data

	public static String text(CompoundTag tag, String key) {
		return tag.getStringOr(key, "");
	}

	public static int number(CompoundTag tag, String key) {
		return tag.getIntOr(key, 0);
	}

	public static long big(CompoundTag tag, String key) {
		return tag.getLongOr(key, 0);
	}
}
