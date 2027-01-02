package io.redreaches.mixin;

import io.redreaches.creature.Fright;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets a fright come before all of a creature's own plans. They would bring it right back. */
@Mixin(Mob.class)
public abstract class MobMixin implements Fright.Timid {
	@Unique
	private Fright redreaches$fright;

	@Override
	public void redreaches$scare(Fright fright) {
		this.redreaches$fright = fright;
	}

	@Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
	private void redreaches$flee(CallbackInfo info) {
		if (this.redreaches$fright == null) {
			return;
		}
		if (this.redreaches$fright.live((PathfinderMob) (Object) this)) {
			info.cancel();
		} else {
			this.redreaches$fright = null;
		}
	}
}
