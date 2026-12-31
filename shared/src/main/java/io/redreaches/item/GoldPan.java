package io.redreaches.item;

import io.redreaches.Noises;
import io.redreaches.platform.Gadget;
import io.redreaches.platform.Game;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Washes what the river has left behind. The sand goes with the water after a while, and so does the luck. */
public class GoldPan extends Gadget {
	public GoldPan(Item.Properties properties) {
		super(properties);
	}

	private static boolean isWet(Level level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			if (level.getFluidState(pos.relative(side)).is(FluidTags.WATER)) {
				return true;
			}
		}
		return level.getFluidState(pos.above()).is(FluidTags.WATER);
	}

	private static boolean isWorthIt(BlockState state) {
		return !state.hasBlockEntity() && (state.is(Blocks.GRAVEL) || state.is(BlockTags.SAND));
	}

	@Override
	protected boolean usedOn(Level level, BlockPos pos, Player player, ItemStack held, InteractionHand hand) {
		BlockState state = level.getBlockState(pos);
		if (!isWorthIt(state) || !isWet(level, pos)) {
			return false;
		}
		if (level instanceof ServerLevel server) {
			this.rest(player, held, 14);
			Game.wear(held, player, hand);
			server.playSound(null, pos, Noises.SPLASH, SoundSource.PLAYERS, 0.35F, 1.3F + server.getRandom().nextFloat() * 0.3F);
			server.playSound(null, pos, Noises.SAND, SoundSource.PLAYERS, 0.8F, 0.9F);
			server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 10, 0.25, 0.05, 0.25, 0.05);
			boolean found = false;
			for (ItemStack stack : Game.roll(server, "gameplay/gold_pan", player.position())) {
				Block.popResourceFromFace(server, pos, Direction.UP, stack);
				found = true;
			}
			if (found && player instanceof ServerPlayer finder) {
				server.playSound(null, pos, Noises.CHIME, SoundSource.PLAYERS, 1, 1.4F);
				Game.award(finder, "panned");
			}
			if (server.getRandom().nextInt(4) == 0) {
				server.destroyBlock(pos, false);
			}
		}
		return true;
	}
}
