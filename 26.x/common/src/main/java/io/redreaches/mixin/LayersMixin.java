package io.redreaches.mixin;

import io.redreaches.land.Layers;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.material.MaterialSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets us ask for the colour of the rock, so that what we carve matches what is around it. */
@Mixin(MaterialSystem.class)
public interface LayersMixin extends Layers {
	@Override
	@Invoker("getBand")
	BlockState redreaches$layer(int x, int y, int z);
}
