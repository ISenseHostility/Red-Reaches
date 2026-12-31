package io.redreaches.block;

import io.redreaches.Content;
import io.redreaches.plant.Growth;
import io.redreaches.platform.PlainBlock;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One part of a tall cactus with arms. Its ends flower now and then, and then there is fruit to pick. */
public class SaguaroBlock extends PlainBlock {
	public static final BooleanProperty BLOOMING = BooleanProperty.create("blooming");
	private static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;
	private static final VoxelShape[] SHAPES = new VoxelShape[64];

	static {
		VoxelShape core = Block.box(3, 3, 3, 13, 13, 13);
		VoxelShape[] arms = {
			Block.box(3, 0, 3, 13, 3, 13), Block.box(3, 13, 3, 13, 16, 13), Block.box(3, 3, 0, 13, 13, 3),
			Block.box(3, 3, 13, 13, 13, 16), Block.box(0, 3, 3, 3, 13, 13), Block.box(13, 3, 3, 16, 13, 13),
		};
		for (int i = 0; i < 64; i++) {
			SHAPES[i] = core;
			for (Direction side : Direction.values()) {
				if ((i >> side.get3DDataValue() & 1) == 1) {
					SHAPES[i] = Shapes.or(SHAPES[i], arms[side.get3DDataValue()]);
				}
			}
		}
	}

	public SaguaroBlock(BlockBehaviour.Properties properties) {
		super(properties);
		BlockState state = this.stateDefinition.any().setValue(BLOOMING, false);
		for (BooleanProperty side : SIDES.values()) {
			state = state.setValue(side, false);
		}
		this.registerDefaultState(state);
	}

	public static BooleanProperty side(Direction side) {
		return SIDES.get(side);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BLOOMING);
		SIDES.values().forEach(builder::add);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		int i = 0;
		for (Direction side : Direction.values()) {
			i |= state.getValue(side(side)) ? 1 << side.get3DDataValue() : 0;
		}
		return SHAPES[i];
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = this.defaultBlockState();
		Direction on = context.getClickedFace().getOpposite();
		for (Direction side : Direction.values()) {
			BlockState there = context.getLevel().getBlockState(context.getClickedPos().relative(side));
			boolean joined = side == Direction.DOWN ? there.is(this) || Growth.isSoil(there) : there.is(this) && (side == on || side == Direction.UP);
			state = state.setValue(side(side), joined);
		}
		return state;
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockState below = level.getBlockState(pos.below());
		if (below.is(this) || Growth.isSoil(below)) {
			return true;
		}
		// Arms hang on to whatever stands on something.
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockState beside = level.getBlockState(pos.relative(side));
			BlockState under = level.getBlockState(pos.relative(side).below());
			if (beside.is(this) && (under.is(this) || Growth.isSoil(under))) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected BlockState reshape(BlockState state, Direction from, BlockState neighbor) {
		if (neighbor.is(this)) {
			boolean joins = from.getAxis().isVertical() || neighbor.getValue(side(from.getOpposite()));
			state = joins ? state.setValue(side(from), true) : state;
			return from == Direction.UP ? state.setValue(BLOOMING, false) : state;
		}
		return from == Direction.DOWN ? state : state.setValue(side(from), false);
	}

	@Override
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!level.getBlockState(pos.above()).isAir()) {
			return;
		}

		int high = 1;
		while (high < 8 && level.getBlockState(pos.below(high)).is(this)) {
			high++;
		}
		if (high < 4 && Growth.isSoil(level.getBlockState(pos.below(high))) && random.nextInt(8) == 0) {
			level.setBlockAndUpdate(pos.above(), this.defaultBlockState().setValue(side(Direction.DOWN), true));
			level.setBlockAndUpdate(pos, state.setValue(side(Direction.UP), true).setValue(BLOOMING, false));
		} else if (!state.getValue(BLOOMING) && random.nextInt(10) == 0) {
			level.setBlockAndUpdate(pos, state.setValue(BLOOMING, true));
		}
	}

	@Override
	protected boolean clicked(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack held) {
		if (!state.getValue(BLOOMING)) {
			return false;
		}
		popResource(level, pos.above(), new ItemStack(Content.SAGUARO_FRUIT, 1 + level.getRandom().nextInt(2)));
		level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.9F + level.getRandom().nextFloat() * 0.3F);
		level.setBlockAndUpdate(pos, state.setValue(BLOOMING, false));
		return true;
	}

	@Override
	protected boolean isClickable(BlockState state, ItemStack held) {
		return state.getValue(BLOOMING);
	}

	@Override
	protected void touched(ServerLevel level, BlockPos pos, Entity entity) {
		if (entity instanceof LivingEntity && !(entity instanceof io.redreaches.creature.Vulture)) {
			io.redreaches.platform.Game.hurt(level, entity, level.damageSources().cactus(), 1);
		}
	}
}
