package antan.itemlock.command;

import antan.itemlock.ItemLock;
import antan.itemlock.config.ItemLockConfig;
import antan.itemlock.lock.LockHolder;
import antan.itemlock.lock.LockTargets;
import antan.itemlock.message.Messages;
import antan.itemlock.permission.PermissionService;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

import java.util.Collection;

final class AdvancedCommands {
    private static final DynamicCommandExceptionType INVALID_ITEM = new DynamicCommandExceptionType(value -> Messages.INVALID_ITEM.get(value));
    private static final DynamicCommandExceptionType INVALID_MOD = new DynamicCommandExceptionType(value -> Messages.INVALID_MOD.get(value));
    private static final DynamicCommandExceptionType DISABLED = new DynamicCommandExceptionType(value -> Messages.FEATURE_DISABLED.get(value));

    private static final SuggestionProvider<CommandSourceStack> TAGS = (context, builder) ->
            SharedSuggestionProvider.suggestResource(BuiltInRegistries.ITEM.getTagNames().map(TagKey::location), builder);
    private static final SuggestionProvider<CommandSourceStack> NAMESPACES = (context, builder) ->
            SharedSuggestionProvider.suggest(BuiltInRegistries.ITEM.keySet().stream().map(ResourceLocation::getNamespace).distinct(), builder);
    private static final SuggestionProvider<CommandSourceStack> ITEMS = (context, builder) ->
            SharedSuggestionProvider.suggestResource(BuiltInRegistries.ITEM.keySet(), builder);

    private enum Kind {
        TAG("tag", "lock", "unlock"),
        MOD("mod", "lock", "unlock"),
        EXCEPT("except", "add", "remove");

        private final String literal;
        private final String add;
        private final String remove;

        Kind(String literal, String add, String remove) {
            this.literal = literal;
            this.add = add;
            this.remove = remove;
        }

        ArgumentType<?> type() {
            return this == MOD ? StringArgumentType.word() : ResourceLocationArgument.id();
        }

        SuggestionProvider<CommandSourceStack> suggestions() {
            return switch (this) {
                case TAG -> TAGS;
                case MOD -> NAMESPACES;
                case EXCEPT -> ITEMS;
            };
        }
    }

    private AdvancedCommands() {
    }

    static void register(com.mojang.brigadier.CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> global = Commands.literal("global");
        LiteralArgumentBuilder<CommandSourceStack> player = Commands.literal("player");
        for (Kind kind : Kind.values()) {
            global.then(branch(kind, false));
            player.then(branch(kind, true));
        }
        dispatcher.register(Commands.literal("itemlock").then(global).then(player));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> branch(Kind kind, boolean player) {
        return Commands.literal(kind.literal)
                .requires(PermissionService::canManage)
                .then(Commands.literal(kind.add).then(target(kind, player, true)))
                .then(Commands.literal(kind.remove).then(target(kind, player, false)));
    }

    private static com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?> target(Kind kind, boolean player, boolean add) {
        RequiredArgumentBuilder<CommandSourceStack, ?> target = Commands.argument("target", kind.type())
                .suggests(kind.suggestions())
                .executes(context -> run(kind, player, add, context, null));
        if (add && kind != Kind.EXCEPT) {
            target.then(Commands.argument("options", StringArgumentType.greedyString())
                    .executes(context -> run(kind, player, true, context, StringArgumentType.getString(context, "options"))));
        }
        if (!player) {
            return target;
        }
        return Commands.argument("player", GameProfileArgument.gameProfile()).then(target);
    }

    private static int run(Kind kind, boolean player, boolean add, CommandContext<CommandSourceStack> context, String options)
            throws CommandSyntaxException {
        ItemLockConfig.Advanced advanced = ItemLock.configManager().config().advanced;
        if (kind == Kind.TAG && !advanced.tags) {
            throw DISABLED.create("item tag locks");
        }
        if (kind == Kind.MOD && !advanced.modWide) {
            throw DISABLED.create("mod-wide locks");
        }
        ResourceLocation key = key(kind, context);
        LockOptions parsed = add ? LockOptions.parse(options) : LockOptions.NONE;
        CommandSourceStack source = context.getSource();
        if (!player) {
            return add ? LockActions.lock(source, LockHolder.GLOBAL, key, parsed) : LockActions.unlock(source, LockHolder.GLOBAL, key);
        }
        Collection<GameProfile> profiles = ItemLockCommand.profiles(context);
        return add ? LockActions.lockPlayers(source, profiles, key, parsed) : LockActions.unlockPlayers(source, profiles, key);
    }

    private static ResourceLocation key(Kind kind, CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        switch (kind) {
            case TAG:
                return LockTargets.tag(ResourceLocationArgument.getId(context, "target"));
            case MOD:
                String namespace = StringArgumentType.getString(context, "target");
                if (BuiltInRegistries.ITEM.keySet().stream().noneMatch(id -> id.getNamespace().equals(namespace))) {
                    throw INVALID_MOD.create(namespace);
                }
                return LockTargets.mod(namespace);
            default:
                ResourceLocation item = ResourceLocationArgument.getId(context, "target");
                if (!BuiltInRegistries.ITEM.containsKey(item) || item.equals(BuiltInRegistries.ITEM.getDefaultKey())) {
                    throw INVALID_ITEM.create(item.toString());
                }
                return LockTargets.except(item);
        }
    }
}
