package io.redreaches.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Any of our sites, as the game's own structure. Data packs say which one, where, and how often. */
public class SiteStructure extends Structure {
	public static final MapCodec<SiteStructure> CODEC = RecordCodecBuilder.mapCodec(
		instance -> instance.group(settingsCodec(instance), Codec.STRING.fieldOf("site").forGetter(structure -> structure.site.id())).apply(instance, SiteStructure::new)
	);
	public static final StructureType<SiteStructure> TYPE = () -> CODEC;

	private final Site site;

	public SiteStructure(Structure.StructureSettings settings, String site) {
		super(settings);
		this.site = Site.of(site);
	}

	@Override
	public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
		Ground ground = new Seen(context, new HashMap<>());
		// A little further on it may fit better.
		for (int[] step : this.site.steps()) {
			Plot plot = this.site.plan().scout(ground, context.chunkPos().getMiddleBlockX() + step[0], context.chunkPos().getMiddleBlockZ() + step[1], context.random());
			if (plot != null) {
				return Optional.of(new Structure.GenerationStub(plot.at(), builder -> builder.addPiece(new SitePiece(plot))));
			}
		}
		return Optional.empty();
	}

	@Override
	public StructureType<?> type() {
		return TYPE;
	}

	private record Seen(Structure.GenerationContext context, Map<Long, Integer> known) implements Ground {
		@Override
		public int height(int x, int z) {
			return this.known.computeIfAbsent((long) x << 32 | z & 0xFFFFFFFFL, key -> this.context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, this.context.heightAccessor(), this.context.randomState()));
		}

		@Override
		public boolean isBadlands(int x, int z) {
			// High above, where no cave has a say.
			return this.context.biomeSource().getNoiseBiome(x >> 2, 40, z >> 2, this.context.randomState().sampler()).is(BiomeTags.IS_BADLANDS);
		}

		@Override
		public int sea() {
			return this.context.chunkGenerator().getSeaLevel();
		}

		@Override
		public int bottom() {
			return this.context.heightAccessor().getMinBuildHeight();
		}
	}
}
