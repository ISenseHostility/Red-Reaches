package io.redreaches;

import io.redreaches.block.DesertPlantBlock;
import io.redreaches.block.JuniperSaplingBlock;
import io.redreaches.block.SaguaroBlock;
import io.redreaches.block.SunSealBlock;
import io.redreaches.creature.Drifter;
import io.redreaches.creature.DustDevil;
import io.redreaches.creature.Rattlesnake;
import io.redreaches.creature.SunWarden;
import io.redreaches.creature.Tumbleweed;
import io.redreaches.creature.Vulture;
import io.redreaches.item.DriftersIron;
import io.redreaches.item.GoldPan;
import io.redreaches.item.Keepsake;
import io.redreaches.item.Lasso;
import io.redreaches.item.SnakeRattle;
import io.redreaches.item.Sunstone;
import io.redreaches.land.SitePiece;
import io.redreaches.plant.Growth;
import io.redreaches.platform.Make;
import io.redreaches.platform.Registrar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** Everything the mod adds to the game's registries. */
public final class Content {
	/** In the order in which they have to be filled: later ones need earlier ones. */
	public static final List<ResourceKey<? extends Registry<?>>> REGISTRIES = List.of(
		Registries.BLOCK, Registries.ENTITY_TYPE, Registries.ITEM, Make.FEATURES, Registries.STRUCTURE_PIECE, Registries.STRUCTURE_TYPE, Registries.CREATIVE_MODE_TAB
	);

	public static Block SAGUARO;
	public static Block JUNIPER_LOG;
	public static Block JUNIPER_PLANKS;
	public static Block JUNIPER_STAIRS;
	public static Block JUNIPER_SLAB;
	public static Block JUNIPER_FENCE;
	public static Block JUNIPER_LEAVES;
	public static Block JUNIPER_SAPLING;
	public static Block AGAVE;
	public static Block SAGEBRUSH;
	public static Block DESERT_MARIGOLD;
	public static Block WEATHERED_PLANKS;
	public static Block WEATHERED_STAIRS;
	public static Block WEATHERED_SLAB;
	public static Block ADOBE;
	public static Block ADOBE_STAIRS;
	public static Block ADOBE_SLAB;
	public static Block PAINTED_ADOBE;
	public static Block SUN_CARVING;
	public static Block TURQUOISE_ORE;
	public static Block TURQUOISE_BLOCK;
	public static Block SUN_SEAL;
	public static Block SUN_DOOR;

	public static Item SAGUARO_FRUIT;
	public static Item TURQUOISE;
	public static Item GOLD_PAN;
	public static Item LASSO;
	public static Item SNAKE_RATTLE;
	public static Item DRIFTERS_IRON;
	public static Item SUN_DISC;
	public static Item SUNSTONE;

	public static EntityType<Vulture> VULTURE;
	public static EntityType<Rattlesnake> RATTLESNAKE;
	public static EntityType<Drifter> DRIFTER;
	public static EntityType<SunWarden> SUN_WARDEN;
	public static EntityType<Tumbleweed> TUMBLEWEED;
	public static EntityType<DustDevil> DUST_DEVIL;

	public static final StructurePieceType SITE_PIECE = (context, tag) -> new SitePiece(tag);

	private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
	private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
	private static final Map<String, EntityType<?>> CREATURES = new LinkedHashMap<>();

	private Content() {
	}

	/** Fills one registry, at the moment the game is ready for it. */
	public static void register(ResourceKey<? extends Registry<?>> registry, Registrar to) {
		if (registry.equals(Registries.BLOCK)) {
			blocks();
			BLOCKS.forEach((name, block) -> to.put(Registries.BLOCK, name, block));
		} else if (registry.equals(Registries.ENTITY_TYPE)) {
			creatures();
			CREATURES.forEach((name, type) -> to.put(Registries.ENTITY_TYPE, name, type));
		} else if (registry.equals(Registries.ITEM)) {
			items();
			ITEMS.forEach((name, item) -> to.put(Registries.ITEM, name, item));
		} else if (registry.equals(Make.FEATURES)) {
			Make.feature(to, "saguaro", Growth::saguaro);
			Make.feature(to, "juniper", Growth::juniper);
		} else if (registry.equals(Registries.STRUCTURE_PIECE)) {
			to.put(Registries.STRUCTURE_PIECE, "site", SITE_PIECE);
		} else if (registry.equals(Registries.STRUCTURE_TYPE)) {
			Make.structures(to, "site");
		} else if (registry.equals(Registries.CREATIVE_MODE_TAB)) {
			to.put(Registries.CREATIVE_MODE_TAB, "red_reaches", Make.tab(to.tab(), "itemGroup.redreaches", () -> SUN_DISC, ITEMS.values()));
		}
	}

	public static void attributes(BiConsumer<EntityType<? extends LivingEntity>, AttributeSupplier.Builder> to) {
		to.accept(VULTURE, Vulture.createAttributes());
		to.accept(RATTLESNAKE, Rattlesnake.createAttributes());
		to.accept(DRIFTER, Drifter.createAttributes());
		to.accept(SUN_WARDEN, SunWarden.createAttributes());
		to.accept(TUMBLEWEED, Tumbleweed.createAttributes());
		to.accept(DUST_DEVIL, DustDevil.createAttributes());
	}

	private static Block block(String name, Block like, Function<BlockBehaviour.Properties, Block> maker) {
		Block block = maker.apply(Make.like(name, like));
		BLOCKS.put(name, block);
		return block;
	}

	private static Item item(String name, Function<Item.Properties, Item> maker) {
		Item item = maker.apply(Make.item(name));
		ITEMS.put(name, item);
		return item;
	}

