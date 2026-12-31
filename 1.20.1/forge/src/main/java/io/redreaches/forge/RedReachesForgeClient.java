package io.redreaches.forge;

import io.redreaches.client.RedReachesClient;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** The player's side. Never touched on a server. */
final class RedReachesForgeClient {
	private RedReachesForgeClient() {
	}

	static void start(IEventBus mod) {
		mod.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> RedReachesClient.layers(event::registerLayerDefinition));
		mod.addListener(RedReachesForgeClient::renderers);
		mod.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> RedReachesClient.seeThrough(ItemBlockRenderTypes::setRenderLayer)));
	}

	private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
		RedReachesClient.renderers(new RedReachesClient.Renderers() {
			@Override
			public <T extends Entity> void add(EntityType<? extends T> type, EntityRendererProvider<T> renderer) {
				event.registerEntityRenderer(type, renderer);
			}
		});
	}
}
