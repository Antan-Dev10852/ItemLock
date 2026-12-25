package antan.itemlock.command;

import antan.itemlock.ItemLock;
import antan.itemlock.config.ItemLockConfig;
import antan.itemlock.lock.LockAction;
import antan.itemlock.lock.LockCondition;
import antan.itemlock.message.Messages;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.resources.ResourceLocation;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

public record LockOptions(Instant expiresAt, LockCondition condition, Set<LockAction> actions, String reason) {
    public static final LockOptions NONE = new LockOptions(null, null, Set.of(), null);

    private static final int MAX_REASON = 120;
    private static final String REASON = "reason:";
    private static final String ONLY = "only:";
    private static final SimpleCommandExceptionType INVALID = new SimpleCommandExceptionType(Messages.INVALID_OPTIONS.get());
    private static final DynamicCommandExceptionType DISABLED = new DynamicCommandExceptionType(value -> Messages.FEATURE_DISABLED.get(value));

    public static LockOptions parse(String text) throws CommandSyntaxException {
        if (text == null || text.isBlank()) {
            return NONE;
        }
        String options = text.trim();
        String reason = null;
        int reasonStart = options.startsWith(REASON) ? 0 : options.indexOf(" " + REASON) + 1;
        if (reasonStart > 0 || options.startsWith(REASON)) {
            reason = unquote(options.substring(reasonStart + REASON.length()).trim());
            options = options.substring(0, reasonStart).trim();
        }
        ItemLockConfig.Advanced advanced = ItemLock.configManager().config().advanced;
        String[] tokens = options.isEmpty() ? new String[0] : options.split("\\s+");
        Instant expires = null;
        LockCondition condition = null;
        Set<LockAction> actions = EnumSet.noneOf(LockAction.class);
        for (int index = 0; index < tokens.length; index++) {
            String token = tokens[index];
            Optional<Duration> duration = DurationParser.parse(token);
            if (duration.isPresent() && expires == null) {
                if (!advanced.temporary) {
                    throw DISABLED.create("temporary locks");
                }
                expires = Instant.now().plus(duration.get());
            } else if (token.startsWith(ONLY)) {
                for (String name : token.substring(ONLY.length()).split(",")) {
                    actions.add(LockAction.parse(name).orElseThrow(INVALID::create));
                }
            } else if ((token.equals("until") || token.equals("in")) && index + 1 < tokens.length && condition == null) {
                ResourceLocation id = ResourceLocation.tryParse(tokens[++index]);
                if (id == null) {
                    throw INVALID.create();
                }
                boolean dimension = token.equals("in");
                if (!advanced.conditional || (dimension && !advanced.dimensionSpecific)) {
                    throw DISABLED.create(dimension ? "dimension-specific locks" : "conditional locks");
                }
                condition = new LockCondition(dimension ? LockCondition.Type.IN_DIMENSION : LockCondition.Type.UNTIL_ADVANCEMENT, id);
            } else {
                throw INVALID.create();
            }
        }
        return new LockOptions(expires, condition, actions, reason);
    }

    private static String unquote(String text) {
        String value = text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")
                ? text.substring(1, text.length() - 1) : text;
        return value.length() > MAX_REASON ? value.substring(0, MAX_REASON) : value;
    }

    public String detail() {
        StringBuilder detail = new StringBuilder(expiresAt == null ? "permanent" : expiresAt.toString());
        if (condition != null) {
            detail.append(", ").append(condition.serialize());
        }
        if (!actions.isEmpty()) {
            detail.append(", only ").append(actions.stream().sorted().map(LockAction::key).collect(java.util.stream.Collectors.joining(",")));
        }
        if (reason != null) {
            detail.append(", ").append(reason);
        }
        return detail.toString();
    }
}
