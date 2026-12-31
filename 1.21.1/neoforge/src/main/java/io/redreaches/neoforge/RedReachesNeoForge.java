package io.redreaches.neoforge;

import io.redreaches.Content;
import io.redreaches.RedReaches;
import io.redreaches.platform.Game;
import io.redreaches.platform.Registrar;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(RedReaches.ID)
public class RedReachesNeoForge {
	public RedReachesNeoForge(IEventBus mod) {
		mod.addListener(RedReachesNeoForge::register);
		mod.addListener((EntityAttributeCreationEvent event) -> Content.attributes((type, attributes) -> event.put(type, attributes.build())));
		NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
			if (event.getLevel() instanceof ServerLevel level) {
				RedReaches.ticked(level);
			}
		});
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
