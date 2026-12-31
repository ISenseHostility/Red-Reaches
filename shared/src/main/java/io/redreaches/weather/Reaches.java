package io.redreaches.weather;

import io.redreaches.Content;
import io.redreaches.creature.Drifter;
import io.redreaches.land.Site;
import io.redreaches.platform.Game;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Keeps the badlands around each player alive, and notices where they have got to. */
public final class Reaches {
	private static final int EVERY = 100;

	private Reaches() {
	}

	/** After each tick of each world. */
	public static void ticked(ServerLevel level) {
		if (level.dimension() != Level.OVERWORLD) {
			return;
		}
		long time = level.getGameTime();
		for (ServerPlayer player : List.copyOf(level.players())) {
			// Not everybody at once.
			long turn = (time + player.getId() * 7L) % EVERY;
			if (turn != 0 && turn != 50 || player.isSpectator() || !level.getBiome(player.blockPosition()).is(BiomeTags.IS_BADLANDS)) {
				continue;
			}
			if (turn == 50) {
				arrive(level, player);
			} else if (Game.mobsMaySpawn(level)) {
				stir(level, player, level.getRandom());
			}
		}
	}

	public static void arrive(ServerLevel level, ServerPlayer player) {
		Game.award(player, "root");
		Site site = Game.siteAt(level, player.blockPosition());
		if (site == null) {
			return;
		}
		Game.award(player, site.id());
		if (site == Site.GHOST_TOWN && !Game.isDay(level) && !Drifter.isHome(level, player.blockPosition()) && Game.mobsMaySpawn(level) && level.getRandom().nextInt(24) == 0) {
			// He does not stay in his grave for long.
			BlockPos spot = somewhere(level, player, 16, 30, level.getRandom(), null);
			if (spot != null && level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) {
				Game.settle(level, Content.DRIFTER, spot, level.getRandom().nextFloat() * 360);
			}
		}
	}

	public static void stir(ServerLevel level, ServerPlayer player, RandomSource random) {
		boolean day = Game.isDay(level) && !level.isRaining();
		if (random.nextInt(3) == 0 && count(level, player, Content.TUMBLEWEED, 56) < 4) {
			// From where the wind comes from, so that they roll past.
			BlockPos spot = somewhere(level, player, 26, 44, random, Wind.at(level).scale(-1));
			release(level, Content.TUMBLEWEED, spot, 0);
		}
		if (day && random.nextInt(20) == 0 && count(level, player, Content.DUST_DEVIL, 110) == 0) {
			release(level, Content.DUST_DEVIL, somewhere(level, player, 24, 48, random, null), 0);
		}
		if (day && random.nextInt(7) == 0 && count(level, player, Content.VULTURE, 96) < 3) {
			release(level, Content.VULTURE, somewhere(level, player, 40, 64, random, null), 20);
		}
		if (random.nextInt(8) == 0 && count(level, player, Content.RATTLESNAKE, 64) < 3) {
			release(level, Content.RATTLESNAKE, somewhere(level, player, 24, 44, random, null), 0);
		}
	}

	private static int count(ServerLevel level, ServerPlayer player, EntityType<? extends Mob> type, double within) {
		return level.getEntities(type, new AABB(player.blockPosition()).inflate(within, 100, within), other -> true).size();
	}

	private static void release(ServerLevel level, EntityType<? extends Mob> type, @Nullable BlockPos spot, int above) {
		if (spot != null) {
			Game.release(level, type, spot.above(above), level.getRandom().nextFloat() * 360);
		}
	}

	/** Open badlands at some distance from a player, or null if there is none where we looked. */
	private static @Nullable BlockPos somewhere(ServerLevel level, ServerPlayer player, int from, int to, RandomSource random, @Nullable Vec3 way) {
		for (int i = 0; i < 6; i++) {
			double angle = way == null ? random.nextDouble() * Math.PI * 2 : Math.atan2(way.z, way.x) + (random.nextDouble() - 0.5) * 1.6;
			double out = from + random.nextInt(to - from);
			int x = player.getBlockX() + (int) (Math.cos(angle) * out);
			int z = player.getBlockZ() + (int) (Math.sin(angle) * out);
			if (!level.hasChunk(x >> 4, z >> 4)) {
				continue;
			}
			BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (Math.abs(spot.getY() - player.getBlockY()) < 40 && level.getBiome(spot).is(BiomeTags.IS_BADLANDS) && level.getBlockState(spot.below()).getFluidState().isEmpty()) {
				return spot;
			}
		}
		return null;
	}
}