	private static void blocks() {
		ADOBE = block("adobe", Blocks.TERRACOTTA, Block::new);
		ADOBE_STAIRS = block("adobe_stairs", Blocks.TERRACOTTA, p -> Make.stairs(ADOBE, p));
		ADOBE_SLAB = block("adobe_slab", Blocks.TERRACOTTA, SlabBlock::new);
		PAINTED_ADOBE = block("painted_adobe", Blocks.TERRACOTTA, Block::new);
		SUN_CARVING = block("sun_carving", Blocks.CHISELED_RED_SANDSTONE, Block::new);
		TURQUOISE_ORE = block("turquoise_ore", Blocks.TERRACOTTA, p -> new Block(p.strength(2.5F, 3)));
		TURQUOISE_BLOCK = block("turquoise_block", Blocks.LAPIS_BLOCK, Block::new);

		JUNIPER_LOG = block("juniper_log", Blocks.ACACIA_LOG, RotatedPillarBlock::new);
		JUNIPER_PLANKS = block("juniper_planks", Blocks.ACACIA_PLANKS, Block::new);
		JUNIPER_STAIRS = block("juniper_stairs", Blocks.ACACIA_PLANKS, p -> Make.stairs(JUNIPER_PLANKS, p));
		JUNIPER_SLAB = block("juniper_slab", Blocks.ACACIA_PLANKS, SlabBlock::new);
		JUNIPER_FENCE = block("juniper_fence", Blocks.ACACIA_FENCE, FenceBlock::new);
		JUNIPER_LEAVES = block("juniper_leaves", Blocks.ACACIA_LEAVES, Make::leaves);
		JUNIPER_SAPLING = block("juniper_sapling", Blocks.ACACIA_SAPLING, JuniperSaplingBlock::new);
		WEATHERED_PLANKS = block("weathered_planks", Blocks.SPRUCE_PLANKS, Block::new);
		WEATHERED_STAIRS = block("weathered_stairs", Blocks.SPRUCE_PLANKS, p -> Make.stairs(WEATHERED_PLANKS, p));
		WEATHERED_SLAB = block("weathered_slab", Blocks.SPRUCE_PLANKS, SlabBlock::new);

		SAGUARO = block("saguaro", Blocks.CACTUS, p -> new SaguaroBlock(p.strength(0.6F)));
		AGAVE = block("agave", Blocks.DEAD_BUSH, p -> new DesertPlantBlock(p, 12, 13));
		SAGEBRUSH = block("sagebrush", Blocks.DEAD_BUSH, p -> new DesertPlantBlock(p, 12, 11));
		DESERT_MARIGOLD = block("desert_marigold", Blocks.DANDELION, p -> new DesertPlantBlock(p, 8, 10));

		SUN_SEAL = block("sun_seal", Blocks.CHISELED_RED_SANDSTONE, p -> new SunSealBlock(p.strength(-1, 3600000).noOcclusion().lightLevel(state -> 7)));
		SUN_DOOR = block("sun_door", Blocks.CHISELED_RED_SANDSTONE, p -> new Block(p.strength(-1, 3600000).lightLevel(state -> 4)));
	}

	private static void creatures() {
		VULTURE = Make.creature(CREATURES, "vulture", Vulture::new, MobCategory.AMBIENT, 0.9F, 0.8F, 0.6F, 12);
		RATTLESNAKE = Make.creature(CREATURES, "rattlesnake", Rattlesnake::new, MobCategory.AMBIENT, 0.8F, 0.4F, 0.3F, 8);
		DRIFTER = Make.creature(CREATURES, "drifter", Drifter::new, MobCategory.MONSTER, 0.6F, 1.95F, 1.7F, 10);
		SUN_WARDEN = Make.creature(CREATURES, "sun_warden", SunWarden::new, MobCategory.MONSTER, 1.8F, 3.4F, 2.9F, 10);
		TUMBLEWEED = Make.creature(CREATURES, "tumbleweed", Tumbleweed::new, MobCategory.MISC, 0.8F, 0.8F, 0.4F, 8);
		DUST_DEVIL = Make.creature(CREATURES, "dust_devil", DustDevil::new, MobCategory.MISC, 1.6F, 4.0F, 1.0F, 10);
	}

	private static void items() {
		BLOCKS.forEach((name, block) -> ITEMS.put(name, Make.blockItem(name, block)));
		SAGUARO_FRUIT = item("saguaro_fruit", p -> new Item(p.food(Make.food(4, 0.4F))));
		TURQUOISE = item("turquoise", Item::new);
		GOLD_PAN = item("gold_pan", p -> new GoldPan(p.durability(192)));
		LASSO = item("lasso", p -> new Lasso(p.durability(128)));
		SNAKE_RATTLE = item("snake_rattle", p -> new SnakeRattle(p.durability(64)));
		DRIFTERS_IRON = item("drifters_iron", p -> new DriftersIron(p.durability(240).rarity(Rarity.RARE)));
		SUN_DISC = item("sun_disc", p -> new Keepsake(p.stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
		SUNSTONE = item("sunstone", p -> new Sunstone(p.durability(Sunstone.HOLDS + 1).rarity(Rarity.EPIC).fireResistant()));
		ITEMS.put("vulture_spawn_egg", Make.egg("vulture_spawn_egg", VULTURE));
		ITEMS.put("rattlesnake_spawn_egg", Make.egg("rattlesnake_spawn_egg", RATTLESNAKE));
		ITEMS.put("drifter_spawn_egg", Make.egg("drifter_spawn_egg", DRIFTER));
		ITEMS.put("tumbleweed_spawn_egg", Make.egg("tumbleweed_spawn_egg", TUMBLEWEED));
	}
}
