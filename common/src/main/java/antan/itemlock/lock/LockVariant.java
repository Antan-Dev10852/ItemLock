package antan.itemlock.lock;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import it.unimi.dsi.fastutil.objects.Object2IntMap;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Optional;

public record LockVariant(ResourceLocation item, Kind kind, ResourceLocation value, int level) {
    public enum Kind {
        POTION("potion"),
        ENCHANT("enchant");

        private final String key;

        Kind(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    public String encode() {
        return HexFormat.of().formatHex((item + " " + kind.name() + " " + value + " " + level).getBytes(StandardCharsets.UTF_8));
    }

    public static Optional<LockVariant> decode(String hex) {
        try {
            String[] parts = new String(HexFormat.of().parseHex(hex), StandardCharsets.UTF_8).split(" ");
            if (parts.length != 4) {
                return Optional.empty();
            }
            ResourceLocation item = ResourceLocation.tryParse(parts[0]);
            ResourceLocation value = ResourceLocation.tryParse(parts[2]);
            if (item == null || value == null) {
                return Optional.empty();
            }
            return Optional.of(new LockVariant(item, Kind.valueOf(parts[1]), value, Integer.parseInt(parts[3])));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public String describe() {
        String suffix = kind == Kind.ENCHANT && level > 1 ? ":" + level : "";
        return item + "{" + kind.key() + "=" + value + suffix + "}";
    }

    public boolean matches(ItemStack stack) {
        if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(item)) {
            return false;
        }
        if (kind == Kind.POTION) {
            PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
            return contents != null && contents.potion()
                    .flatMap(Holder::unwrapKey)
                    .map(key -> key.location().equals(value))
                    .orElse(false);
        }
        for (Object2IntMap.Entry<Holder<Enchantment>> enchantment : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            boolean same = enchantment.getKey().unwrapKey().map(key -> key.location().equals(value)).orElse(false);
            if (same && enchantment.getIntValue() >= level) {
                return true;
            }
        }
        return false;
    }
}
