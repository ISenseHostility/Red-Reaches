package io.redreaches.item;

import io.redreaches.Noises;
import io.redreaches.creature.Shots;
import io.redreaches.platform.Gadget;
import io.redreaches.platform.Game;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Drinks daylight, and gives it back all at once. */
public class Sunstone extends Gadget {
	/** How many beams it holds when it is full. */
	public static final int HOLDS = 6;
	private static final int DRINKS_EVERY = 160;

	public Sunstone(Item.Properties properties) {
		super(properties);
	}

	@Override
	protected boolean used(Level level, Player player, ItemStack held, InteractionHand hand) {
		if (!(level instanceof ServerLevel server)) {
			return true;
		}
		if (held.getDamageValue() >= HOLDS && !player.isCreative()) {
			server.playSound(null, player.blockPosition(), Noises.CHIP, SoundSource.PLAYERS, 0.8F, 1.5F);
			Game.tell(player, Component.translatable("item.redreaches.sunstone.empty"));
			this.rest(player, held, 10);
			return true;
		}
		if (!player.isCreative()) {
			held.setDamageValue(held.getDamageValue() + 1);
		}
		Vec3 along = player.getLookAngle();
		server.playSound(null, player.blockPosition(), Noises.SCORCH, SoundSource.PLAYERS, 1, 0.8F);
		Shots.burn(server, player, player.getEyePosition().add(along.scale(0.8)).add(0, -0.2, 0), along, 22, 8, 0.35);
		this.rest(player, held, 20);
		return true;
	}

	@Override
	protected void carried(ServerLevel level, Entity by, ItemStack stack) {
		if (stack.getDamageValue() > 0 && (level.getGameTime() + by.getId()) % DRINKS_EVERY == 0 && Game.isDay(level) && level.canSeeSky(by.blockPosition().above()) && !level.isRaining()) {
			stack.setDamageValue(stack.getDamageValue() - 1);
		}
	}
}
