package io.redreaches.fabric;

import io.redreaches.Content;
import io.redreaches.RedReaches;
import io.redreaches.platform.Game;
import io.redreaches.platform.Registrar;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;

public class RedReachesFabric implements ModInitializer, Registrar {
	@Override
	public void onInitialize() {
		Content.REGISTRIES.forEach(registry -> Content.register(registry, this));
		Content.attributes(FabricDefaultAttributeRegistry::register);
		ServerTickEvents.END_LEVEL_TICK.register(RedReaches::ticked);

		// The other loaders read this from data/redreaches/<loader>/biome_modifier.
		grow("reaches", GenerationStep.Decoration.UNDERGROUND_ORES, "turquoise_ore");
		grow("reaches", GenerationStep.Decoration.VEGETAL_DECORATION, "saguaro", "juniper", "sagebrush", "agave", "desert_marigold");
		grow("wooded", GenerationStep.Decoration.VEGETAL_DECORATION, "juniper_grove");
	}

	private static void grow(String where, GenerationStep.Decoration when, String... what) {
		TagKey<Biome> biomes = TagKey.create(Registries.BIOME, Game.id(where));
		for (String name : what) {
			BiomeModifications.addFeature(BiomeSelectors.tag(biomes), when, ResourceKey.create(Registries.PLACED_FEATURE, Game.id(name)));
		}
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> void put(ResourceKey<? extends Registry<T>> registry, String name, T thing) {
		Registry.register((Registry<T>) BuiltInRegistries.REGISTRY.getValueOrThrow((ResourceKey) registry), Game.id(name), thing);
	}

	@Override
	public CreativeModeTab.Builder tab() {
		return FabricCreativeModeTab.builder();
	}
}
