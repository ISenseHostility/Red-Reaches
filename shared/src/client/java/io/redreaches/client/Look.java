package io.redreaches.client;

import io.redreaches.Content;
import io.redreaches.creature.Motion;
import io.redreaches.platform.Beast;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

/**
 * Everything there is to know about how a creature looks.
 *
 * @param skins its textures. {@link Motion#look} says which one it wears
 * @param glows for each of them the texture of what shines in the dark, or an empty text
 */
public record Look<T extends Beast & Motion.Maker>(
	Supplier<EntityType<T>> type, String name, Supplier<LayerDefinition> shape, Function<ModelPart, Consumer<Motion>> pose, List<String> skins, List<String> glows, float shadow
) {
	public static final List<Look<?>> ALL = List.of(
		new Look<>(() -> Content.VULTURE, "vulture", Shapes::vulture, Poses::vulture, List.of("vulture"), List.of(""), 0.5F),
		new Look<>(() -> Content.RATTLESNAKE, "rattlesnake", Shapes::rattlesnake, Poses::rattlesnake, List.of("rattlesnake"), List.of(""), 0.3F),
		new Look<>(() -> Content.DRIFTER, "drifter", Shapes::drifter, Poses::drifter, List.of("drifter"), List.of("drifter_eyes"), 0.5F),
		new Look<>(
			() -> Content.SUN_WARDEN, "sun_warden", Shapes::sunWarden, Poses::sunWarden,
			List.of("sun_warden", "sun_warden_cracked", "sun_warden_broken", "sun_warden"),
			List.of("sun_warden_glow", "sun_warden_cracked_glow", "sun_warden_broken_glow", ""), 1.3F
		),
		new Look<>(() -> Content.TUMBLEWEED, "tumbleweed", Shapes::tumbleweed, Poses::tumbleweed, List.of("tumbleweed"), List.of(""), 0.4F),
		new Look<>(() -> Content.DUST_DEVIL, "dust_devil", Shapes::dustDevil, Poses::dustDevil, List.of("dust_devil"), List.of(""), 0)
	);

	/** Blocks one can see through in places. New versions of the game notice this by themselves. */
	public static List<Block> withHoles() {
		return List.of(Content.JUNIPER_SAPLING, Content.JUNIPER_LEAVES, Content.AGAVE, Content.SAGEBRUSH, Content.DESERT_MARIGOLD, Content.SAGUARO);
	}
}
