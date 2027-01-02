package io.redreaches.test;

import io.redreaches.creature.SunWarden;
import io.redreaches.land.Site;
import io.redreaches.land.SitePiece;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Takes the pictures for the pages: every place from a few sides, in good light. The best of them are picked by hand. */
final class Gallery {
	private static final int DAY = 3000;
	private static final int EVENING = 11900;
	private static final int DUSK = 12450;
	private static final int NIGHT = 14200;

	private final ReachesTest test;

	Gallery(ReachesTest test) {
		this.test = test;
	}

	void take(String which) {
		this.test.command("gamemode spectator @p");
		this.test.stage.toggleGui();
		if (which.equals("canyon")) {
			this.canyon();
		} else if (which.equals("rocks")) {
			this.around(Site.ARCH, 34, 4);
			this.around(Site.HOODOOS, 26, 4);
		} else if (which.equals("town")) {
			this.town();
		} else if (which.equals("mesa")) {
			this.mesa();
		} else if (which.equals("plants")) {
			this.plants();
		} else if (which.equals("beasts")) {
			this.beasts();
		}
	}

	// ---- Places

	private void canyon() {
		SitePiece piece = this.arrive(Site.CANYON, 9);
		Vec3 heart = Vec3.atCenterOf(piece.plot().at());
		boolean turned = piece.plot().isTurned();
		Vec3 along = turned ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
		Vec3 across = turned ? new Vec3(1, 0, 0) : new Vec3(0, 0, 1);
		Vec3[] low = new Vec3[8];
		for (int i = 0; i < low.length; i++) {
			low[i] = this.lowest(heart.add(along.scale((i - 3.5) * 20)), across, 34);
		}
		for (int i = 0; i < low.length - 1; i++) {
			this.time(i % 2 == 0 ? DAY : EVENING);
			this.shoot("canyon-up" + i, low[i].add(0, 4, 0), low[i + 1].add(0, 9, 0));
			this.shoot("canyon-down" + i, low[i + 1].add(0, 13, 0), low[i].add(0, 5, 0));
		}
		this.time(EVENING);
		this.shoot("canyon-over1", low[1].add(0, 42, 0), low[4].add(0, 10, 0));
		this.shoot("canyon-over2", low[6].add(0, 42, 0), low[3].add(0, 10, 0));
	}

	private void around(Site site, double away, int count) {
		SitePiece piece = this.arrive(site, 6);
		Vec3 heart = Vec3.atCenterOf(piece.plot().at());
		double ground = this.ground(heart.x + 14, heart.z + 14);
		for (int i = 0; i < count * 2; i++) {
			this.time(i % 2 == 0 ? EVENING : DAY);
			double angle = Math.PI / 4 + Math.PI * i / count;
			double x = heart.x + Math.cos(angle) * away;
			double z = heart.z + Math.sin(angle) * away;
			this.shoot(site.id() + i, new Vec3(x, Math.max(this.ground(x, z) + 3, ground + 2), z), new Vec3(heart.x, ground + 11, heart.z));
		}
	}

	private void town() {
		SitePiece piece = this.arrive(Site.GHOST_TOWN, 7);
		Vec3 heart = Vec3.atCenterOf(piece.plot().at());
		Vec3 along = piece.plot().isTurned() ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
		Vec3 across = piece.plot().isTurned() ? new Vec3(1, 0, 0) : new Vec3(0, 0, 1);
		for (int side = -1; side <= 1; side += 2) {
			this.time(EVENING);
			this.shoot("town-above" + side, heart.add(along.scale(side * 44)).add(across.scale(side * 26)).add(0, 24, 0), heart.add(0, 3, 0));
			this.shoot("town-corner" + side, heart.add(along.scale(side * -40)).add(across.scale(side * 30)).add(0, 17, 0), heart.add(0, 4, 0));
			for (int time : new int[] {EVENING, DUSK}) {
				this.time(time);
				this.shoot("town-gate" + side + "-" + time, heart.add(along.scale(side * 34)).add(across.scale(4)).add(0, 5, 0), heart.add(0, 5, 0));
				this.shoot("town-street" + side + "-" + time, heart.add(along.scale(side * 17)).add(0, 3.2, 0), heart.add(along.scale(side * -20)).add(0, 4, 0));
			}
		}
		this.time(NIGHT);
		Vec3 there = this.stand(heart.x, heart.z);
		for (int side = -1; side <= 1; side += 2) {
			Vec3 eye = there.add(along.scale(side * 3.6)).add(across.scale(0.9)).add(0, 1.3, 0);
			this.summon("drifter", there, eye);
			this.shoot("drifter" + side, eye, there.add(0, 1.5, 0));
			this.time(DUSK);
			this.shoot("drifter-dusk" + side, eye, there.add(0, 1.5, 0));
			this.time(NIGHT);
			this.shoot("town-night" + side, there.add(along.scale(side * 26)).add(0, 6, 0), there.add(0, 3, 0));
			this.clear();
		}
	}

