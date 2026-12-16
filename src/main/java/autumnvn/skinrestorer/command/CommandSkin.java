package autumnvn.skinrestorer.command;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;

import autumnvn.skinrestorer.server.ServerSkins;
import autumnvn.skinrestorer.skin.SkinEntry;

public class CommandSkin extends CommandBase {

    private static final List<String> SUBCOMMANDS = Arrays.asList("set", "clear", "reset", "refresh");
    private static final List<String> PROVIDERS = Arrays.asList(SkinEntry.MOJANG, SkinEntry.WEB);
    private static final List<String> VARIANTS = Arrays.asList(SkinEntry.CLASSIC, SkinEntry.SLIM);

    @Override
    public String getCommandName() {
        return "skin";
    }

    @Override
    public List<String> getCommandAliases() {
        return Arrays.asList("skins");
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/skin set <mojang|web> [classic|slim] <value> | clear | reset | refresh";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            reply(sender, getCommandUsage(sender));
            return;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "set":
                set(sender, args);
                break;
            case "clear":
                clear(sender);
                break;
            case "reset":
                reset(sender);
                break;
            case "refresh":
                refresh(sender);
                break;
            default:
                throw new WrongUsageException(getCommandUsage(sender));
        }
    }

    private static void set(ICommandSender sender, String[] args) {
        String name = playerName(sender);
        if (args.length < 3 || args.length > 4) {
            throw new WrongUsageException("/skin set <mojang|web> [classic|slim] <value>");
        }
        String provider = args[1].toLowerCase(Locale.ROOT);
        if (!PROVIDERS.contains(provider)) {
            throw new CommandException("Unknown provider '" + args[1] + "'.");
        }
        String variant = SkinEntry.AUTO;
        String value;
        if (args.length == 4) {
            variant = args[2].toLowerCase(Locale.ROOT);
            if (!VARIANTS.contains(variant)) {
                throw new WrongUsageException("/skin set <mojang|web> [classic|slim] <value>");
            }
            value = args[3];
        } else {
            value = args[2];
        }
        ServerSkins.INSTANCE.set(name, new SkinEntry(provider + ":" + value, variant));
        reply(sender, "Resolving your skin...");
    }

    private static void clear(ICommandSender sender) {
        ServerSkins.INSTANCE.clear(playerName(sender));
        reply(sender, "Cleared your skin.");
    }

    private static void reset(ICommandSender sender) {
        ServerSkins.INSTANCE.reset(playerName(sender));
        reply(sender, "Reset your skin.");
    }

    private static void refresh(ICommandSender sender) {
        ServerSkins.INSTANCE.refresh(playerName(sender));
        reply(sender, "Refreshing your skin...");
    }

    private static String playerName(ICommandSender sender) {
        if (!(sender instanceof EntityPlayerMP)) {
            throw new CommandException("Only players can change their skin.");
        }
        return sender.getCommandSenderName();
    }

    private static void reply(ICommandSender sender, String message) {
        sender.addChatMessage(new ChatComponentText(message));
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, SUBCOMMANDS.toArray(new String[0]));
        }
        if (!"set".equals(args[0].toLowerCase(Locale.ROOT))) {
            return null;
        }
        if (args.length == 2) {
            return getListOfStringsMatchingLastWord(args, PROVIDERS.toArray(new String[0]));
        }
        if (!PROVIDERS.contains(args[1].toLowerCase(Locale.ROOT))) {
            return null;
        }
        if (args.length == 3) {
            return getListOfStringsMatchingLastWord(args, VARIANTS.toArray(new String[0]));
        }
        return null;
    }
}
