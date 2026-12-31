package io.redreaches.fabric;

import io.redreaches.client.RedReachesClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.WritableRegistry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public class RedReachesFabricClient implements ClientModInitializer, RedReachesClient.Renderers {
	@Override
	public void onInitializeClient() {
		RedReachesClient.layers((layer, shape) -> ModelLayerRegistry.registerModelLayer(layer, shape::get));
		RedReachesClient.renderers(this);
	}

	@Override
	public <T extends Entity> void add(EntityType<? extends T> type, EntityRendererProvider<T> renderer) {
		EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, type, renderer);
	}
}
