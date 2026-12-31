package io.redreaches.plant;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Lets one of our plants come up by itself while the world is made. */
public final class Growing extends Feature<NoneFeatureConfiguration> {
	private final Plant plant;

	public Growing(Plant plant) {
		super(NoneFeatureConfiguration.CODEC);
		this.plant = plant;
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		return this.plant.grow(context.level(), context.origin(), context.random());
	}
}
