package antan.itemlock.lock;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

public record LockCondition(Type type, ResourceLocation id) {
    public enum Type {
        UNTIL_ADVANCEMENT("until"),
        IN_DIMENSION("in");

        private final String key;

        Type(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    public String serialize() {
        return type.key() + " " + id;
    }

    public static Optional<LockCondition> parse(String text) {
        String[] parts = text.split(" ", 2);
        if (parts.length != 2) {
            return Optional.empty();
        }
        ResourceLocation id = ResourceLocation.tryParse(parts[1]);
        if (id == null) {
            return Optional.empty();
        }
        for (Type type : Type.values()) {
            if (type.key().equals(parts[0])) {
                return Optional.of(new LockCondition(type, id));
            }
        }
        return Optional.empty();
    }

    public boolean lockApplies(ServerPlayer player) {
        return switch (type) {
            case IN_DIMENSION -> player.level().dimension().location().equals(id);
            case UNTIL_ADVANCEMENT -> {
                AdvancementHolder advancement = player.server.getAdvancements().get(id);
                yield advancement == null || !player.getAdvancements().getOrStartProgress(advancement).isDone();
            }
        };
    }
}
