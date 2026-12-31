package io.redreaches.test;

import io.redreaches.land.Site;
import io.redreaches.land.SitePiece;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/** Goes to every kind of place and photographs it. */
final class Pictures {
	private final ReachesTest test;
	private int number;

	Pictures(ReachesTest test) {
		this.test = test;
	}

	void take(String which) {
		this.test.command("gamemode spectator @p");
		this.test.stage.toggleGui();
		if (which.isEmpty() || which.equals("beasts")) {
			this.beasts();
		}
		for (Site site : Site.values()) {
			if (which.isEmpty() || which.equals(site.id())) {
				this.visit(site);
			}
		}
	}

	private double ground(double x, double z) {
		return this.test.ask(level -> (double) level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)));
	}

	private void shoot(String name, Vec3 from, Vec3 to) {
		this.test.go(from);
		this.test.lookAt(to);
		this.test.stage.waitTicks(12);
		this.test.game.waitForChunksRender(50);
		this.test.stage.takeScreenshot(ReachesTest.at("%02d-%s", ++this.number, name));
	}

	private void visit(Site site) {
		BlockPos at = this.test.find(site.id());
		if (!ReachesTest.check(at != null, "there is a " + site.id())) {
			return;
		}
		this.test.go(new Vec3(at.getX(), 170, at.getZ()));
		int around = site == Site.CANYON ? 8 : 5;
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
		SitePiece piece = this.test.ask(level -> Props.piece(level, at));
		if (!ReachesTest.check(piece != null, "and it is where it was said to be")) {
			return;
		}
		BoundingBox box = piece.getBoundingBox();
		BlockPos middle = piece.plot().at();
		ReachesTest.report("%s: middle %s turn %d mark %d, box %s", site.id(), middle.toShortString(), piece.plot().turn(), piece.plot().mark(), box);
		double wide = Math.max(box.getXSpan(), box.getZSpan()) * 0.5;
		Vec3 heart = Vec3.atCenterOf(middle);
		this.shoot(site.id() + "-high", heart.add(wide * 0.75, wide * 0.7 + 14, wide * 0.75), heart);
		this.shoot(site.id() + "-other", heart.add(-wide * 0.8, wide * 0.35 + 12, -wide * 0.5), heart.add(0, 4, 0));
		for (int i = 0; i < (site == Site.HOLLOW_MESA ? 0 : 3); i++) {
			double angle = 0.6 + i * 2.1;
			double x = heart.x + Math.cos(angle) * wide * 0.62;
			double z = heart.z + Math.sin(angle) * wide * 0.62;
			this.shoot(site.id() + "-ground" + i, new Vec3(x, this.ground(x, z) + 2, z), heart.add(0, 5, 0));
		}
		this.inside(site, piece, heart);
	}

	private void inside(Site site, SitePiece piece, Vec3 heart) {
		if (site == Site.CANYON) {
			for (int i = -1; i <= 1; i++) {
				this.shoot("canyon-in" + i, heart.add(i * 9, -14 + i, i * 9), heart.add(i * 9 + 8, -10, i * 9 + 8));
			}
		} else if (site == Site.GHOST_TOWN) {
			double angle = piece.plot().isTurned() ? Math.PI / 2 : 0;
			this.shoot("ghost_town-street", heart.add(-Math.cos(angle) * 24, 2.5, -Math.sin(angle) * 24), heart.add(Math.cos(angle) * 20, 3, Math.sin(angle) * 20));
			this.shoot("ghost_town-street2", heart.add(Math.cos(angle) * 6, 5, Math.sin(angle) * 6), heart.add(-Math.cos(angle) * 20, 4, -Math.sin(angle) * 20));
			this.test.command("time set 13400");
			this.shoot("ghost_town-dusk", heart.add(Math.cos(angle) * 24, 3, Math.sin(angle) * 24), heart.add(-Math.cos(angle) * 20, 4, -Math.sin(angle) * 20));
			this.test.command("time set 3000");
		} else if (site == Site.HOLLOW_MESA) {
			double[][] fronts = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
			Vec3 front = new Vec3(fronts[piece.plot().turn()][0], 0, fronts[piece.plot().turn()][1]);
			Vec3 side = new Vec3(-front.z, 0, front.x);
			this.shoot("hollow_mesa-front", heart.add(front.scale(74)).add(side.scale(14)).add(0, 34, 0), heart.add(0, 16, 0));
			this.shoot("hollow_mesa-village", heart.add(front.scale(44)).add(side.scale(6)).add(0, 20, 0), heart.add(front.scale(16)).add(0, 14, 0));
			this.test.command("effect give @p minecraft:night_vision 100000 0 true");
			this.shoot("hollow_mesa-hall", heart.add(front.scale(14)).add(0, 5 + 6, 0), heart.add(0, 5 + 2, 0));
			this.shoot("hollow_mesa-hall2", heart.add(side.scale(8)).add(0, 5 + 8, 0), heart.add(side.scale(-6)).add(front.scale(-6)).add(0, 5, 0));
			this.test.command("effect clear @p");
		}
	}

	/** One of each creature, side by side. */
	private void beasts() {
		BlockPos at = this.test.find("arch");
		if (at == null) {
			return;
		}
		int y = 200;
		this.test.go(new Vec3(at.getX() + 0.5, y + 2, at.getZ() + 6));
		this.test.command(ReachesTest.at("fill %d %d %d %d %d %d minecraft:red_sandstone", at.getX() - 16, y - 1, at.getZ() - 12, at.getX() + 16, y - 1, at.getZ() + 12));
		String[] names = {"vulture", "rattlesnake", "drifter", "sun_warden", "tumbleweed", "dust_devil"};
		double[] places = {-6, -3.8, -1.6, 2.2, 5.6, 9.5};
		for (int i = 0; i < names.length; i++) {
			this.test.command(ReachesTest.at("summon redreaches:%s %.2f %d %.2f {NoAI:1b,Rotation:[%df,0f]}", names[i], at.getX() + places[i], y, at.getZ() + 0.5, names[i].equals("sun_warden") ? 15 : 25));
		}
		String[] plants = {"agave", "sagebrush", "desert_marigold", "juniper_sapling", "sun_seal", "saguaro[blooming=true,down=true]", "adobe", "painted_adobe", "sun_carving", "turquoise_ore", "turquoise_block", "sun_door", "juniper_leaves", "juniper_log", "juniper_planks", "weathered_planks"};
		for (int i = 0; i < plants.length; i++) {
			this.test.command(ReachesTest.at("setblock %d %d %d redreaches:%s", at.getX() - 11 + i % 8 * 3, y + i / 8 * 2, at.getZ() - 6 - i / 8, plants[i]));
		}
		this.test.stage.waitTicks(10);
		Vec3 heart = new Vec3(at.getX() + 1, y + 1.2, at.getZ());
		this.shoot("beasts", heart.add(0, 1.6, 8.5), heart);
		this.shoot("beasts-left", heart.add(-5, 1.2, 4.2), heart.add(-4.5, -0.4, 0));
		this.shoot("beasts-warden", heart.add(2.4, 1.4, 5), heart.add(1.4, 0.8, 0));
		this.shoot("beasts-back", heart.add(-1, 2.4, -4.6), heart.add(0, 0, 0));
		this.shoot("beasts-blocks", heart.add(0, 1.8, -0.8), heart.add(0, 0, -7));
	}
}
