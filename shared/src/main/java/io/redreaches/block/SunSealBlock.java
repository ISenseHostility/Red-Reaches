package io.redreaches.block;

import io.redreaches.Content;
import io.redreaches.creature.SunWarden;
import io.redreaches.platform.Game;
import io.redreaches.platform.PlainBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Where the sun disc belongs. Putting it back wakes the one who has been waiting for it. */
public class SunSealBlock extends PlainBlock {
	private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 10, 15);

	public SunSealBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean isClickable(BlockState state, ItemStack held) {
		return true;
	}

	@Override
	protected boolean clicked(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack held) {
		// He may have gone after somebody before he sat down again.
		List<SunWarden> wardens = level.getEntitiesOfClass(SunWarden.class, new AABB(pos).inflate(40), warden -> warden.isAlive());
		if (!held.is(Content.SUN_DISC)) {
			Game.tell(player, Component.translatable(wardens.isEmpty() ? "block.redreaches.sun_seal.quiet" : "block.redreaches.sun_seal.empty"));
			return true;
		}

		SunWarden asleep = wardens.stream().filter(SunWarden::isAsleep).findFirst().orElse(null);
		if (asleep == null) {
			Game.tell(player, Component.translatable("block.redreaches.sun_seal.quiet"));
			return true;
		}
		Game.use(held, 1, player);
		level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.6F);
		level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 60, 0.3, 0.2, 0.3, 0.12);
		asleep.wake(pos);
		return true;
	}
}
