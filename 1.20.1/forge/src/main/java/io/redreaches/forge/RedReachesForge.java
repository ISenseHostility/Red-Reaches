package io.redreaches.forge;

import io.redreaches.Content;
import io.redreaches.RedReaches;
import io.redreaches.platform.Game;
import io.redreaches.platform.Registrar;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

@Mod(RedReaches.ID)
public class RedReachesForge {
	public RedReachesForge() {
		IEventBus mod = FMLJavaModLoadingContext.get().getModEventBus();
		mod.addListener(RedReachesForge::register);
		mod.addListener((EntityAttributeCreationEvent event) -> Content.attributes((type, attributes) -> event.put(type, attributes.build())));
		MinecraftForge.EVENT_BUS.addListener((TickEvent.LevelTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level) {
				RedReaches.ticked(level);
			}
		});

		if (FMLEnvironment.dist == Dist.CLIENT) {
			RedReachesForgeClient.start(mod);
		}
	}

	private static void register(RegisterEvent event) {
		Content.register(event.getRegistryKey(), new Registrar() {
			@Override
			public <T> void put(ResourceKey<? extends Registry<T>> registry, String name, T thing) {
				event.register(registry, Game.id(name), () -> thing);
			}

			@Override
			public CreativeModeTab.Builder tab() {
				return CreativeModeTab.builder();
			}
		});
	}
}
