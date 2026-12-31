package io.redreaches.test.stage.mixin;

import io.redreaches.test.stage.StageWorld;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IntegratedServer.class)
public abstract class IntegratedServerMixin {
	@Inject(method = "tickServer", at = @At("RETURN"))
	private void redreaches$ticked(CallbackInfo ci) {
		StageWorld.ticked((MinecraftServer) (Object) this);
	}
}
