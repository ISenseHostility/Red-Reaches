package io.redreaches.land;

import net.minecraft.world.level.block.state.BlockState;

/** The coloured layers that the game draws through the badlands of a world. */
public interface Layers {
	BlockState redreaches$layer(int x, int y, int z);
}
