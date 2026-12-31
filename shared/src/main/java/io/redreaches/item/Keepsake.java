package io.redreaches.item;

import io.redreaches.platform.Gadget;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Something that shines by itself. */
public class Keepsake extends Gadget {
	public Keepsake(Item.Properties properties) {
		super(properties);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}
}
