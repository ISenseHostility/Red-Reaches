package io.redreaches;

import io.redreaches.platform.Game;
import net.minecraft.sounds.SoundEvent;

/** Sounds of the game itself that its versions keep in different places. */
public final class Noises {
	public static final SoundEvent HISS = Game.sound("entity.cat.hiss");
	public static final SoundEvent RUSTLE = Game.sound("block.grass.step");
	public static final SoundEvent SNAP = Game.sound("block.grass.break");
	public static final SoundEvent CHIP = Game.sound("block.stone.hit");
	public static final SoundEvent CRUMBLE = Game.sound("block.stone.break");
	public static final SoundEvent SCORCH = Game.sound("entity.blaze.shoot");
	public static final SoundEvent RATTLE = Game.sound("block.note_block.hat");
	public static final SoundEvent CLICK = Game.sound("block.lever.click");
	public static final SoundEvent BANG = Game.sound("entity.generic.explode");
	public static final SoundEvent MUNCH = Game.sound("entity.generic.eat");
	public static final SoundEvent SPLASH = Game.sound("entity.generic.splash");
	public static final SoundEvent SAND = Game.sound("item.brush.brushing.sand");
	public static final SoundEvent CHIME = Game.sound("block.amethyst_block.chime");
	public static final SoundEvent WHIP = Game.sound("entity.fishing_bobber.throw");
	public static final SoundEvent CATCH = Game.sound("entity.fishing_bobber.retrieve");

	private Noises() {
	}
}
