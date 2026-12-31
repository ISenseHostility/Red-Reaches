package io.redreaches.land;

import io.redreaches.Content;
import io.redreaches.platform.Game;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A site as the world keeps it: only what it was planned from, never its blocks. */
public final class SitePiece extends StructurePiece {
	private final Plot plot;

	public SitePiece(Plot plot) {
		super(Content.SITE_PIECE, 0, box(plot));
		this.plot = plot;
	}

	public SitePiece(CompoundTag tag) {
		super(Content.SITE_PIECE, tag);
		this.plot = new Plot(
			Site.of(Game.text(tag, "Site")),
			new BlockPos(Game.number(tag, "X"), Game.number(tag, "Y"), Game.number(tag, "Z")),
			Game.number(tag, "Turn"),
			Game.number(tag, "Mark"),
			Game.big(tag, "Seed")
		);
	}

	private static BoundingBox box(Plot plot) {
		int[] reach = plot.site().plan().reach(plot);
		BlockPos at = plot.at();
		return new BoundingBox(at.getX() - reach[0], at.getY() - reach[1], at.getZ() - reach[3], at.getX() + reach[0], at.getY() + reach[2], at.getZ() + reach[3]);
	}

	public Plot plot() {
		return this.plot;
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putString("Site", this.plot.site().id());
		tag.putInt("X", this.plot.at().getX());
		tag.putInt("Y", this.plot.at().getY());
		tag.putInt("Z", this.plot.at().getZ());
		tag.putInt("Turn", this.plot.turn());
		tag.putInt("Mark", this.plot.mark());
		tag.putLong("Seed", this.plot.seed());
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunk, ChunkPos chunkPos, BlockPos pivot) {
		this.plot.site().plan().build(this.plot, new Brush(level, chunk));
	}
}
