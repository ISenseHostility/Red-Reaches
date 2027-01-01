package io.redreaches.test;

import com.mojang.datafixers.util.Pair;
import io.redreaches.land.SitePiece;
import io.redreaches.platform.Game;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;

/** What the tests ask of the game that its versions answer in different ways. */
final class Props {
	private Props() {
	}

	/** The names of the rules for the time, the weather and the spawning of creatures. */
	static final List<String> RULES = List.of("advance_time", "advance_weather", "spawn_mobs");

	static BlockPos nearest(ServerLevel level, String site, BlockPos from, int cells) {
		ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, Game.id(site));
		Registry<Structure> registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		Holder<Structure> holder = registry.getOrThrow(key);
		Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder), from, cells, false);
		return found == null ? null : found.getFirst();
	}

	/** Whether these will be badlands, without making them. */
	static boolean isRed(ServerLevel level, BlockPos pos) {
		return level.getUncachedBiome(pos.getX(), 120, pos.getZ()).is(BiomeTags.IS_BADLANDS);
	}

	/** The site that starts in the chunk of that place. */
	static SitePiece piece(ServerLevel level, BlockPos at) {
		return level.getChunk(at.getX() >> 4, at.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values().stream().flatMap(start -> start.getPieces().stream())
			.filter(piece -> piece instanceof SitePiece).map(piece -> (SitePiece) piece).findFirst().orElse(null);
	}

	/** Which of our sites starts in that chunk. */
	static String starts(ServerLevel level, int x, int z) {
		SitePiece piece = piece(level, new BlockPos(x << 4, 0, z << 4));
		return piece == null ? "nothing" : piece.plot().site().id();
	}

	static void select(ServerPlayer player, int slot) {
		player.getInventory().setSelectedSlot(slot);
	}

	static List<String> recipes(MinecraftServer server) {
		return server.getRecipeManager().getRecipes().stream().map(recipe -> recipe.id().identifier().toString()).toList();
	}

	/** Whether there is such an advancement, and whether the player has it: 0, 1 or 2. */
	static int advancement(MinecraftServer server, ServerPlayer player, String name) {
		AdvancementHolder there = server.getAdvancements().get(Game.id(name));
		return there == null ? 0 : player.getAdvancements().getOrStartProgress(there).isDone() ? 2 : 1;
	}

	/** How many of our files of one kind there are. */
	static int files(MinecraftServer server, String... folders) {
		int count = 0;
		for (String folder : folders) {
			count += server.getResourceManager().listResources(folder, name -> name.getNamespace().equals("redreaches") && name.getPath().endsWith(".json")).size();
		}
		return count;
	}

	/** Our loot tables, by name. */
	static List<String> tables(MinecraftServer server) {
		String folder = "loot_table";
		return server.getResourceManager().listResources(folder, name -> name.getNamespace().equals("redreaches")).keySet().stream()
			.map(name -> name.getPath().substring(folder.length() + 1).replace(".json", "")).sorted().toList();
	}

	static int recipeFiles(MinecraftServer server) {
		return files(server, "recipe");
	}

	static int advancementFiles(MinecraftServer server) {
		return files(server, "advancement");
	}

	static int advancements(MinecraftServer server) {
		return (int) server.getAdvancements().getAllAdvancements().stream().filter(one -> one.id().getNamespace().equals("redreaches")).count();
	}

	/** What the advancements are called, and what they say. */
	static List<Component> titles(MinecraftServer server) {
		List<Component> all = new ArrayList<>();
		for (AdvancementHolder one : server.getAdvancements().getAllAdvancements()) {
			if (one.id().getNamespace().equals("redreaches") && one.value().display().isPresent()) {
				all.add(one.value().display().get().title());
				all.add(one.value().display().get().description());
			}
		}
		return all;
	}

	/** Has someone throw something away. */
	static void toss(ServerPlayer player, ItemStack stack) {
		ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY() + 1, player.getZ(), stack);
		item.setThrower(player);
		player.level().addFreshEntity(item);
	}

	static void click(ServerPlayer player, Entity on) {
		player.interactOn(on, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	static boolean isPoisoned(LivingEntity one) {
		return one.hasEffect(MobEffects.POISON);
	}

	static boolean isWeak(LivingEntity one) {
		return one.hasEffect(MobEffects.WEAKNESS);
	}

	static Mob mob(ServerLevel level, String name) {
		return (Mob) (name.equals("pig") ? EntityTypes.PIG : name.equals("horse") ? EntityTypes.HORSE : EntityTypes.HUSK).create(level, EntitySpawnReason.COMMAND);
	}

	static void put(Entity one, Vec3 at) {
		one.snapTo(at.x, at.y, at.z, 0, 0);
	}

	static List<ItemStack> drops(ServerLevel level, BlockState state, BlockPos pos, ServerPlayer player, ItemStack tool) {
		return Block.getDrops(state, level, pos, null, player, tool);
	}

	static List<Item> items() {
		return BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("redreaches")).toList();
	}

	static List<Block> blocks() {
		return BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("redreaches")).toList();
	}

	static List<EntityType<?>> creatures() {
		List<EntityType<?>> all = new ArrayList<>();
		BuiltInRegistries.ENTITY_TYPE.forEach(type -> {
			if (BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals("redreaches")) {
				all.add(type);
			}
		});
		return all;
	}
}