	private void mesa() {
		SitePiece piece = this.arrive(Site.HOLLOW_MESA, 8);
		Vec3 heart = Vec3.atCenterOf(piece.plot().at());
		double[][] fronts = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
		Vec3 front = new Vec3(fronts[piece.plot().turn()][0], 0, fronts[piece.plot().turn()][1]);
		Vec3 side = new Vec3(-front.z, 0, front.x);
		this.time(EVENING);
		this.shoot("mesa-front", heart.add(front.scale(72)).add(side.scale(18)).add(0, 30, 0), heart.add(0, 15, 0));
		this.shoot("mesa-front2", heart.add(front.scale(64)).add(side.scale(-24)).add(0, 22, 0), heart.add(0, 17, 0));
		this.shoot("mesa-below", heart.add(front.scale(46)).add(side.scale(-10)).add(0, 11, 0), heart.add(0, 17, 0));
		this.time(DAY);
		for (int i = -1; i <= 1; i++) {
			this.shoot("village" + i, heart.add(front.scale(35)).add(side.scale(i * 9)).add(0, 17, 0), heart.add(front.scale(16)).add(side.scale(i * -4)).add(0, 12, 0));
			this.shoot("village-near" + i, heart.add(front.scale(27)).add(side.scale(i * 6)).add(0, 12.5, 0), heart.add(front.scale(17)).add(side.scale(i * -9)).add(0, 11.5, 0));
		}
		this.test.command("effect give @p minecraft:night_vision 100000 0 true");
		this.shoot("hall-far", heart.add(front.scale(9.5)).add(0, 9.5, 0), heart.add(front.scale(-5)).add(0, 7, 0));
		Vec3 warden = this.test.ask(level -> level.getEntitiesOfClass(SunWarden.class, ReachesTest.player(level).getBoundingBox().inflate(50), one -> true).get(0).position());
		for (int i = -1; i <= 1; i++) {
			this.shoot("warden" + i, warden.add(front.scale(5.2 - Math.abs(i))).add(side.scale(i * 2.6)).add(0, 1.5, 0), warden.add(0, 1.7, 0));
			this.shoot("warden-high" + i, warden.add(front.scale(8)).add(side.scale(i * 4)).add(0, 3.2, 0), warden.add(0, 1.4, 0));
		}
		this.test.command("effect clear @p");
	}

	// ---- Creatures, on the ground they belong to

