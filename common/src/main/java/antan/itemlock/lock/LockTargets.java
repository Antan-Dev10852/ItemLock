package antan.itemlock.lock;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public final class LockTargets {
    public static final String TAG_NAMESPACE = "itemlock_tag";
    public static final String MOD_NAMESPACE = "itemlock_mod";
    public static final String EXCEPT_NAMESPACE = "itemlock_except";

    private LockTargets() {
    }

    public static final String VARIANT_NAMESPACE = "itemlock_variant";

    public static ResourceLocation variant(LockVariant variant) {
        return ResourceLocation.fromNamespaceAndPath(VARIANT_NAMESPACE, variant.encode());
    }

    public static boolean isVariant(ResourceLocation key) {
        return key.getNamespace().equals(VARIANT_NAMESPACE);
    }

    public static Optional<LockVariant> variantOf(ResourceLocation key) {
        return isVariant(key) ? LockVariant.decode(key.getPath()) : Optional.empty();
    }

    public static ResourceLocation tag(ResourceLocation tagId) {
        return ResourceLocation.fromNamespaceAndPath(TAG_NAMESPACE, tagId.getNamespace() + "/" + tagId.getPath());
    }

    public static ResourceLocation mod(String namespace) {
        return ResourceLocation.fromNamespaceAndPath(MOD_NAMESPACE, namespace);
    }

    public static ResourceLocation except(ResourceLocation item) {
        return ResourceLocation.fromNamespaceAndPath(EXCEPT_NAMESPACE, item.getNamespace() + "/" + item.getPath());
    }

    public static boolean isTag(ResourceLocation key) {
        return key.getNamespace().equals(TAG_NAMESPACE);
    }

    public static boolean isMod(ResourceLocation key) {
        return key.getNamespace().equals(MOD_NAMESPACE);
    }

    public static boolean isException(ResourceLocation key) {
        return key.getNamespace().equals(EXCEPT_NAMESPACE);
    }

    public static boolean isItem(ResourceLocation key) {
        return !isTag(key) && !isMod(key) && !isException(key) && !isVariant(key);
    }

    public static Optional<ResourceLocation> unwrap(ResourceLocation key) {
        if (!isTag(key) && !isException(key)) {
            return Optional.empty();
        }
        String path = key.getPath();
        int slash = path.indexOf('/');
        if (slash <= 0) {
            return Optional.empty();
        }
        return Optional.ofNullable(ResourceLocation.tryBuild(path.substring(0, slash), path.substring(slash + 1)));
    }

    public static Optional<TagKey<Item>> tagKey(ResourceLocation key) {
        if (!isTag(key)) {
            return Optional.empty();
        }
        return unwrap(key).map(id -> TagKey.create(Registries.ITEM, id));
    }

    public static String display(ResourceLocation key) {
        if (isTag(key)) {
            return "#" + unwrap(key).map(ResourceLocation::toString).orElse(key.getPath());
        }
        if (isMod(key)) {
            return key.getPath() + ":*";
        }
        if (isException(key)) {
            return "except " + unwrap(key).map(ResourceLocation::toString).orElse(key.getPath());
        }
        if (isVariant(key)) {
            return variantOf(key).map(LockVariant::describe).orElse(key.getPath());
        }
        return key.toString();
    }

    public static String spec(ResourceLocation key) {
        if (isException(key)) {
            return "!" + unwrap(key).map(ResourceLocation::toString).orElse(key.getPath());
        }
        return display(key);
    }

    public static ResourceLocation iconItem(ResourceLocation key) {
        if (isException(key)) {
            return unwrap(key).orElse(key);
        }
        return variantOf(key).map(LockVariant::item).orElse(key);
    }

    public static boolean matches(ResourceLocation key, ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (isTag(key)) {
            return tagKey(key).map(stack::is).orElse(false);
        }
        if (isMod(key)) {
            return id.getNamespace().equals(key.getPath());
        }
        if (isVariant(key)) {
            return variantOf(key).map(variant -> variant.matches(stack)).orElse(false);
        }
        return id.equals(key);
    }
}
