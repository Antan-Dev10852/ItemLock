package antan.itemlock.command;

import antan.itemlock.ItemLock;
import antan.itemlock.config.ItemLockConfig;
import antan.itemlock.lock.LockTargets;
import antan.itemlock.lock.LockVariant;
import antan.itemlock.message.Messages;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TargetParser {
    private static final Pattern VARIANT = Pattern.compile("([^{]+)\\{(potion|enchant)=([a-z0-9_.-]+:[a-z0-9_./-]+)(?::(\\d{1,3}))?}");
    private static final DynamicCommandExceptionType INVALID_ITEM = new DynamicCommandExceptionType(value -> Messages.INVALID_ITEM.get(value));
    private static final DynamicCommandExceptionType INVALID_MOD = new DynamicCommandExceptionType(value -> Messages.INVALID_MOD.get(value));
    private static final DynamicCommandExceptionType INVALID_TARGET = new DynamicCommandExceptionType(value -> Messages.INVALID_TARGET.get(value));
    private static final DynamicCommandExceptionType DISABLED = new DynamicCommandExceptionType(value -> Messages.FEATURE_DISABLED.get(value));

    private TargetParser() {
    }

    public static ResourceLocation parse(String text, HolderLookup.Provider registries) throws CommandSyntaxException {
        ItemLockConfig.Advanced advanced = ItemLock.configManager().config().advanced;
        if (text.startsWith("#")) {
            if (!advanced.tags) {
                throw DISABLED.create("item tag locks");
            }
            ResourceLocation tag = ResourceLocation.tryParse(text.substring(1));
            if (tag == null) {
                throw INVALID_TARGET.create(text);
            }
            return LockTargets.tag(tag);
        }
        if (text.startsWith("!")) {
            return LockTargets.except(item(text.substring(1)));
        }
        if (text.endsWith(":*")) {
            if (!advanced.modWide) {
                throw DISABLED.create("mod-wide locks");
            }
            String namespace = text.substring(0, text.length() - 2);
            if (BuiltInRegistries.ITEM.keySet().stream().noneMatch(id -> id.getNamespace().equals(namespace))) {
                throw INVALID_MOD.create(namespace);
            }
            return LockTargets.mod(namespace);
        }
        if (text.indexOf('{') < 0) {
            return item(text);
        }
        if (!advanced.variants) {
            throw DISABLED.create("component locks");
        }
        Matcher matcher = VARIANT.matcher(text);
        if (!matcher.matches()) {
            throw INVALID_TARGET.create(text);
        }
        ResourceLocation item = item(matcher.group(1));
        ResourceLocation value = ResourceLocation.tryParse(matcher.group(3));
        LockVariant.Kind kind = matcher.group(2).equals("potion") ? LockVariant.Kind.POTION : LockVariant.Kind.ENCHANT;
        boolean known = value != null && (kind == LockVariant.Kind.POTION
                ? BuiltInRegistries.POTION.containsKey(value)
                : registries.lookupOrThrow(Registries.ENCHANTMENT).get(ResourceKey.create(Registries.ENCHANTMENT, value)).isPresent());
        if (!known) {
            throw INVALID_TARGET.create(text);
        }
        int level = matcher.group(4) == null ? 1 : Integer.parseInt(matcher.group(4));
        return LockTargets.variant(new LockVariant(item, kind, value, level));
    }

    private static ResourceLocation item(String text) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocation.tryParse(text);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id) || id.equals(BuiltInRegistries.ITEM.getDefaultKey())) {
            throw INVALID_ITEM.create(text);
        }
        return id;
    }
}
