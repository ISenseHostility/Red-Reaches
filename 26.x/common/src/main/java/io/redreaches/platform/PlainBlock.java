package io.redreaches.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** What our blocks are built on. It hides what this version of the game does in its own way. */
public abstract class PlainBlock extends Block {
	protected PlainBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	/** What it becomes when something next to it has changed. */
	protected BlockState reshape(BlockState state, Direction from, BlockState neighbor) {
		return state;
	}

	/** Something is in it, or against it. */
	protected void touched(ServerLevel level, BlockPos pos, Entity entity) {
	}

	/** Whether using it, with this in hand, would do anything. */
	protected boolean isClickable(BlockState state, ItemStack held) {
		return false;
	}

	protected boolean clicked(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack held) {
		return false;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction from, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		return state.canSurvive(level, pos) ? this.reshape(state, from, neighbor) : Blocks.AIR.defaultBlockState();
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
		if (level instanceof ServerLevel server) {
			this.touched(server, pos, entity);
		}
	}

	@Override
	protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || !this.isClickable(state, held)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (level instanceof ServerLevel server) {
			this.clicked(server, pos, state, player, held);
		}
		return InteractionResult.SUCCESS;
	}
}
