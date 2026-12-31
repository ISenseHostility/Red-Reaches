package io.redreaches.forge;

import io.redreaches.client.RedReachesClient;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.RegisterEvent;

/** The player's side. Never touched on a server. */
final class RedReachesForgeClient {
	private RedReachesForgeClient() {
	}

	static void start(BusGroup mod) {
		RegisterEvent.getBus(mod).addListener(RedReachesForgeClient::register);
		EntityRenderersEvent.RegisterLayerDefinitions.BUS.addListener(event -> RedReachesClient.layers(event::registerLayerDefinition));
	}

	/** Renderers go by the names of what they draw. */
	private static void register(RegisterEvent event) {
		if (event.getRegistryKey().equals(ClientRegistries.ENTITY_RENDERER)) {
			RedReachesClient.renderers(new RedReachesClient.Renderers() {
				@Override
				public <T extends Entity> void add(EntityType<? extends T> type, EntityRendererProvider<T> renderer) {
					event.register(ClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), () -> renderer);
				}
			});
		}
	}
}
