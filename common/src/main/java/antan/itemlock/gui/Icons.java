package antan.itemlock.gui;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ItemLike;

import java.util.List;

public final class Icons {
    private Icons() {
    }

    public static MutableComponent plain(Component component) {
        return Component.empty().append(component).withStyle(style -> style.withItalic(false));
    }

    public static ItemStack named(ItemLike item, Component name, List<Component> lore) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, plain(name));
        return decorate(stack, lore);
    }

    public static ItemStack display(ItemLike item, List<Component> lore) {
        return decorate(new ItemStack(item), lore);
    }

    public static ItemStack display(ItemStack stack, List<Component> lore) {
        return decorate(stack, lore);
    }

    private static ItemStack decorate(ItemStack stack, List<Component> lore) {
        if (!lore.isEmpty()) {
            stack.set(DataComponents.LORE, new ItemLore(lore.stream().<Component>map(line -> plain(line).withStyle(ChatFormatting.GRAY)).toList()));
        }
        stack.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
        return stack;
    }

    public static String shortTime(String iso) {
        if (iso == null || iso.length() < 16) {
            return String.valueOf(iso);
        }
        return iso.substring(0, 10) + " " + iso.substring(11, 16) + " UTC";
    }
}
