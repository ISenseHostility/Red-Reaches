package io.redreaches.client;

import io.redreaches.creature.Motion;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** One creature at one moment, on its way to being drawn. */
public class BeastState extends LivingEntityRenderState {
	public final Motion motion = new Motion();
}
