package io.redreaches.neoforge;

import io.redreaches.RedReaches;
import io.redreaches.client.RedReachesClient;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = RedReaches.ID, dist = Dist.CLIENT)
public class RedReachesNeoForgeClient {
	public RedReachesNeoForgeClient(IEventBus mod) {
		mod.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> RedReachesClient.layers(event::registerLayerDefinition));
		mod.addListener(RedReachesNeoForgeClient::renderers);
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
