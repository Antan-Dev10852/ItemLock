package antan.itemlock.api;

import net.minecraft.world.item.ItemStack;

public interface SlotRef {
    ItemStack get();

    void clear();
}
