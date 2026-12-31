package io.redreaches.test;

import io.redreaches.land.Site;
import io.redreaches.land.SitePiece;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

/** Quick drawings of our sites, made from the blocks alone. They need no graphics card, and no waiting for one. */
final class Sketches {
	private static final int WIDE = 640;
	private static final int HIGH = 360;
	private static final int MARGIN = 40;
	private static final Vec3 SUN = new Vec3(0.45, 0.75, -0.48).normalize();

	private final ReachesTest test;

	Sketches(ReachesTest test) {
		this.test = test;
	}

	void draw(String which) {
		for (Site site : Site.values()) {
			for (int i = 0; i < STARTS.length; i++) {
				if (which.contains(site.id() + i)) {
					this.visit(site, i, STARTS[i]);
				}
			}
		}
	}

	/** Sites by name, each with the number of the place to look from: arch0+arch1+canyon1. */
	private static final BlockPos[] STARTS = {new BlockPos(0, 64, 0), new BlockPos(-9000, 64, -7000), new BlockPos(7000, 64, -9000), new BlockPos(-6000, 64, 9000)};

	private void visit(Site site, int number, BlockPos from) {
		this.test.ask(level -> {
			long start = System.nanoTime();
			BlockPos at = Props.nearest(level, site.id(), from, 60);
			if (!ReachesTest.check(at != null, "there is a " + site.id())) {
				return null;
			}
			SitePiece piece = Props.piece(level, at);
			if (!ReachesTest.check(piece != null, "and it is where it was said to be")) {
				return null;
			}
			double found = (System.nanoTime() - start) / 1e9;
			BoundingBox box = piece.getBoundingBox();
			Copy copy = new Copy(level, box);
			double made = (System.nanoTime() - start) / 1e9 - found;
			Vec3[][] views = views(site, piece, copy);
			BufferedImage sheet = new BufferedImage(WIDE * 2, HIGH * ((views.length + 1) / 2), BufferedImage.TYPE_INT_RGB);
			for (int i = 0; i < views.length; i++) {
				copy.look(sheet, i % 2 * WIDE, i / 2 * HIGH, views[i][0], views[i][1]);
			}
			try {
				Files.createDirectories(Path.of("sketches"));
				ImageIO.write(sheet, "png", Path.of("sketches", site.id() + number + ".png").toFile());
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
			ReachesTest.report("%s at %s turn %d mark %d: found in %.1f s, made in %.1f s, drawn in %.1f s", site.id(), piece.plot().at().toShortString(), piece.plot().turn(), piece.plot().mark(),
				found, made, (System.nanoTime() - start) / 1e9 - found - made);
			return null;
		});
	}

	private static Vec3[][] views(Site site, SitePiece piece, Copy copy) {
		Vec3 heart = Vec3.atCenterOf(piece.plot().at());
		boolean turned = piece.plot().isTurned();
		Vec3 along = turned ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
		Vec3 across = turned ? new Vec3(1, 0, 0) : new Vec3(0, 0, 1);
		if (site == Site.CANYON) {
			Vec3[] low = new Vec3[7];
			for (int i = 0; i < low.length; i++) {
				low[i] = copy.lowest(heart.add(along.scale((i - 3) * 22)), across, 34);
			}
			return new Vec3[][] {
				{heart.add(along.scale(-150)).add(across.scale(40)).add(0, 110, 0), heart},
				{heart.add(along.scale(20)).add(across.scale(-85)).add(0, 95, 0), heart},
				{low[1].add(0, 5, 0), low[2].add(0, 9, 0)},
				{low[3].add(0, 5, 0), low[4].add(0, 9, 0)},
				{low[5].add(0, 5, 0), low[4].add(0, 9, 0)},
				{low[4].add(0, 30, 0), low[2].add(0, 12, 0)},
			};
		}
		double wide = Math.max(piece.getBoundingBox().getXSpan(), piece.getBoundingBox().getZSpan()) * 0.5;
		Vec3 near = copy.stand(heart.add(wide * 0.85, 0, wide * 0.6));
		Vec3 far = copy.stand(heart.add(-wide * 0.8, 0, wide * 0.75));
		return new Vec3[][] {
			{heart.add(wide, wide * 0.8, wide * 0.9), heart.add(0, 4, 0)},
			{heart.add(-wide, wide * 0.5, -wide), heart.add(0, 6, 0)},
			{near, heart.add(0, 9, 0)},
			{far, heart.add(0, 9, 0)},
		};
	}

	/** The colours of all blocks in and around a site. */
	private static final class Copy {
		final int x0;
		final int y0;
		final int z0;
		final int wide;
		final int high;
		final int deep;
		final int[] colours;

		Copy(ServerLevel level, BoundingBox box) {
			this.x0 = box.minX() - MARGIN;
			this.z0 = box.minZ() - MARGIN;
			this.y0 = box.minY() - 4;
			this.wide = box.getXSpan() + 2 * MARGIN;
			this.deep = box.getZSpan() + 2 * MARGIN;
			this.high = box.getYSpan() + 30;
			this.colours = new int[this.wide * this.high * this.deep];
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int cx = this.x0 >> 4; cx <= this.x0 + this.wide - 1 >> 4; cx++) {
				for (int cz = this.z0 >> 4; cz <= this.z0 + this.deep - 1 >> 4; cz++) {
					var chunk = level.getChunk(cx, cz);
					for (int x = Math.max(cx << 4, this.x0); x < Math.min((cx << 4) + 16, this.x0 + this.wide); x++) {
						for (int z = Math.max(cz << 4, this.z0); z < Math.min((cz << 4) + 16, this.z0 + this.deep); z++) {
							for (int y = this.y0; y < this.y0 + this.high; y++) {
								BlockState state = chunk.getBlockState(pos.set(x, y, z));
								if (!state.isAir()) {
									MapColor colour = state.getMapColor(level, pos);
									this.colours[this.index(x, y, z)] = colour == MapColor.NONE ? 0 : colour.col | 0xFF000000;
								}
							}
						}
					}
				}
			}
		}

		private int index(int x, int y, int z) {
			return ((x - this.x0) * this.deep + z - this.z0) * this.high + y - this.y0;
		}

		int at(int x, int y, int z) {
			return x < this.x0 || y < this.y0 || z < this.z0 || x >= this.x0 + this.wide || y >= this.y0 + this.high || z >= this.z0 + this.deep ? 0 : this.colours[this.index(x, y, z)];
		}

		int top(int x, int z) {
			int y = this.y0 + this.high - 1;
			while (y > this.y0 && this.at(x, y, z) == 0) {
				y--;
			}
			return y;
		}

		Vec3 stand(Vec3 where) {
			return new Vec3(where.x, this.top((int) Math.floor(where.x), (int) Math.floor(where.z)) + 3, where.z);
		}

		/** The lowest place on a line. */
		Vec3 lowest(Vec3 middle, Vec3 way, int reach) {
			Vec3 best = null;
			for (int i = -reach; i <= reach; i++) {
				Vec3 here = middle.add(way.scale(i));
				int y = this.top((int) Math.floor(here.x), (int) Math.floor(here.z));
				if (best == null || y < best.y) {
					best = new Vec3(here.x, y, here.z);
				}
			}
			return best;
		}

		void look(BufferedImage image, int left, int top, Vec3 from, Vec3 to) {
			Vec3 ahead = to.subtract(from).normalize();
			Vec3 right = ahead.cross(new Vec3(0, 1, 0)).normalize();
			Vec3 up = right.cross(ahead);
			for (int px = 0; px < WIDE; px++) {
				for (int py = 0; py < HIGH; py++) {
					double a = (px + 0.5 - WIDE / 2.0) / HIGH * 1.6;
					double b = (HIGH / 2.0 - py - 0.5) / HIGH * 1.6;
					Vec3 way = ahead.add(right.scale(a)).add(up.scale(b)).normalize();
					image.setRGB(left + px, top + py, this.colour(from, way));
				}
			}
		}

		private int colour(Vec3 from, Vec3 way) {
			double[] hit = this.cast(from, way, 420);
			if (hit == null) {
				return 0xA9C8F5;
			}
			double light = hit[1] == 1 ? 1.0 : hit[1] == 0 ? 0.62 : 0.8;
			Vec3 spot = from.add(way.scale(hit[0] - 0.01));
			if (this.cast(spot, SUN, 160) != null) {
				light *= 0.62;
			}
			int c = (int) hit[2];
			double mist = Math.min(0.55, hit[0] / 700);
			int red = (int) ((c >> 16 & 255) * light * (1 - mist) + 0xA9 * mist);
			int green = (int) ((c >> 8 & 255) * light * (1 - mist) + 0xC8 * mist);
			int blue = (int) ((c & 255) * light * (1 - mist) + 0xF5 * mist);
			return red << 16 | green << 8 | blue;
		}

		/** How far to the first block, on which axis it was hit, and its colour. */
		private double[] cast(Vec3 from, Vec3 way, double reach) {
			double[] f = {from.x, from.y, from.z};
			double[] w = {way.x, way.y, way.z};
			int[] cell = new int[3];
			double[] next = new double[3];
			double[] each = new double[3];
			for (int i = 0; i < 3; i++) {
				cell[i] = (int) Math.floor(f[i]);
				each[i] = Math.abs(1 / w[i]);
				next[i] = (w[i] > 0 ? cell[i] + 1 - f[i] : f[i] - cell[i]) * each[i];
			}
			double gone = 0;
			while (gone < reach) {
				int axis = next[0] < next[1] ? next[0] < next[2] ? 0 : 2 : next[1] < next[2] ? 1 : 2;
				gone = next[axis];
				next[axis] += each[axis];
				cell[axis] += w[axis] > 0 ? 1 : -1;
				int colour = this.at(cell[0], cell[1], cell[2]);
				if (colour != 0) {
					return new double[] {gone, axis, colour & 0xFFFFFF};
				}
			}
			return null;
		}
	}
}
