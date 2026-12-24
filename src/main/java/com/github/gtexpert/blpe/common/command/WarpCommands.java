package com.github.gtexpert.blpe.common.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.NumberInvalidException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

import org.jetbrains.annotations.NotNull;

import com.github.gtexpert.blpe.common.CommandHelper;
import com.github.gtexpert.blpe.common.Permissions;
import com.github.gtexpert.blpe.teleport.TeleportData;
import com.github.gtexpert.blpe.teleport.TeleportManager;
import com.github.gtexpert.blpe.teleport.TeleportPoint;
import com.github.gtexpert.blpe.teleport.TeleportType;

/**
 * Global warp commands: /warp, /warps, /setwarp, /delwarp.
 * <p>
 * Reading/using warps is available to all players; creating and deleting warps
 * requires the {@code blpe.command.admin} permission node (OP by default).
 */
public final class WarpCommands {

    private WarpCommands() {}

    private static boolean isAdmin(ICommandSender sender) {
        if (Permissions.hasAdminPermission(sender)) return true;
        CommandHelper.sendError(sender, "blpe.command.no_permission");
        return false;
    }

    private static void listWarps(ICommandSender sender, TeleportData data) {
        Map<String, TeleportPoint> warps = data.getWarps();
        if (warps.isEmpty()) {
            CommandHelper.sendInfo(sender, "blpe.warp.list_empty");
            return;
        }
        CommandHelper.sendInfo(sender, "blpe.warp.list_header", warps.size());
        for (Map.Entry<String, TeleportPoint> entry : warps.entrySet()) {
            TeleportPoint point = entry.getValue();
            CommandHelper.sendInfo(sender, "blpe.warp.list_entry", entry.getKey(),
                    point.getDimension(), (int) Math.floor(point.getX()),
                    (int) Math.floor(point.getY()), (int) Math.floor(point.getZ()));
        }
    }

    private static List<String> warpNames(ICommandSender sender) {
        TeleportManager manager = TeleportManager.get();
        if (manager == null) return Collections.emptyList();
        return new ArrayList<>(manager.getData().getWarps().keySet());
    }

    public static class WarpCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "warp";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.warp.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            if (args.length > 1) {
                CommandHelper.sendError(sender, getUsage(sender));
                return;
            }
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;
            if (args.length == 0 || "list".equalsIgnoreCase(args[0])) {
                listWarps(sender, manager.getData());
                return;
            }
            EntityPlayerMP player = CommandHelper.asPlayer(sender);
            if (player == null) {
                CommandHelper.sendError(sender, "blpe.command.player_only");
                return;
            }
            String name = CommandHelper.normalizeName(args[0]);
            if (name == null) {
                CommandHelper.sendError(sender, "blpe.command.invalid_name");
                return;
            }
            TeleportPoint target = manager.getData().getWarp(name);
            if (target == null) {
                CommandHelper.sendError(sender, "blpe.warp.not_found", name);
                return;
            }
            final String warpName = name;
            manager.startTeleport(player, target, TeleportType.WARP,
                    () -> CommandHelper.sendSuccess(player, "blpe.warp.teleported", warpName));
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1) {
                List<String> names = new ArrayList<>();
                names.add("list");
                names.addAll(warpNames(sender));
                return CommandBase.getListOfStringsMatchingLastWord(args, names);
            }
            return Collections.emptyList();
        }
    }

    public static class WarpsCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "warps";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.warps.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;
            listWarps(sender, manager.getData());
        }
    }

    public static class SetWarpCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "setwarp";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.setwarp.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
            return Permissions.hasAdminPermission(sender);
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            if (!isAdmin(sender)) return;
            if (args.length != 1 && args.length != 4 && args.length != 5) {
                CommandHelper.sendError(sender, getUsage(sender));
                return;
            }
            String name = CommandHelper.normalizeName(args[0]);
            if (name == null || "list".equals(name)) {
                CommandHelper.sendError(sender, "blpe.command.invalid_name");
                return;
            }
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;

            EntityPlayerMP player = CommandHelper.asPlayer(sender);
            TeleportPoint point;
            if (args.length == 1) {
                if (player == null) {
                    CommandHelper.sendError(sender, "blpe.command.player_only");
                    return;
                }
                point = TeleportPoint.fromPlayer(player);
            } else {
                Double x = parseCoordinate(sender, args[1]);
                if (x == null) return;
                Double y = parseCoordinate(sender, args[2]);
                if (y == null) return;
                Double z = parseCoordinate(sender, args[3]);
                if (z == null) return;
                int dimension;
                if (args.length == 5) {
                    try {
                        dimension = CommandBase.parseInt(args[4]);
                    } catch (NumberInvalidException e) {
                        CommandHelper.sendError(sender, "blpe.warp.invalid_dimension");
                        return;
                    }
                } else if (player != null) {
                    dimension = player.dimension;
                } else {
                    CommandHelper.sendError(sender, "blpe.warp.dimension_required");
                    return;
                }
                if (!CommandHelper.isValidCoordinates(x, y, z)) {
                    CommandHelper.sendError(sender, "blpe.warp.invalid_coordinates");
                    return;
                }
                if (server.getWorld(dimension) == null) {
                    CommandHelper.sendError(sender, "blpe.command.invalid_dimension");
                    return;
                }
                float yaw = player != null ? player.rotationYaw : 0.0F;
                float pitch = player != null ? player.rotationPitch : 0.0F;
                point = new TeleportPoint(dimension, x, y, z, yaw, pitch);
            }
            if (!point.isValid()) {
                CommandHelper.sendError(sender, "blpe.warp.invalid_coordinates");
                return;
            }
            manager.getData().setWarp(name, point);
            CommandHelper.sendSuccess(sender, "blpe.warp.set", name);
        }

        @Nullable
        private static Double parseCoordinate(ICommandSender sender, String raw) {
            try {
                double value = CommandBase.parseDouble(raw);
                if (!Double.isFinite(value)) {
                    CommandHelper.sendError(sender, "blpe.warp.invalid_coordinates");
                    return null;
                }
                return value;
            } catch (NumberInvalidException e) {
                CommandHelper.sendError(sender, "blpe.warp.invalid_coordinates");
                return null;
            }
        }
    }

    public static class DelWarpCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "delwarp";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.delwarp.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
            return Permissions.hasAdminPermission(sender);
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            if (!isAdmin(sender)) return;
            if (args.length != 1) {
                CommandHelper.sendError(sender, getUsage(sender));
                return;
            }
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;
            String name = CommandHelper.normalizeName(args[0]);
            if (name == null || "list".equals(name)) {
                CommandHelper.sendError(sender, "blpe.command.invalid_name");
                return;
            }
            if (!manager.getData().removeWarp(name)) {
                CommandHelper.sendError(sender, "blpe.warp.not_found", name);
                return;
            }
            CommandHelper.sendSuccess(sender, "blpe.warp.deleted", name);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1) {
                return CommandBase.getListOfStringsMatchingLastWord(args, warpNames(sender));
            }
            return Collections.emptyList();
        }
    }
}
