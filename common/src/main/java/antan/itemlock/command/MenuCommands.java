package antan.itemlock.command;

import antan.itemlock.gui.ConfiscatedScreen;
import antan.itemlock.gui.GuiService;
import antan.itemlock.gui.HistoryScreen;
import antan.itemlock.gui.PickerState;
import antan.itemlock.gui.ItemPickerScreen;
import antan.itemlock.gui.MainScreen;
import antan.itemlock.gui.PlayerLocksScreen;
import antan.itemlock.lock.LockHolder;
import antan.itemlock.network.ServerNetwork;
import antan.itemlock.network.ViewIds;
import antan.itemlock.permission.PermissionService;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public final class MenuCommands {
    private static final SimpleCommandExceptionType NO_PLAYER =
            new SimpleCommandExceptionType(Component.translatableWithFallback("message.itemlock.command.no_player", "No matching player was found."));

    private MenuCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> menu() {
        return Commands.literal("menu")
                .requires(PermissionService::canView)
                .then(Commands.literal("confiscated")
                        .executes(context -> records(context, false, ""))
                        .then(Commands.argument("filter", StringArgumentType.greedyString())
                                .executes(context -> records(context, false, StringArgumentType.getString(context, "filter")))))
                .then(Commands.literal("history")
                        .executes(context -> records(context, true, ""))
                        .then(Commands.argument("filter", StringArgumentType.greedyString())
                                .executes(context -> records(context, true, StringArgumentType.getString(context, "filter")))))
                .executes(MenuCommands::main)
                .then(Commands.literal("chest")
                        .executes(MenuCommands::chest))
                .then(Commands.literal("search")
                        .requires(PermissionService::canManage)
                        .then(Commands.argument("text", StringArgumentType.greedyString())
                                .executes(MenuCommands::search)))
                .then(Commands.literal("player")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .executes(MenuCommands::player)));
    }

    private static int main(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (ServerNetwork.hasClientUi(player)) {
            ServerNetwork.open(player, ViewIds.GLOBAL, "", "");
        } else {
            GuiService.open(player, new MainScreen());
        }
        return 1;
    }

    private static int records(CommandContext<CommandSourceStack> context, boolean history, String filter)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (ServerNetwork.hasClientUi(player)) {
            ServerNetwork.open(player, history ? ViewIds.HISTORY : ViewIds.CONFISCATED, "", filter);
        } else {
            GuiService.open(player, history ? new HistoryScreen(null, "*", filter, 0) : new ConfiscatedScreen(filter, 0));
        }
        return 1;
    }

    private static int chest(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GuiService.open(context.getSource().getPlayerOrException(), new MainScreen());
        return 1;
    }

    private static int search(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String text = StringArgumentType.getString(context, "text");
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (ServerNetwork.hasClientUi(player)) {
            ServerNetwork.open(player, ViewIds.PICKER, "", text);
        } else {
            GuiService.open(player, new ItemPickerScreen(PickerState.of(LockHolder.GLOBAL, text)));
        }
        return 1;
    }

    private static int player(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<GameProfile> profiles = GameProfileArgument.getGameProfiles(context, "player");
        if (profiles.isEmpty()) {
            throw NO_PLAYER.create();
        }
        GameProfile profile = profiles.iterator().next();
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (ServerNetwork.hasClientUi(player)) {
            ServerNetwork.open(player, ViewIds.PLAYER, profile.getId().toString(), profile.getName());
        } else {
            GuiService.open(player, new PlayerLocksScreen(profile.getId(), profile.getName(), 0));
        }
        return 1;
    }
}
