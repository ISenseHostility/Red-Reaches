package io.redreaches.platform;

import com.mojang.serialization.MapCodec;
import io.redreaches.land.SiteStructure;
import io.redreaches.plant.Growing;
import io.redreaches.plant.Plant;
import java.util.Collection;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Puts new things together the way this version of the game wants it. */
public final class Make {
	public static final ResourceKey<Registry<MapCodec<? extends Feature>>> FEATURES = Registries.FEATURE_TYPE;

	private Make() {
	}

	private static <T> ResourceKey<T> key(ResourceKey<Registry<T>> registry, String name) {
		return ResourceKey.create(registry, Game.id(name));
	}

	/** The properties of a block that feels like one of the game's own. */
	public static BlockBehaviour.Properties like(String name, Block other) {
		return BlockBehaviour.Properties.ofFullCopy(other).setId(key(Registries.BLOCK, name));
	}

	public static Block stairs(Block of, BlockBehaviour.Properties properties) {
		return new StairBlock(of.defaultBlockState(), properties) { };
	}

	public static Block leaves(BlockBehaviour.Properties properties) {
		return new TintedParticleLeavesBlock(0.01F, properties);
	}

	public static Item.Properties item(String name) {
		return new Item.Properties().setId(key(Registries.ITEM, name));
	}

	public static Item blockItem(String name, Block block) {
		return new BlockItem(block, item(name).useBlockDescriptionPrefix());
	}

	public static Item egg(String name, EntityType<? extends Mob> type) {
		return new SpawnEggItem(item(name).spawns(type).dispensed(DispenseBehaviorIds.SPAWN_EGG));
	}

	public static FoodProperties food(int nutrition, float saturation) {
		return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
	}

	public static <T extends Entity> EntityType<T> creature(Map<String, EntityType<?>> into, String name, EntityType.EntityFactory<T> maker, MobCategory category, float wide, float high, float eyes, int range) {
		EntityType.Builder<T> builder = EntityType.Builder.of(maker, category).sized(wide, high).clientTrackingRange(range);
		builder.eyeHeight(eyes);
		EntityType<T> type = builder.build(key(Registries.ENTITY_TYPE, name));
		into.put(name, type);
		return type;
	}

	public static void feature(Registrar to, String name, Plant plant) {
		to.put(FEATURES, name, new Growing(plant).codec());
	}

	public static void structures(Registrar to, String name) {
		to.put(Registries.STRUCTURE_TYPE, name, SiteStructure.TYPE);
	}

	public static CreativeModeTab tab(CreativeModeTab.Builder builder, String title, Supplier<Item> icon, Collection<Item> items) {
		return builder.title(Component.translatable(title)).icon(() -> new ItemStack(icon.get())).displayItems((parameters, output) -> items.forEach(output::accept)).build();
	}
}
