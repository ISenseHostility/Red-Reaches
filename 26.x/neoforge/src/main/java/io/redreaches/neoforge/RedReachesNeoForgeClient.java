package io.redreaches.neoforge;

import io.redreaches.RedReaches;
import io.redreaches.client.RedReachesClient;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(value = RedReaches.ID, dist = Dist.CLIENT)
public class RedReachesNeoForgeClient {
	public RedReachesNeoForgeClient(IEventBus mod) {
		mod.addListener(RedReachesNeoForgeClient::register);
		mod.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> RedReachesClient.layers(event::registerLayerDefinition));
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
