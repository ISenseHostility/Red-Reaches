package io.redreaches.item;

import io.redreaches.Noises;
import io.redreaches.creature.Shots;
import io.redreaches.platform.Gadget;
import io.redreaches.platform.Game;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** One shot at a time, and a long while before the next. It takes iron nuggets. */
public class DriftersIron extends Gadget {
	private static final int RELOADS_FOR = 36;

	public DriftersIron(Item.Properties properties) {
		super(properties);
	}

	private static ItemStack ammunition(Player player) {
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.is(Items.IRON_NUGGET)) {
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}

	@Override
	protected boolean used(Level level, Player player, ItemStack held, InteractionHand hand) {
		if (!(level instanceof ServerLevel server)) {
			return true;
		}
		ItemStack nugget = ammunition(player);
		if (nugget.isEmpty() && !player.isCreative()) {
			server.playSound(null, player.blockPosition(), Noises.CLICK, SoundSource.PLAYERS, 0.8F, 1.6F);
			Game.tell(player, Component.translatable("item.redreaches.drifters_iron.empty"));
			this.rest(player, held, 8);
			return true;
		}
		if (!player.isCreative()) {
			nugget.shrink(1);
		}
		Vec3 along = player.getLookAngle();
		Vec3 side = along.cross(new Vec3(0, 1, 0)).normalize().scale(hand == InteractionHand.MAIN_HAND ? 0.28 : -0.28);
		Vec3 gun = player.getEyePosition().add(along.scale(0.4)).add(side).add(0, -0.18, 0);
		server.playSound(null, player.blockPosition(), Noises.BANG, SoundSource.PLAYERS, 1.1F, 1.7F);
		Vec3 aimed = player.getEyePosition().add(along.scale(40)).subtract(gun).normalize();
		Shots.fire(server, player, gun, aimed, 40, 9);
		player.setDeltaMovement(player.getDeltaMovement().add(-along.x * 0.18, 0, -along.z * 0.18));
		Game.nudge(player);
		Game.wear(held, player, hand);
		this.rest(player, held, RELOADS_FOR);
		return true;
	}
}
