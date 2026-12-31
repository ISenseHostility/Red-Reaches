package io.redreaches.test;

import io.redreaches.test.stage.Stage;
import io.redreaches.test.stage.StageWorld;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Plays through one part of the badlands, in a real world: the one that -Dredreaches.part names. */
public class ReachesTest implements Stage.Script {
	Stage stage;
	StageWorld game;

	@Override
	public void play(Stage stage) {
		this.stage = stage;
		boolean gallery = Stage.PART.startsWith("gallery");
		boolean pictures = Stage.PART.startsWith("look") || gallery;
		stage.runOnClient(client -> {
			client.options.renderDistance().set(gallery ? 10 : pictures ? 8 : 3);
			client.options.simulationDistance().set(5);
			client.options.enableVsync().set(false);
			if (gallery) {
				client.options.gamma().set(1.0);
			}
		});
		try (StageWorld world = stage.createWorld("redreaches")) {
			this.game = world;
			for (String rule : Props.RULES) {
				this.command("gamerule " + rule + " false");
			}
			this.command("time set 3000");
			this.command("weather clear");
			if (gallery) {
				new Gallery(this).take(Stage.PART.substring(8));
			} else if (pictures) {
				new Pictures(this).take(Stage.PART.contains("-") ? Stage.PART.substring(Stage.PART.indexOf('-') + 1) : "");
			} else if (Stage.PART.startsWith("sketch")) {
				new Sketches(this).draw(Stage.PART.substring(6));
			} else {
				new Checks(this).run(Stage.PART);
			}
		}
		report(failures == 0 ? "ALL GOOD" : failures + " FAILED");
	}

	// ---- What every part needs

	private static int failures;

	static void report(String what, Object... values) {
		System.out.println("[test] " + (values.length == 0 ? what : at(what, values)));
	}

	static String at(String what, Object... values) {
		return String.format(Locale.ROOT, what, values);
	}

	static boolean check(boolean good, String what) {
		if (!good) {
			failures++;
		}
		System.out.println("[test] " + (good ? "ok    " : "WRONG ") + what);
		return good;
	}

	void command(String command) {
		this.game.runCommand(command);
	}

	static ServerPlayer player(ServerLevel level) {
		return level.players().get(0);
	}

	<T> T ask(Function<ServerLevel, T> what) {
		return this.game.computeOnServer(server -> what.apply(server.overworld()));
	}

	<T> T askPlayer(Function<ServerPlayer, T> what) {
		return this.ask(level -> what.apply(player(level)));
	}

	void hold(ItemStack stack) {
		this.askPlayer(player -> {
			player.getInventory().clearContent();
			player.getInventory().setItem(0, stack);
			Props.select(player, 0);
			return null;
		});
		this.stage.waitTicks(3);
	}

	/** Goes somewhere, and waits until the land there has been made. */
	void go(Vec3 to) {
		this.command(at("tp @p %.2f %.2f %.2f", to.x, to.y, to.z));
		this.stage.waitFor(client -> client.player.position().distanceTo(to) < 4 && client.level.getChunkSource().hasChunk((int) Math.floor(to.x) >> 4, (int) Math.floor(to.z) >> 4), 1200);
		this.waitUntil(level -> level.hasChunk((int) Math.floor(to.x) >> 4, (int) Math.floor(to.z) >> 4), 1200);
		this.stage.waitTicks(5);
	}

	/** How many ticks it took, or -1 if it did not happen. */
	int waitUntil(Predicate<ServerLevel> what, int ticks) {
		for (int i = 0; i < ticks; i++) {
			if (this.ask(what::test)) {
				return i;
			}
			this.stage.waitTick();
		}
		return -1;
	}

	void lookAt(Vec3 at) {
		Vec3 to = at.subtract(this.stage.computeOnClient(client -> client.player.getEyePosition()));
		this.stage.getInput().lookAt((float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) Math.toDegrees(-Math.atan2(to.y, to.horizontalDistance())));
		this.stage.waitTicks(2);
	}

	BlockPos find(String site) {
		long start = System.nanoTime();
		BlockPos found = this.ask(level -> Props.nearest(level, site, player(level).blockPosition(), 60));
		report("%s at %s, found in %.1f s", site, found == null ? "nowhere" : found.toShortString(), (System.nanoTime() - start) / 1e9);
		return found;
	}
}
