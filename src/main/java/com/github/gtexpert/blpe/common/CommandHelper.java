package com.github.gtexpert.blpe.common;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;

import com.github.gtexpert.blpe.teleport.TeleportManager;
import com.github.gtexpert.blpe.teleport.TeleportPoint;

/**
 * Shared command-layer helpers for messages, player lookup and input validation.
 */
public final class CommandHelper {

    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-z0-9_-]{1,32}$");

    private CommandHelper() {}

    public static ITextComponent translate(String key, Object... args) {
        return new TextComponentTranslation(key, args);
    }

    public static void sendMessage(ICommandSender sender, TextFormatting color, String key, Object... args) {
        if (sender == null) return;
        TextComponentTranslation message = new TextComponentTranslation(key, args);
        message.getStyle().setColor(color);
        sender.sendMessage(message);
    }

    public static void sendError(ICommandSender sender, String key, Object... args) {
        sendMessage(sender, TextFormatting.RED, key, args);
    }

    public static void sendSuccess(ICommandSender sender, String key, Object... args) {
        sendMessage(sender, TextFormatting.GREEN, key, args);
    }

    public static void sendInfo(ICommandSender sender, String key, Object... args) {
        sendMessage(sender, TextFormatting.YELLOW, key, args);
    }

    public static void sendActionBar(EntityPlayerMP player, String key, Object... args) {
        if (player == null) return;
        TextComponentTranslation message = new TextComponentTranslation(key, args);
        message.getStyle().setColor(TextFormatting.YELLOW);
        player.sendStatusMessage(message, true);
    }

    @Nullable
    public static EntityPlayerMP asPlayer(ICommandSender sender) {
        return sender instanceof EntityPlayerMP ? (EntityPlayerMP) sender : null;
    }

    @Nullable
    public static EntityPlayerMP findOnlinePlayer(MinecraftServer server, String name) {
        if (server == null || name == null || name.isEmpty()) return null;
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            if (player.getName().equalsIgnoreCase(name)) {
                return player;
            }
        }
        return null;
    }

    public static boolean samePlayer(ICommandSender sender, EntityPlayerMP player) {
        return sender instanceof EntityPlayerMP &&
                ((EntityPlayerMP) sender).getUniqueID().equals(player.getUniqueID());
    }

    public static String playerName(MinecraftServer server, UUID playerId) {
        if (playerId == null) return "?";
        if (server != null) {
            EntityPlayerMP online = server.getPlayerList().getPlayerByUUID(playerId);
            if (online != null) return online.getName();
        }
        return playerId.toString().substring(0, 8);
    }

    public static List<String> onlinePlayerNames(MinecraftServer server, @Nullable UUID exclude) {
        List<String> names = new ArrayList<>();
        if (server == null) return names;
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            if (exclude == null || !exclude.equals(player.getUniqueID())) {
                names.add(player.getName());
            }
        }
        return names;
    }

    /**
     * Lowercases and validates a home/warp name. Allowed: {@code [a-z0-9_-]{1,32}}.
     *
     * @return normalized name, or null if invalid/empty.
     */
    @Nullable
    public static String normalizeName(@Nullable String raw) {
        if (raw == null) return null;
        String name = raw.toLowerCase(Locale.ROOT);
        return NAME_PATTERN.matcher(name).matches() ? name : null;
    }

    public static boolean isValidCoordinates(double x, double y, double z) {
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) &&
                Math.abs(x) <= TeleportPoint.MAX_HORIZONTAL_COORDINATE &&
                Math.abs(z) <= TeleportPoint.MAX_HORIZONTAL_COORDINATE &&
                y >= 0.0D && y <= 255.0D;
    }

    public static boolean isNumeric(String value) {
        if (value == null || value.isEmpty()) return false;
        try {
            return Double.isFinite(Double.parseDouble(value));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Nullable
    public static TeleportManager managerOrError(ICommandSender sender) {
        TeleportManager manager = TeleportManager.get();
        if (manager == null) {
            sendError(sender, "blpe.command.no_manager");
        }
        return manager;
    }
}
