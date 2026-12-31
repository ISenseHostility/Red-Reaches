package io.redreaches.fabric;

import io.redreaches.client.RedReachesClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public class RedReachesFabricClient implements ClientModInitializer, RedReachesClient.Renderers {
	@Override
	public void onInitializeClient() {
		RedReachesClient.layers((layer, shape) -> EntityModelLayerRegistry.registerModelLayer(layer, shape::get));
		RedReachesClient.renderers(this);
		RedReachesClient.seeThrough(BlockRenderLayerMap.INSTANCE::putBlock);
	}

	@Override
	public <T extends Entity> void add(EntityType<? extends T> type, EntityRendererProvider<T> renderer) {
		EntityRendererRegistry.register(type, renderer);
	}
}