	private void beasts() {
		BlockPos near = this.test.find("arch");
		this.test.go(new Vec3(near.getX(), 150, near.getZ()));
		this.wait(near, 6);
		BlockPos flat = this.test.ask(level -> {
			BlockPos best = null;
			int least = 99;
			for (int x = near.getX() - 70; x < near.getX() + 70; x += 3) {
				for (int z = near.getZ() - 70; z < near.getZ() + 70; z += 3) {
					int low = 999;
					int high = -999;
					for (int i = -7; i <= 7; i += 2) {
						for (int j = -5; j <= 8; j += 2) {
							int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x + i, z + j);
							low = Math.min(low, y);
							high = Math.max(high, y);
						}
					}
					if (high - low < least && low > level.getSeaLevel() + 1) {
						least = high - low;
						best = new BlockPos(x, low, z);
					}
				}
			}
			ReachesTest.report("flat to %d blocks at %s", least, best);
			return best;
		});
		this.time(EVENING);
		String[] names = {"vulture", "rattlesnake", "tumbleweed", "dust_devil"};
		double[][] places = {{-2.6, 1.2}, {-0.6, 2.9}, {1.1, 1.3}, {3.8, -1.4}};
		Vec3 middle = this.stand(flat.getX() + 0.5, flat.getZ() + 0.5);
		Vec3 eye = this.stand(middle.x + 0.4, middle.z + 6).add(0, 1.9, 0);
		this.test.command(ReachesTest.at("fill %d %d %d %d %d %d minecraft:air replace minecraft:dead_bush", flat.getX() - 5, flat.getY() - 1, flat.getZ() - 2, flat.getX() + 5, flat.getY() + 3, flat.getZ() + 8));
		for (int i = 0; i < names.length; i++) {
			this.summon(names[i], this.stand(middle.x + places[i][0], middle.z + places[i][1]), eye);
		}
		this.shoot("creatures", eye, middle.add(0.4, 1.1, 0));
		this.shoot("creatures-low", eye.add(-1, -0.8, -0.8), middle.add(0.2, 1, 0));
		this.time(DAY);
		this.shoot("creatures-day", eye, middle.add(0.4, 1.1, 0));
		this.clear();
		this.time(EVENING);
		for (int side = -1; side <= 1; side += 2) {
			// Against the evening sky, which is in the west
			Vec3 high = middle.add(-9, 15, side * 2);
			this.summon("vulture", high, high.add(3, 0, side * 9));
			this.summon("vulture", high.add(-6, 4, side * -7), high.add(9, 0, side * -9));
			this.summon("vulture", high.add(-14, 1, side * 6), high.add(-9, 0, side * 19));
			this.shoot("vultures" + side, high.add(7, -3.5, 0), high.add(-3, 0.3, 0));
			this.clear();
		}
	}

	/** Saguaros that somebody has planted in a row, long ago. */
	private void plants() {
		BlockPos at = this.test.find("arch").offset(0, 0, 60);
		this.test.go(new Vec3(at.getX(), 170, at.getZ()));
		this.wait(at, 5);
		this.time(DAY);
		for (int i = -1; i <= 1; i++) {
			Vec3 foot = this.stand(at.getX() + i * 5 + 0.5, at.getZ() + 0.5);
			this.test.ask(level -> {
				Checks.plant(level, BlockPos.containing(foot));
				return null;
			});
		}
		Vec3 middle = this.stand(at.getX() + 2.5, at.getZ() + 2.5);
		this.shoot("planted", middle.add(-2, 5, 11), middle.add(-2, 2, -2));
	}

	// ---- What all of them need

	private SitePiece arrive(Site site, int around) {
		BlockPos at = this.test.find(site.id());
		this.test.go(new Vec3(at.getX(), 170, at.getZ()));
		this.wait(at, around);
		SitePiece piece = this.test.ask(level -> Props.piece(level, at));
		ReachesTest.check(piece != null, "there is a " + site.id());
		return piece;
	}

	private void wait(BlockPos at, int around) {
		int cx = at.getX() >> 4;
		int cz = at.getZ() >> 4;
		int waited = this.test.stage.waitFor(client -> {
			for (int i = -around; i <= around; i++) {
				for (int j = -around; j <= around; j++) {
					if (i * i + j * j < (around - 1) * (around - 1) && !client.level.getChunkSource().hasChunk(cx + i, cz + j)) {
						return false;
					}
				}
			}
			return true;
		}, 6000);
		ReachesTest.report("the land was there after %d ticks", waited);
	}

	/** Without a trace, unlike the command. */
	private void clear() {
		this.test.ask(level -> {
			level.getEntitiesOfClass(Entity.class, ReachesTest.player(level).getBoundingBox().inflate(80), one -> !(one instanceof Player)).forEach(Entity::discard);
			return null;
		});
		this.test.stage.waitTicks(5);
	}

	private void time(int time) {
		this.test.command("time set " + time);
	}

	private void summon(String name, Vec3 at, Vec3 facing) {
		double yaw = Math.toDegrees(Math.atan2(-(facing.x - at.x), facing.z - at.z));
		this.test.command(ReachesTest.at("summon redreaches:%s %.2f %.2f %.2f {NoAI:1b,Rotation:[%.1ff,0f]}", name, at.x, at.y, at.z, yaw));
	}

	private double ground(double x, double z) {
		return this.test.ask(level -> (double) level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)));
	}

	private Vec3 stand(double x, double z) {
		return new Vec3(x, this.ground(x, z), z);
	}

	private Vec3 lowest(Vec3 middle, Vec3 way, int reach) {
		Vec3[] line = new Vec3[reach * 2 + 1];
		for (int i = 0; i < line.length; i++) {
			Vec3 here = middle.add(way.scale(i - reach));
			line[i] = this.stand(here.x, here.z);
		}
		// The middle of all that lies as low as the lowest
		double low = Arrays.stream(line).mapToDouble(here -> here.y).min().orElseThrow();
		Vec3[] bed = Arrays.stream(line).filter(here -> here.y < low + 0.5).toArray(Vec3[]::new);
		return bed[bed.length / 2];
	}

	private void shoot(String name, Vec3 from, Vec3 to) {
		// The eye of whoever looks is above the place he is at.
		this.test.go(from.add(0, -1.62, 0));
		this.test.lookAt(to);
		// Land that has just come into view fades in.
		this.test.stage.waitTicks(30);
		this.test.game.waitForChunksRender(50);
		this.test.stage.takeScreenshot(name);
	}
}
