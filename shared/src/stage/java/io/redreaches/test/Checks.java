package io.redreaches.test;

import io.redreaches.Content;
import io.redreaches.block.SaguaroBlock;
import io.redreaches.creature.Drifter;
import io.redreaches.creature.DustDevil;
import io.redreaches.creature.Rattlesnake;
import io.redreaches.creature.SunWarden;
import io.redreaches.creature.Vulture;
import io.redreaches.land.Site;
import io.redreaches.land.SitePiece;
import io.redreaches.plant.Growth;
import io.redreaches.platform.Game;
import io.redreaches.weather.Reaches;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Plays with everything, and looks whether it does what it should. */
final class Checks {
	private static final int FLOOR = 200;

	private final ReachesTest test;
	/** The middle of a flat floor high above the badlands. */
	private Vec3 heart;

	Checks(ReachesTest test) {
		this.test = test;
	}

	void run(String part) {
		this.test.command("difficulty normal");
		this.test.command("gamemode survival @p");
		if (part.equals("count")) {
			this.count(20, 11, 1849051220, 12000);
			this.count(9, 4, 730118204, 6000);
		}
		if (part.equals("hanging")) {
			this.hanging();
		}
		boolean all = part.equals("all");
		if (all || part.equals("data")) {
			this.names();
			this.data();
		}
		if (all || part.equals("beasts") || part.equals("things") || part.equals("small")) {
			this.floor();
			if (all || part.equals("things")) {
				this.plants();
				this.tools();
			}
			if (!part.equals("things")) {
				this.small();
			}
			if (all || part.equals("beasts")) {
				this.duel();
			}
		}
		if (all || part.equals("town")) {
			this.town();
		}
		if (all || part.equals("mesa")) {
			this.mesa();
		}
	}

	private static boolean check(boolean good, String what, Object... values) {
		return ReachesTest.check(good, values.length == 0 ? what : ReachesTest.at(what, values));
	}

	// ---- Loose ends

	/** Counts blocks with nothing on any side, near our sites and next to them, where the game has built alone. */
	private void hanging() {
		BlockPos[] starts = {new BlockPos(0, 64, 0), new BlockPos(7000, 64, -9000), new BlockPos(-6000, 64, 9000)};
		for (Site site : new Site[] {Site.CANYON, Site.ARCH, Site.GHOST_TOWN}) {
			for (BlockPos start : starts) {
				BlockPos at = this.test.ask(level -> Props.nearest(level, site.id(), start, 60));
				if (at != null) {
					String near = this.test.ask(level -> loose(level, at));
					ReachesTest.report("%s %s: %s", site.id(), at.toShortString(), near);
					BlockPos aside = at.offset(150, 0, 150);
					if (this.test.ask(level -> Props.isRed(level, aside))) {
						String far = this.test.ask(level -> loose(level, aside));
						ReachesTest.report("aside: %s", far);
					}
				}
			}
		}
	}

	private static String loose(ServerLevel level, BlockPos at) {
		TreeMap<String, Integer> found = new TreeMap<>();
		List<String> where = new ArrayList<>();
		for (int cx = (at.getX() >> 4) - 2; cx <= (at.getX() >> 4) + 2; cx++) {
			for (int cz = (at.getZ() >> 4) - 2; cz <= (at.getZ() >> 4) + 2; cz++) {
				level.getChunk(cx, cz);
			}
		}
		int x0 = at.getX() - 32;
		int z0 = at.getZ() - 32;
		BlockPos.betweenClosedStream(x0, 60, z0, x0 + 64, 150, z0 + 64).forEach(pos -> {
			BlockState there = level.getBlockState(pos);
			if (there.isSolid() && !level.getBlockState(pos.below()).isSolid()) {
				boolean alone = true;
				for (Direction side : Direction.values()) {
					alone &= level.getBlockState(pos.relative(side)).isAir();
				}
				if (alone) {
					// An old mineshaft that comes to the surface leaves some of its own.
					boolean mine = false;
					for (int i = -1; i <= 1; i++) {
						StructureStart start = level.structureManager().getStructureWithPieceAt(pos.below(i * 2), StructureTags.MINESHAFT);
						mine |= start != null && !start.getPieces().isEmpty();
					}
					found.merge(name(new ItemStack(there.getBlock())) + (mine ? " by a mineshaft" : ""), 1, Integer::sum);
					where.add(pos.toShortString());
				}
			}
		});
		return found + " " + where.subList(0, Math.min(4, where.size()));
	}

	// ---- Names and data

	private static String key(Component component) {
		return component.getContents() instanceof TranslatableContents words ? words.getKey() : "";
	}

	private void names() {
		List<String> keys = this.test.ask(level -> {
			List<String> all = new ArrayList<>();
			Props.items().forEach(item -> all.add(item.getDescriptionId()));
			Props.blocks().forEach(block -> all.add(block.getDescriptionId()));
			Props.creatures().forEach(type -> all.add(type.getDescriptionId()));
			Props.titles(level.getServer()).forEach(title -> all.add(key(title)));
			all.add("itemGroup.redreaches");
			return all;
		});
		List<String> missing = this.test.stage.computeOnClient(client -> keys.stream().filter(key -> !Language.getInstance().has(key)).toList());
		check(missing.isEmpty() && keys.size() > 70, "%d names are written down, missing: %s", keys.size(), missing);
	}

	private void data() {
		this.test.ask(level -> {
			var server = level.getServer();
			int recipes = (int) Props.recipes(server).stream().filter(name -> name.startsWith("redreaches:")).count();
			check(recipes == Props.recipeFiles(server) && recipes > 15, "%d recipes of %d", recipes, Props.recipeFiles(server));
			check(Props.advancements(server) == Props.advancementFiles(server), "%d advancements of %d", Props.advancements(server), Props.advancementFiles(server));
			for (String table : Props.tables(server)) {
				if (table.startsWith("blocks/") || table.startsWith("entities/")) {
					continue;
				}
				Map<String, Integer> found = new TreeMap<>();
				int empty = 0;
				for (int i = 0; i < 300; i++) {
					List<ItemStack> stacks = Game.roll(level, table, Vec3.ZERO);
					empty += stacks.isEmpty() ? 1 : 0;
					stacks.forEach(stack -> found.merge(name(stack), stack.getCount(), Integer::sum));
				}
				check(!found.isEmpty() && !found.containsKey("air"), "%s: %d of 300 empty, %s", table, empty, found);
			}
			ServerPlayer player = ReachesTest.player(level);
			TreeSet<String> without = new TreeSet<>();
			for (Block block : Props.blocks()) {
				if (Props.drops(level, block.defaultBlockState(), BlockPos.ZERO, player, new ItemStack(Items.IRON_PICKAXE)).isEmpty()) {
					without.add(block.getDescriptionId().replace("block.redreaches.", ""));
				}
			}
			ReachesTest.report("blocks that drop nothing to a pickaxe: %s", without);
			check(!without.contains("adobe") && !without.contains("turquoise_ore") && without.size() < 8, "most blocks drop something");
			return null;
		});
	}

	// ---- The floor, and those who come to play on it

	private void floor() {
		// So that a vulture has somewhere to go.
		BlockPos at = this.test.find("hollow_mesa").offset(130, 0, 0);
		this.heart = new Vec3(at.getX() + 0.5, FLOOR, at.getZ() + 0.5);
		this.test.command("gamemode creative @p");
		this.test.command(ReachesTest.at("tp @p %d %d %d", at.getX(), FLOOR + 3, at.getZ()));
		this.test.waitUntil(level -> level.hasChunk(at.getX() >> 4, at.getZ() >> 4) && level.hasChunk((at.getX() >> 4) + 2, (at.getZ() >> 4) + 2) && level.hasChunk((at.getX() >> 4) - 2, (at.getZ() >> 4) - 2), 600);
		this.clean();
		this.test.command("gamemode survival @p");
		this.stand(0, 0, 0, 0);
	}

	/** Short, and the same in every version. A star marks our own. */
	private static String name(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().replace("minecraft:", "").replace("redreaches:", "*");
	}

	/** An empty floor, daylight, and nobody there. */
	private void clean() {
		int x = (int) Math.floor(this.heart.x);
		int z = (int) Math.floor(this.heart.z);
		this.test.command(ReachesTest.at("fill %d %d %d %d %d %d minecraft:air", x - 20, FLOOR, z - 20, x + 20, FLOOR + 14, z + 20));
		this.test.command(ReachesTest.at("fill %d %d %d %d %d %d minecraft:red_sandstone", x - 24, FLOOR - 2, z - 24, x + 24, FLOOR - 1, z + 24));
		this.test.ask(level -> {
			level.getEntitiesOfClass(Entity.class, new AABB(this.heart, this.heart).inflate(90, 60, 90), one -> !(one instanceof ServerPlayer)).forEach(Entity::discard);
			ServerPlayer player = ReachesTest.player(level);
			player.removeAllEffects();
			player.setHealth(20);
			player.getFoodData().setFoodLevel(17);
			player.clearFire();
			return null;
		});
		this.test.stage.waitTicks(2);
	}

	/** Puts the player on the floor, looking somewhere. */
	private void stand(double x, double z, float yaw, float pitch) {
		this.test.command(ReachesTest.at("tp @p %.2f %d %.2f %.1f %.1f", this.heart.x + x, FLOOR, this.heart.z + z, yaw, pitch));
		this.test.stage.waitTicks(4);
	}

	private <T extends Entity> T one(ServerLevel level, Class<T> type) {
		return level.getEntitiesOfClass(type, new AABB(this.heart, this.heart).inflate(90, 60, 90), Entity::isAlive).stream().findFirst().orElse(null);
	}

	private <T extends Entity, R> R of(Class<T> type, Function<T, R> what, R without) {
		return this.test.ask(level -> {
			T one = this.one(level, type);
			return one == null ? without : what.apply(one);
		});
	}

	private <T extends Entity> boolean of(Class<T> type, ServerLevel level, Predicate<T> what) {
		T one = this.one(level, type);
		return one != null && what.test(one);
	}

	private void settle(EntityType<? extends Mob> type, double x, double y, double z) {
		this.test.ask(level -> {
			Game.settle(level, type, BlockPos.containing(this.heart.x + x, FLOOR + y, this.heart.z + z), 0);
			return null;
		});
	}

	/** One of the game's own creatures. It has no plans of its own. */
	private Mob dummy(String name, double x, double z) {
		return this.test.ask(level -> {
			Mob mob = Props.mob(level, name);
			Props.put(mob, this.heart.add(x, 0, z));
			mob.setPersistenceRequired();
			level.addFreshEntity(mob);
			mob.removeFreeWill();
			return mob;
		});
	}

	private void use() {
		this.test.askPlayer(player -> player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND));
	}

	private void useOn(BlockPos pos) {
		this.test.askPlayer(player -> player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false)));
	}

	private boolean has(String advancement) {
		return this.test.askPlayer(player -> Props.advancement(((ServerLevel) player.level()).getServer(), player, "reaches/" + advancement)) == 2;
	}

	private int count(Block block, int around, int high) {
		return this.test.ask(level -> {
			int count = 0;
			for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(this.heart).offset(-around, 0, -around), BlockPos.containing(this.heart).offset(around, high, around))) {
				count += level.getBlockState(pos).is(block) ? 1 : 0;
			}
			return count;
		});
	}

	private int lying(Item item) {
		return this.test.ask(level -> level.getEntitiesOfClass(ItemEntity.class, new AABB(this.heart, this.heart).inflate(40), one -> one.getItem().is(item)).stream().mapToInt(one -> one.getItem().getCount()).sum());
	}

	// ---- Plants

	private void plants() {
		BlockPos root = BlockPos.containing(this.heart.add(6, 0, 0));
		this.test.ask(level -> {
			level.setBlockAndUpdate(root.below(), Blocks.RED_SAND.defaultBlockState());
			check(Growth.saguaro(level, root, level.getRandom()), "a saguaro grows");
			return null;
		});
		int tall = this.count(Content.SAGUARO, 12, 13);
		this.test.stage.waitTicks(20);
		check(tall > 3 && this.count(Content.SAGUARO, 12, 13) == tall, "it stands, with %d parts", tall);
		this.test.askPlayer(player -> player.gameMode.destroyBlock(root));
		int gone = this.test.waitUntil(level -> level.getBlockState(root.above(2)).isAir(), 60);
		this.test.stage.waitTicks(25);
		check(gone >= 0 && this.count(Content.SAGUARO, 12, 13) == 0, "and comes down when it is cut, leaving %d standing and %d on the ground", this.count(Content.SAGUARO, 12, 13), this.lying(Content.SAGUARO.asItem()));

		this.clean();
		this.stand(0, 0, 0, 0);
		this.test.ask(level -> {
			level.setBlockAndUpdate(root.below(), Blocks.RED_SAND.defaultBlockState());
			level.setBlockAndUpdate(root, Content.SAGUARO.defaultBlockState().setValue(SaguaroBlock.BLOOMING, true).setValue(SaguaroBlock.side(Direction.DOWN), true));
			return null;
		});
		this.test.hold(ItemStack.EMPTY);
		this.useOn(root);
		this.test.stage.waitTicks(2);
		check(this.lying(Content.SAGUARO_FRUIT) > 0 && !this.test.ask(level -> level.getBlockState(root).getValue(SaguaroBlock.BLOOMING)), "one can pick its fruit");

		this.clean();
		this.planted(root);
		this.clean();
		boolean grown = this.test.ask(level -> {
			level.setBlockAndUpdate(root.below(), Blocks.RED_SAND.defaultBlockState());
			level.setBlockAndUpdate(root, Content.JUNIPER_SAPLING.defaultBlockState());
			for (int i = 0; i < 60 && level.getBlockState(root).is(Content.JUNIPER_SAPLING); i++) {
				BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, root);
			}
			return !level.getBlockState(root).is(Content.JUNIPER_SAPLING);
		});
		check(grown && this.count(Content.JUNIPER_LOG, 12, 13) > 2 && this.count(Content.JUNIPER_LEAVES, 12, 13) > 10, "a sapling becomes a juniper with %d logs and %d leaves", this.count(Content.JUNIPER_LOG, 12, 13), this.count(Content.JUNIPER_LEAVES, 12, 13));
		this.clean();
	}

	/** Puts down a single piece of saguaro, and lets a very long time go by for it. */
	static void plant(ServerLevel level, BlockPos root) {
		level.setBlockAndUpdate(root.below(), Blocks.RED_SAND.defaultBlockState());
		level.setBlockAndUpdate(root, Content.SAGUARO.defaultBlockState().setValue(SaguaroBlock.side(Direction.DOWN), true));
		for (int i = 0; i < 3000; i++) {
			for (BlockPos pos : BlockPos.betweenClosed(root.offset(-2, 0, -2), root.offset(2, 9, 2))) {
				BlockState there = level.getBlockState(pos);
				if (there.is(Content.SAGUARO)) {
					there.randomTick(level, pos.immutable(), level.getRandom());
				}
			}
		}
	}

	/** What becomes of a single piece of saguaro that somebody has put down, after a very long time. */
	private void planted(BlockPos root) {
		int[] found = this.test.ask(level -> {
			plant(level, root);
			int trunk = 0;
			while (level.getBlockState(root.above(trunk)).is(Content.SAGUARO)) {
				trunk++;
			}
			int arms = 0;
			int tips = 0;
			for (int up = 0; up < trunk; up++) {
				for (Direction side : Direction.Plane.HORIZONTAL) {
					BlockPos elbow = root.above(up).relative(side);
					BlockState there = level.getBlockState(elbow);
					if (there.is(Content.SAGUARO) && there.getValue(SaguaroBlock.side(side.getOpposite())) && level.getBlockState(root.above(up)).getValue(SaguaroBlock.side(side))) {
						arms++;
						BlockState tip = level.getBlockState(elbow.above());
						tips += there.getValue(SaguaroBlock.side(Direction.UP)) && tip.is(Content.SAGUARO) && tip.getValue(SaguaroBlock.BLOOMING) ? 1 : 0;
					}
				}
			}
			return new int[] {trunk, arms, tips};
		});
		int parts = this.count(Content.SAGUARO, 12, 13);
		check(found[0] == 4 && found[1] == 2 && found[2] == 2 && parts == 8, "a planted saguaro grows %d high and puts out %d arms, %d of them in bloom, with %d parts in all", found[0], found[1], found[2], parts);
		this.test.stage.waitTicks(5);
		boolean stood = this.count(Content.SAGUARO, 12, 13) == parts;
		this.test.askPlayer(player -> player.gameMode.destroyBlock(root));
		this.test.stage.waitTicks(40);
		int lie = this.lying(Content.SAGUARO.asItem());
		check(stood && this.count(Content.SAGUARO, 12, 13) == 0 && lie <= parts, "it holds, and comes down whole as well, leaving %d on the ground", lie);
	}

	// ---- Things to use

	private void tools() {
		BlockPos pit = BlockPos.containing(this.heart.add(2, 0, 0)).below();
		this.stand(0, 0, -90, 40);
		this.test.hold(new ItemStack(Content.GOLD_PAN));
		int washed = 0;
		for (; washed < 25 && !this.has("panned"); washed++) {
			this.test.ask(level -> {
				level.setBlockAndUpdate(pit.east(), Blocks.WATER.defaultBlockState());
				level.setBlockAndUpdate(pit, Blocks.GRAVEL.defaultBlockState());
				return null;
			});
			this.useOn(pit);
			this.test.stage.waitTicks(16);
		}
		check(this.has("panned") && this.test.askPlayer(player -> player.getMainHandItem().getDamageValue()) == washed, "there was something in the pan after %d tries", washed);
		this.clean();

		Mob pig = this.dummy("pig", 0, 11);
		this.stand(0, 0, 0, 8);
		this.test.hold(new ItemStack(Content.LASSO));
		double far = this.test.askPlayer(player -> (double) player.distanceTo(pig));
		this.use();
		this.test.stage.waitTicks(25);
		double near = this.test.askPlayer(player -> (double) player.distanceTo(pig));
		check(near < far - 4, "the lasso brought a pig from %.1f to %.1f", far, near);
		this.clean();

		Mob husk = this.dummy("husk", 0, 3);
		Mob other = this.dummy("husk", 4, 0);
		this.stand(0, 0, 0, 0);
		this.test.hold(new ItemStack(Content.SNAKE_RATTLE));
		this.use();
		this.test.stage.waitTicks(20);
		check(this.test.askPlayer(player -> player.distanceTo(husk) > 5 && player.distanceTo(other) > 5 && Props.isWeak(husk)), "the rattle drove two husks off");
		this.clean();
		this.fright();

		Mob target = this.dummy("husk", 0, 10);
		this.stand(0, 0, 0, 3);
		this.test.hold(new ItemStack(Content.DRIFTERS_IRON));
		this.use();
		this.test.stage.waitTicks(12);
		check(target.getHealth() == target.getMaxHealth(), "without a nugget it only clicks");
		this.test.askPlayer(player -> {
			player.getInventory().setItem(5, new ItemStack(Items.IRON_NUGGET, 3));
			return null;
		});
		this.use();
		this.use();
		this.test.stage.waitTicks(3);
		check(target.getHealth() < target.getMaxHealth() - 4 && this.test.askPlayer(player -> player.getInventory().getItem(5).getCount()) == 2, "with one it takes %.1f, and then has to rest", target.getMaxHealth() - target.getHealth());
		this.clean();

		Mob burnt = this.dummy("husk", 0, 9);
		this.stand(0, 0, 0, 4);
		this.test.hold(new ItemStack(Content.SUNSTONE));
		this.use();
		this.test.stage.waitTicks(3);
		check(burnt.getHealth() < burnt.getMaxHealth() - 3 && burnt.isOnFire(), "the sunstone takes %.1f and sets fire", burnt.getMaxHealth() - burnt.getHealth());
		int full = this.test.waitUntil(level -> ReachesTest.player(level).getMainHandItem().getDamageValue() == 0, 200);
		check(full >= 0, "and drinks daylight again, after %d ticks", full);
		this.clean();

		for (Item item : List.of(Content.DRIFTERS_IRON, Content.SUNSTONE, Content.LASSO, Content.SNAKE_RATTLE)) {
			this.ride(item);
		}
	}

	/** Shakes the rattle at a husk that means it, and looks for how long that helps. */
	private void fright() {
		this.test.stage.waitTicks(165);
		this.stand(0, 0, 0, 0);
		this.test.command("effect give @p minecraft:resistance 1000 3 true");
		Mob angry = this.test.ask(level -> {
			Mob mob = Props.mob(level, "husk");
			Props.put(mob, this.heart.add(0, 0, 6));
			mob.setPersistenceRequired();
			level.addFreshEntity(mob);
			return mob;
		});
		int wants = this.test.waitUntil(level -> angry.getTarget() != null && angry.distanceTo(ReachesTest.player(level)) < 4, 200);
		this.test.hold(new ItemStack(Content.SNAKE_RATTLE));
		this.use();
		this.test.stage.waitTicks(20);
		double[] near = {99, 0};
		int dared = this.test.waitUntil(level -> {
			double far = angry.distanceTo(ReachesTest.player(level));
			near[0] = Math.min(near[0], far);
			near[1] = Math.max(near[1], far);
			return angry.getTarget() != null;
		}, 70);
		check(wants >= 0 && dared < 0 && near[0] > 5 && near[1] > 8, "an angry husk runs from it, and stays %.1f to %.1f blocks away", near[0], near[1]);
		int back = this.test.waitUntil(level -> angry.getTarget() != null, 200);
		check(back >= 0 && angry.isAlive(), "and dares to come back later, after %d more ticks", back);

		this.test.waitUntil(level -> angry.distanceTo(ReachesTest.player(level)) < 4, 300);
		this.test.stage.waitTicks(60);
		this.use();
		this.test.stage.waitTicks(10);
		boolean ran = this.test.ask(level -> angry.getTarget() == null);
		this.test.ask(level -> Game.hurt(level, angry, level.damageSources().playerAttack(ReachesTest.player(level)), 1));
		int hitsBack = this.test.waitUntil(level -> angry.getTarget() != null, 30);
		check(ran && hitsBack >= 0, "but one that is hit turns round at once, after %d ticks", hitsBack);
		this.clean();
	}

	/** Uses something from the saddle, looking past the horse's neck at a husk. */
	private void ride(Item item) {
		Mob husk = this.dummy("husk", 0, 2.5);
		this.stand(0, 0, 0, 0);
		Mob horse = this.dummy("horse", 0, 0);
		this.test.hold(new ItemStack(item));
		this.test.askPlayer(player -> {
			player.getInventory().setItem(5, new ItemStack(Items.IRON_NUGGET));
			return player.startRiding(horse);
		});
		// Getting on may turn one's head, and the player's side only hears of it a little later.
		this.test.stage.waitFor(client -> client.player.getVehicle() != null, 200);
		this.test.stage.waitTicks(5);
		Vec3 at = this.heart.add(0, 0.4, 2.5);
		for (int i = 0; i < 20 && !this.test.askPlayer(player -> player.getLookAngle().dot(at.subtract(player.getEyePosition()).normalize()) > 0.999); i++) {
			this.test.lookAt(at);
		}
		// It has been used before, and needs its rest.
		this.test.stage.waitTicks(item == Content.SNAKE_RATTLE ? 165 : 40);
		boolean rode = this.test.askPlayer(player -> player.getVehicle() == horse);
		this.use();
		this.test.stage.waitTicks(3);
		String what = name(new ItemStack(item));
		check(husk.getHealth() < husk.getMaxHealth() || husk.isOnFire() || !husk.getActiveEffects().isEmpty(), "from a horse, %s reaches a husk", what);
		check(rode && horse.getHealth() == horse.getMaxHealth() && !horse.isOnFire() && horse.getActiveEffects().isEmpty(), "and leaves the horse alone, which has %.1f of %.1f and %d effects", horse.getHealth(), horse.getMaxHealth(), horse.getActiveEffects().size());
		this.test.askPlayer(player -> {
			player.stopRiding();
			return null;
		});
		this.clean();
	}

	// ---- The smaller creatures

	private void small() {
		this.stand(0, 0, 0, 30);
		this.test.ask(level -> {
			Game.release(level, Content.VULTURE, BlockPos.containing(this.heart.x + 8, FLOOR + 10, this.heart.z + 8), 0);
			return null;
		});
		long[] slowest = {0, System.nanoTime()};
		this.test.askPlayer(player -> {
			Props.toss(player, new ItemStack(Items.ROTTEN_FLESH));
			return null;
		});
		// Out of reach of it, or the player picks it up again.
		this.stand(-7, -7, 0, 0);
		int ate = this.test.waitUntil(level -> {
			slowest[0] = Math.max(slowest[0], System.nanoTime() - slowest[1]);
			slowest[1] = System.nanoTime();
			return this.of(Vulture.class, level, Vulture::isGuiding);
		}, 700);
		check(slowest[0] < 1_500_000_000L, "nothing took longer than %.0f ms while it thought", slowest[0] / 1e6);
		check(ate >= 0 && this.has("guided"), "a vulture ate and knows a place, after %d ticks", ate);
		if (ate < 0) {
			int lies = this.lying(Items.ROTTEN_FLESH);
			this.test.ask(level -> {
				Vulture vulture = this.one(level, Vulture.class);
				ReachesTest.report("vulture at %s, flesh lying %d, in the pack %d, could be %s", vulture == null ? null : vulture.position().subtract(this.heart), lies,
					ReachesTest.player(level).getInventory().countItem(Items.ROTTEN_FLESH), Game.likelySites(level, BlockPos.containing(this.heart)));
				return null;
			});
		}
		if (ate >= 0) {
			double before = this.of(Vulture.class, vulture -> Math.hypot(vulture.goal().getX() - vulture.getX(), vulture.goal().getZ() - vulture.getZ()), 0.0);
			this.test.stage.waitTicks(100);
			double after = this.of(Vulture.class, vulture -> Math.hypot(vulture.goal().getX() - vulture.getX(), vulture.goal().getZ() - vulture.getZ()), 0.0);
			check(after < before - 5, "it leads the way: %.0f and then %.0f to go", before, after);
			check(!this.leaves(), "it does not leave while it does");
			this.test.ask(level -> Game.hurt(level, this.one(level, Vulture.class), level.damageSources().playerAttack(ReachesTest.player(level)), 1));
			check(this.leaves(), "but flies off for good when it is done and nobody is near");
		}
		this.clean();

		this.stand(0, 0, 0, 0);
		this.settle(Content.RATTLESNAKE, 5, 0, 0);
		int coiled = this.test.waitUntil(level -> this.of(Rattlesnake.class, level, Rattlesnake::isCoiled), 40);
		check(coiled >= 0, "a rattlesnake warns, after %d ticks", coiled);
		this.test.stage.waitTicks(60);
		check(!this.test.askPlayer(Props::isPoisoned), "but does nothing to someone who keeps his distance");
		this.test.stage.getInput().holdShift();
		int calm = this.test.waitUntil(level -> this.of(Rattlesnake.class, level, snake -> !snake.isCoiled()), 60);
		check(calm >= 0, "it does not notice someone who sneaks, after %d ticks", calm);
		this.test.stage.getInput().releaseShift();
		Vec3 there = this.of(Rattlesnake.class, Entity::position, this.heart).subtract(this.heart);
		this.stand(there.x - 1.5, there.z, -90, 40);
		int bitten = this.test.waitUntil(level -> Props.isPoisoned(ReachesTest.player(level)), 120);
		check(bitten > 5, "and bites whoever comes too close, after %d ticks", bitten);
		this.clean();

		this.stand(0, 0, 0, 0);
		this.settle(Content.TUMBLEWEED, 0, 1, 4);
		Vec3 from = this.of(Mob.class, Entity::position, this.heart);
		this.test.stage.waitTicks(70);
		double rolled = this.of(Mob.class, mob -> mob.position().distanceTo(from), 0.0);
		check(rolled > 4, "a tumbleweed rolled %.1f blocks", rolled);
		this.test.ask(level -> {
			Mob weed = this.one(level, Mob.class);
			return weed != null && Game.hurt(level, weed, level.damageSources().playerAttack(ReachesTest.player(level)), 2);
		});
		int apart = this.test.waitUntil(level -> this.one(level, Mob.class) == null, 20);
		check(apart >= 0 && this.test.ask(level -> this.one(level, ItemEntity.class) != null), "and came apart, with something in it");
		this.clean();

		Mob pig = this.dummy("pig", 6, 6);
		this.settle(Content.DUST_DEVIL, 6, 0, 6);
		double high = 0;
		for (int i = 0; i < 100; i++) {
			this.test.stage.waitTick();
			high = Math.max(high, pig.getY() - FLOOR);
		}
		check(high > 2 && pig.isAlive(), "a dust devil lifted a pig %.1f blocks", high);
		this.clean();
		this.stand(0, 0, 0, 0);
		this.settle(Content.DUST_DEVIL, 0, 0, 0);
		double[] top = {0};
		int flown = this.test.waitUntil(level -> {
			top[0] = Math.max(top[0], ReachesTest.player(level).getY() - FLOOR);
			return Props.advancement(level.getServer(), ReachesTest.player(level), "reaches/dust_devil") == 2;
		}, 120);
		check(flown >= 0, "and a player too, %.1f blocks, after %d ticks", top[0], flown);
		this.clean();
		BlockPos spot = BlockPos.containing(this.heart).offset(6, -1, 6);
		BlockState roof = Blocks.TERRACOTTA.defaultBlockState();
		check(!this.uncovers(spot, roof, Blocks.RED_SANDSTONE.defaultBlockState()), "a dust devil leaves a terracotta floor alone");
		BlockState[] rock = this.test.ask(level -> new BlockState[] {Game.layers(level).redreaches$layer(spot.getX(), spot.getY(), spot.getZ()), Game.layers(level).redreaches$layer(spot.getX(), spot.getY() - 1, spot.getZ())});
		check(this.uncovers(spot, rock[0], rock[1]), "but uncovers something in the rock of the badlands");
		check(this.uncovers(spot, Blocks.RED_SAND.defaultBlockState(), Blocks.RED_SANDSTONE.defaultBlockState()), "and in the sand");
		this.clean();
		this.test.ask(level -> {
			ServerPlayer player = ReachesTest.player(level);
			for (EntityType<? extends Mob> type : List.of(Content.VULTURE, Content.RATTLESNAKE, Content.DRIFTER, Content.TUMBLEWEED)) {
				for (int i = 0; i < 12; i++) {
					Game.settle(level, type, BlockPos.containing(this.heart.x + 12, FLOOR, this.heart.z + 12), 0);
				}
				level.getEntities(type, new AABB(this.heart, this.heart).inflate(40), Entity::isAlive).forEach(mob -> Game.hurt(level, mob, level.damageSources().playerAttack(player), 900));
			}
			return null;
		});
		this.test.stage.waitTicks(30);
		Map<String, Integer> left = new TreeMap<>();
		this.test.ask(level -> {
			level.getEntitiesOfClass(ItemEntity.class, new AABB(this.heart, this.heart).inflate(40), one -> true).forEach(one -> left.merge(name(one.getItem()), one.getItem().getCount(), Integer::sum));
			return null;
		});
		check(left.size() > 4, "twelve of each leave %s", left);
		this.clean();
	}

	/** Whether the vulture would be gone if everybody were far away. */
	private boolean leaves() {
		return this.test.ask(level -> {
			Vulture vulture = this.one(level, Vulture.class);
			Vec3 from = vulture.position();
			vulture.setPos(from.x + 400, from.y, from.z);
			vulture.checkDespawn();
			vulture.setPos(from);
			return vulture.isRemoved();
		});
	}

	/** Whether a dust devil finds something in this block, on top of that one. */
	private boolean uncovers(BlockPos spot, BlockState top, BlockState under) {
		this.test.ask(level -> {
			level.setBlockAndUpdate(spot.below(), under);
			level.setBlockAndUpdate(spot, top);
			return null;
		});
		this.settle(Content.DUST_DEVIL, 6, 0, 6);
		return this.test.ask(level -> {
			DustDevil devil = this.one(level, DustDevil.class);
			devil.uncover(level);
			devil.discard();
			return level.getBlockState(spot).is(Blocks.SUSPICIOUS_SAND);
		});
	}

	private void duel() {
		this.stand(0, 0, 0, 0);
		this.test.hold(new ItemStack(Items.IRON_SWORD));
		this.settle(Content.DRIFTER, 0, 0, 9);
		this.test.stage.waitTicks(30);
		check(this.of(Drifter.class, Drifter::mood, null) == Drifter.Mood.RESTING, "the drifter rests by day");
		this.test.ask(level -> {
			Props.click(ReachesTest.player(level), this.one(level, Drifter.class));
			return null;
		});
		check(this.of(Drifter.class, Drifter::mood, null) == Drifter.Mood.FACING, "and accepts a challenge");
		int drew = this.untilHe(Drifter.Mood.DRAWING);
		check(drew > 60, "he draws after %d ticks", drew);
		this.untilHe(Drifter.Mood.RELOADING);
		this.test.stage.waitTicks(2);
		float health = this.test.askPlayer(LivingEntity::getHealth);
		check(health < 18, "whoever stands still is hit, and has %.1f left", health);

		this.untilHe(Drifter.Mood.DRAWING);
		this.test.askPlayer(player -> {
			player.setHealth(20);
			return null;
		});
		this.test.stage.waitTicks(11);
		this.stand(4, 0, 0, 0);
		this.untilHe(Drifter.Mood.RELOADING);
		this.test.stage.waitTicks(2);
		check(this.test.askPlayer(LivingEntity::getHealth) > 19, "whoever steps aside is not");

		this.untilHe(Drifter.Mood.DRAWING);
		float before = this.of(Drifter.class, LivingEntity::getHealth, 0F);
		this.strike(4);
		check(this.of(Drifter.class, Drifter::mood, null) == Drifter.Mood.STAGGERED, "whoever is faster staggers him");
		check(this.of(Drifter.class, LivingEntity::getHealth, 0F) < before - 7, "and hurts him more, by %.1f", before - this.of(Drifter.class, LivingEntity::getHealth, 0F));
		this.test.stage.waitTicks(12);
		this.strike(100);
		this.test.stage.waitTicks(3);
		check(this.has("duel"), "and wins");
		this.clean();

		this.test.command("time set 15000");
		this.stand(0, 0, 0, 0);
		this.settle(Content.DRIFTER, 0, 0, 9);
		int insisted = this.untilHe(Drifter.Mood.FACING);
		check(insisted >= 0 && insisted < 40, "at night he insists, after %d ticks", insisted);
		this.clean();
		this.test.command("time set 3000");
	}

	private int untilHe(Drifter.Mood mood) {
		return this.test.waitUntil(level -> this.of(Drifter.class, level, drifter -> drifter.mood() == mood), 400);
	}

	private void strike(float damage) {
		this.test.ask(level -> {
			Drifter drifter = this.one(level, Drifter.class);
			return drifter != null && Game.hurt(level, drifter, level.damageSources().playerAttack(ReachesTest.player(level)), damage);
		});
	}

	// ---- Places

	private BoundingBox arrive(Site site) {
		BlockPos at = this.test.find(site.id());
		SitePiece piece = this.test.ask(level -> Props.piece(level, at));
		BlockPos middle = piece.plot().at();
		this.heart = Vec3.atBottomCenterOf(middle);
		this.test.command("gamemode creative @p");
		this.test.command(ReachesTest.at("tp @p %d %d %d", middle.getX(), middle.getY() + 60, middle.getZ()));
		this.test.command("effect give @p minecraft:slow_falling 1000 0 true");
		int reach = site == Site.HOLLOW_MESA ? 3 : 2;
		this.test.waitUntil(level -> {
			for (int i = -reach; i <= reach; i++) {
				for (int j = -reach; j <= reach; j++) {
					if (!level.hasChunk((middle.getX() >> 4) + i, (middle.getZ() >> 4) + j)) {
						return false;
					}
				}
			}
			return true;
		}, 1200);
		return piece.getBoundingBox();
	}

	/** Everything that lies in the chests of a place. */
	private Map<String, Integer> stock(BoundingBox box, int[] chests) {
		return this.test.ask(level -> {
			Map<String, Integer> found = new TreeMap<>();
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				BlockEntity there = level.getBlockEntity(pos);
				if (there instanceof RandomizableContainerBlockEntity container && !level.getBlockState(pos).is(Blocks.SPAWNER)) {
					container.unpackLootTable(null);
					int some = 0;
					for (int slot = 0; slot < container.getContainerSize(); slot++) {
						ItemStack stack = container.getItem(slot);
						if (!stack.isEmpty()) {
							some++;
							found.merge(name(stack), stack.getCount(), Integer::sum);
						}
					}
					chests[some > 0 ? 0 : 1]++;
				}
			}
			return found;
		});
	}

	private void town() {
		BoundingBox box = this.arrive(Site.GHOST_TOWN);
		int[] chests = new int[2];
		Map<String, Integer> stock = this.stock(box, chests);
		check(chests[0] >= 10 && chests[1] < 15, "the ghost town has %d stocked chests and barrels and %d empty ones: %s", chests[0], chests[1], stock);
		check(stock.containsKey("*sun_disc"), "one of them has the sun disc");
		check(stock.containsKey("written_book"), "and there is something to read");
		BlockPos street = BlockPos.containing(this.heart);
		int y = this.test.ask(level -> level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, street.getX(), street.getZ()));
		this.test.command(ReachesTest.at("tp @p %d %d %d", street.getX(), y, street.getZ()));
		int knows = this.test.waitUntil(level -> Props.advancement(level.getServer(), ReachesTest.player(level), "reaches/ghost_town") == 2, 220);
		check(knows >= 0 && this.has("root"), "whoever walks in gets to know it, after %d ticks", knows);
		this.test.command("gamerule " + Props.RULES.get(2) + " true");
		int byDay = this.callDrifter(box);
		this.test.command("time set 15000");
		this.test.stage.waitTicks(3);
		int byNight = this.callDrifter(box);
		check(byDay == 0 && byNight == 1, "the drifter walks at night only, and alone: %d by day, %d by night", byDay, byNight);
		this.test.command("gamerule " + Props.RULES.get(2) + " false");
		this.test.command("time set 3000");
		this.test.stage.waitTicks(3);

		Map<String, Integer> came = this.test.ask(level -> {
			ServerPlayer player = ReachesTest.player(level);
			for (int i = 0; i < 400; i++) {
				Reaches.stir(level, player, level.getRandom());
			}
			Map<String, Integer> all = new TreeMap<>();
			for (EntityType<? extends Mob> type : List.of(Content.VULTURE, Content.RATTLESNAKE, Content.TUMBLEWEED, Content.DUST_DEVIL)) {
				var there = level.getEntities(type, new AABB(player.blockPosition()).inflate(120, 100, 120), one -> true);
				all.put(type.getDescriptionId().replace("entity.redreaches.", ""), there.size());
				there.forEach(Entity::discard);
			}
			return all;
		});
		check(came.values().stream().allMatch(count -> count > 0 && count < 7), "the badlands come alive, but not too much: %s", came);
	}

	/** What a long while in town brings. */
	private int callDrifter(BoundingBox box) {
		return this.test.ask(level -> {
			for (int i = 0; i < 300; i++) {
				Reaches.arrive(level, ReachesTest.player(level));
			}
			return level.getEntitiesOfClass(Drifter.class, AABB.of(box).inflate(40)).size();
		});
	}

	private SunWarden warden() {
		return this.test.ask(level -> this.one(level, SunWarden.class));
	}

	private void mesa() {
		BoundingBox box = this.arrive(Site.HOLLOW_MESA);
		// Creatures that were saved come a little later than their chunks.
		int there = this.test.waitUntil(level -> this.one(level, SunWarden.class) != null, 200);
		SunWarden warden = this.warden();
		if (!check(warden != null && warden.isAsleep(), "the sun warden sleeps in the hollow mesa, after %d ticks", there)) {
			return;
		}
		BlockPos seal = this.test.ask(level -> {
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				if (level.getBlockState(pos).is(Content.SUN_SEAL)) {
					return pos.immutable();
				}
			}
			return null;
		});
		int doors = this.doors(box);
		check(seal != null && doors > 0, "there are a seal and a door of %d blocks", doors);
		this.test.command("effect clear @p");
		Vec3 way = warden.position().subtract(Vec3.atBottomCenterOf(seal)).multiply(1, 0, 1).normalize();
		Vec3 stand = Vec3.atBottomCenterOf(seal).subtract(way.scale(2.5));
		this.test.command(ReachesTest.at("tp @p %.2f %.2f %.2f", stand.x, stand.y, stand.z));
		this.test.command("gamemode survival @p");
		this.test.stage.waitTicks(5);
		this.hit(warden, Items.IRON_SWORD, 10);
		check(warden.getHealth() == warden.getMaxHealth(), "nothing hurts him while he sleeps");

		this.test.hold(new ItemStack(Content.SUN_DISC));
		this.useOn(seal);
		check(warden.doing() == SunWarden.Doing.WAKING && this.test.askPlayer(player -> player.getMainHandItem().isEmpty()), "the disc wakes him");
		// Away with us, as fast as we can.
		this.test.command("gamemode spectator @p");
		int asleep = this.test.waitUntil(level -> warden.isAsleep(), 400);
		check(asleep > 0 && this.test.ask(level -> !level.getEntitiesOfClass(ItemEntity.class, new AABB(seal).inflate(6), one -> one.getItem().is(Content.SUN_DISC)).isEmpty()), "left alone he goes back to sleep and gives the disc back, after %d ticks", asleep);
		check(this.test.ask(level -> {
			ItemEntity disc = level.getEntitiesOfClass(ItemEntity.class, new AABB(seal).inflate(6), one -> one.getItem().is(Content.SUN_DISC)).stream().findFirst().orElse(null);
			if (disc == null) {
				return false;
			}
			Game.hurt(level, disc, level.damageSources().explosion(null, null), 50);
			for (int i = 0; i < 6100 && disc.isAlive(); i++) {
				disc.tick();
			}
			return disc.isAlive() && disc.blockPosition().closerThan(seal, 3);
		}), "and it is still there when nobody comes back for it in five minutes");

		this.test.command(ReachesTest.at("tp @p %.2f %.2f %.2f", stand.x, stand.y, stand.z));
		this.test.command("gamemode survival @p");
		this.test.command("effect give @p minecraft:resistance 1000 2 true");
		this.test.stage.waitTicks(5);
		this.test.hold(new ItemStack(Content.SUN_DISC));
		// However far he had got before he sat down again.
		Vec3 seat = this.test.ask(level -> {
			Vec3 from = warden.position();
			warden.setPos(seal.getX() + 27.5, from.y, seal.getZ() + 0.5);
			return from;
		});
		this.useOn(seal);
		check(warden.doing() == SunWarden.Doing.WAKING, "the disc also wakes him from the far end of the hall");
		this.test.ask(level -> {
			warden.setPos(seat);
			if (warden.isAsleep()) {
				warden.wake(seal);
			}
			return null;
		});
		int up = this.test.waitUntil(level -> warden.doing() == SunWarden.Doing.WALKING, 120);
		check(up > 0, "the second time as well, and he is up after %d ticks", up);
		TreeSet<String> did = new TreeSet<>();
		float[] worst = {20};
		StringBuilder trail = new StringBuilder();
		this.test.waitUntil(level -> {
			ServerPlayer player = ReachesTest.player(level);
			did.add(warden.doing().name());
			if (warden.tickCount % 40 == 0) {
				trail.append(ReachesTest.at(" %s %.1f (%.1f %.1f %.1f)", warden.doing().name().charAt(0), warden.distanceTo(player), warden.getX() - seal.getX(), warden.getY() - seal.getY(), warden.getZ() - seal.getZ()));
			}
			worst[0] = Math.min(worst[0], player.getHealth());
			player.setHealth(20);
			player.clearFire();
			return did.size() == 3 && worst[0] < 20;
		}, 700);
		check(did.contains("SLAMMING") && did.contains("BURNING"), "he slams and he burns: %s", did);
		if (did.size() < 3) {
			ReachesTest.report("how far away he was, and where:%s", trail);
		}
		check(worst[0] < 20, "and it hurts: %.1f left of 20", worst[0]);
		float sword = this.hit(warden, Items.IRON_SWORD, 10);
		this.test.stage.waitTicks(22);
		float pickaxe = this.hit(warden, Items.IRON_PICKAXE, 10);
		check(pickaxe > sword * 1.8F && sword > 0, "a pickaxe does %.1f where a sword does %.1f", pickaxe, sword);
		this.test.stage.waitTicks(22);
		this.hit(warden, Items.IRON_PICKAXE, 500);
		this.test.stage.waitTicks(3);
		check(!warden.isAlive() && this.has("sun_warden"), "he falls");
		check(this.doors(box) == 0, "and the door is gone");
		int[] chests = new int[2];
		Map<String, Integer> stock = this.stock(box, chests);
		check(stock.containsKey("*sunstone") && chests[1] == 0, "%d stocked chests, with the sunstone in them: %s", chests[0], stock);
		check(this.test.waitUntil(level -> Props.advancement(level.getServer(), ReachesTest.player(level), "reaches/hollow_mesa") == 2, 220) >= 0, "and the mesa is known");
	}

	private int doors(BoundingBox box) {
		return this.test.ask(level -> {
			int count = 0;
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				count += level.getBlockState(pos).is(Content.SUN_DOOR) ? 1 : 0;
			}
			return count;
		});
	}

	/** How much it took. */
	private float hit(LivingEntity target, Item with, float damage) {
		return this.test.ask(level -> {
			ServerPlayer player = ReachesTest.player(level);
			player.getInventory().setItem(0, new ItemStack(with));
			Props.select(player, 0);
			float before = target.getHealth();
			Game.hurt(level, target, level.damageSources().playerAttack(player), damage);
			return before - target.getHealth();
		});
	}

	// ---- How many there are

	/** What becomes of the places that the world has in mind for our sites. */
	private void count(int spacing, int separation, int salt, int reach) {
		RandomSpreadStructurePlacement placement = new RandomSpreadStructurePlacement(spacing, separation, RandomSpreadType.LINEAR, salt);
		int cells = reach / 16 / spacing;
		Map<String, Integer> found = new TreeMap<>();
		long start = System.nanoTime();
		List<Long> times = new ArrayList<>();
		int places = this.test.ask(level -> {
			int red = 0;
			for (int i = -cells; i <= cells; i++) {
				for (int j = -cells; j <= cells; j++) {
					var chunk = placement.getPotentialStructureChunk(level.getSeed(), i * spacing, j * spacing);
					BlockPos middle = chunk.getMiddleBlockPosition(120);
					if (Props.isRed(level, middle)) {
						red++;
						long before = System.nanoTime();
						found.merge(Props.starts(level, middle.getX() >> 4, middle.getZ() >> 4), 1, Integer::sum);
						times.add((System.nanoTime() - before) / 1000000);
					}
				}
			}
			return red;
		});
		times.sort(null);
		ReachesTest.report("%d places in the badlands: %s, in %.1f s. Half took less than %d ms, nine of ten less than %d, all less than %d", places, found, (System.nanoTime() - start) / 1e9, times.get(times.size() / 2), times.get(times.size() * 9 / 10), times.get(times.size() - 1) + 1);
	}
}
