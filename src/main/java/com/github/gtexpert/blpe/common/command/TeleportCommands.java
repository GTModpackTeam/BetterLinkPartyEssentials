package com.github.gtexpert.blpe.common.command;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.NumberInvalidException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import org.jetbrains.annotations.NotNull;

import com.github.gtexpert.blpe.common.CommandHelper;
import com.github.gtexpert.blpe.common.ModConfig;
import com.github.gtexpert.blpe.common.Permissions;
import com.github.gtexpert.blpe.teleport.TeleportManager;
import com.github.gtexpert.blpe.teleport.TeleportPoint;
import com.github.gtexpert.blpe.teleport.TeleportSafety;
import com.github.gtexpert.blpe.teleport.TeleportType;

/**
 * Miscellaneous teleport commands: /spawn, /back, /rtp and the admin /tpl.
 */
public final class TeleportCommands {

    private TeleportCommands() {}

    public static class SpawnCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "spawn";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.spawn.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            EntityPlayerMP player = CommandHelper.asPlayer(sender);
            if (player == null) {
                CommandHelper.sendError(sender, "blpe.command.player_only");
                return;
            }
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;
            TeleportPoint spawn = TeleportSafety.getSpawnPoint(server, ModConfig.general.spawnDimension);
            if (spawn == null) {
                CommandHelper.sendError(sender, "blpe.teleport.world_missing", ModConfig.general.spawnDimension);
                return;
            }
            manager.startTeleport(player, spawn, TeleportType.SPAWN,
                    () -> CommandHelper.sendSuccess(player, "blpe.spawn.success"));
        }
    }

    public static class BackCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "back";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.back.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            EntityPlayerMP player = CommandHelper.asPlayer(sender);
            if (player == null) {
                CommandHelper.sendError(sender, "blpe.command.player_only");
                return;
            }
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;
            TeleportPoint target = manager.peekBack(player.getUniqueID());
            if (target == null) {
                CommandHelper.sendError(sender, "blpe.back.empty");
                return;
            }
            manager.startTeleport(player, target, TeleportType.BACK, () -> {
                manager.consumeBack(player.getUniqueID(), target);
                CommandHelper.sendSuccess(player, "blpe.back.success");
            });
        }
    }

    public static class RtpCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "rtp";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.rtp.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            EntityPlayerMP player = CommandHelper.asPlayer(sender);
            if (player == null) {
                CommandHelper.sendError(sender, "blpe.command.player_only");
                return;
            }
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;
            int dimension = ModConfig.rtp.dimension == -1 ? player.dimension : ModConfig.rtp.dimension;
            World world = server.getWorld(dimension);
            if (world == null) {
                CommandHelper.sendError(sender, "blpe.teleport.world_missing", dimension);
                return;
            }
            TeleportPoint destination = TeleportSafety.findRandomDestination(world,
                    ModConfig.rtp.minDistance, ModConfig.rtp.maxDistance, ModConfig.rtp.maxTries,
                    ModConfig.rtp.avoidWaterBiomes, ModConfig.rtp.avoidClaimedChunks);
            if (destination == null) {
                CommandHelper.sendError(sender, "blpe.rtp.failed");
                return;
            }
            manager.startTeleport(player, destination, TeleportType.RTP,
                    () -> CommandHelper.sendSuccess(player, "blpe.rtp.teleported"));
        }
    }

    public static class TplCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "tpl";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.tpl.usage";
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
            if (!Permissions.hasAdminPermission(sender)) {
                CommandHelper.sendError(sender, "blpe.command.no_permission");
                return;
            }
            if (args.length < 1 || args.length > 5) {
                CommandHelper.sendError(sender, getUsage(sender));
                return;
            }
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;

            if (args.length == 1) {
                EntityPlayerMP target = findPlayer(sender, server, args[0]);
                if (target == null) return;
                EntityPlayerMP source = requirePlayer(sender);
                if (source == null) return;
                teleportToPlayer(sender, manager, source, target);
                return;
            }
            if (args.length == 2) {
                EntityPlayerMP source = findPlayer(sender, server, args[0]);
                if (source == null) return;
                EntityPlayerMP target = findPlayer(sender, server, args[1]);
                if (target == null) return;
                teleportToPlayer(sender, manager, source, target);
                return;
            }
            if (args.length == 3) {
                EntityPlayerMP source = requirePlayer(sender);
                if (source == null) return;
                double[] coords = parseCoords(sender, args[0], args[1], args[2]);
                if (coords == null) return;
                if (!validCoordinates(sender, coords, source.dimension)) return;
                teleportToCoords(sender, manager, source, coords[0], coords[1], coords[2], source.dimension);
                return;
            }
            if (args.length == 4) {
                EntityPlayerMP possibleSource = CommandHelper.findOnlinePlayer(server, args[0]);
                if (possibleSource != null && CommandHelper.isNumeric(args[1]) &&
                        CommandHelper.isNumeric(args[2]) && CommandHelper.isNumeric(args[3])) {
                    double[] coords = parseCoords(sender, args[1], args[2], args[3]);
                    if (coords == null) return;
                    if (!validCoordinates(sender, coords, possibleSource.dimension)) return;
                    teleportToCoords(sender, manager, possibleSource, coords[0], coords[1], coords[2],
                            possibleSource.dimension);
                    return;
                }
                EntityPlayerMP source = requirePlayer(sender);
                if (source == null) return;
                double[] coords = parseCoords(sender, args[0], args[1], args[2]);
                if (coords == null) return;
                Integer dimension = parseDimension(sender, args[3]);
                if (dimension == null) return;
                if (!validCoordinates(sender, coords, dimension)) return;
                teleportToCoords(sender, manager, source, coords[0], coords[1], coords[2], dimension);
                return;
            }
            // args.length == 5: <player> <x> <y> <z> <dimension>
            EntityPlayerMP source = findPlayer(sender, server, args[0]);
            if (source == null) return;
            double[] coords = parseCoords(sender, args[1], args[2], args[3]);
            if (coords == null) return;
            Integer dimension = parseDimension(sender, args[4]);
            if (dimension == null) return;
            if (!validCoordinates(sender, coords, dimension)) return;
            teleportToCoords(sender, manager, source, coords[0], coords[1], coords[2], dimension);
        }

        @Nullable
        private static EntityPlayerMP requirePlayer(ICommandSender sender) {
            EntityPlayerMP player = CommandHelper.asPlayer(sender);
            if (player == null) {
                CommandHelper.sendError(sender, "blpe.command.player_only");
            }
            return player;
        }

        @Nullable
        private static EntityPlayerMP findPlayer(ICommandSender sender, MinecraftServer server, String name) {
            EntityPlayerMP player = CommandHelper.findOnlinePlayer(server, name);
            if (player == null) {
                CommandHelper.sendError(sender, "blpe.player.not_found", name);
            }
            return player;
        }

        @Nullable
        private static double[] parseCoords(ICommandSender sender, String xRaw, String yRaw, String zRaw) {
            try {
                double x = CommandBase.parseDouble(xRaw);
                double y = CommandBase.parseDouble(yRaw);
                double z = CommandBase.parseDouble(zRaw);
                if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
                    CommandHelper.sendError(sender, "blpe.tpl.invalid_coordinates");
                    return null;
                }
                return new double[] { x, y, z };
            } catch (NumberInvalidException e) {
                CommandHelper.sendError(sender, "blpe.tpl.invalid_coordinates");
                return null;
            }
        }

        @Nullable
        private static Integer parseDimension(ICommandSender sender, String raw) {
            try {
                return CommandBase.parseInt(raw);
            } catch (NumberInvalidException e) {
                CommandHelper.sendError(sender, "blpe.warp.invalid_dimension");
                return null;
            }
        }

        private static boolean validCoordinates(ICommandSender sender, double[] coords, int dimension) {
            if (!CommandHelper.isValidCoordinates(coords[0], coords[1], coords[2])) {
                CommandHelper.sendError(sender, "blpe.tpl.invalid_coordinates");
                return false;
            }
            if (sender.getServer() == null || sender.getServer().getWorld(dimension) == null) {
                CommandHelper.sendError(sender, "blpe.command.invalid_dimension");
                return false;
            }
            return true;
        }

        private static void teleportToPlayer(ICommandSender sender, TeleportManager manager,
                                             EntityPlayerMP source, EntityPlayerMP target) {
            TeleportPoint destination = TeleportPoint.fromPlayer(target);
            final String sourceName = source.getName();
            final String targetName = target.getName();
            boolean started = manager.startTeleport(source, destination, TeleportType.ADMIN, () -> {
                CommandHelper.sendSuccess(source, "blpe.tpl.teleported_player", targetName);
                if (!CommandHelper.samePlayer(sender, source)) {
                    CommandHelper.sendSuccess(sender, "blpe.tpl.command_success", sourceName, targetName);
                }
                if (!source.getUniqueID().equals(target.getUniqueID())) {
                    CommandHelper.sendInfo(target, "blpe.tpl.incoming", sourceName);
                }
            });
            if (!started && !CommandHelper.samePlayer(sender, source)) {
                CommandHelper.sendError(sender, "blpe.tpl.failed", sourceName);
            }
        }

        private static void teleportToCoords(ICommandSender sender, TeleportManager manager,
                                             EntityPlayerMP source, double x, double y, double z, int dimension) {
            TeleportPoint destination = new TeleportPoint(dimension, x, y, z,
                    source.rotationYaw, source.rotationPitch);
            final String sourceName = source.getName();
            final String coordX = formatCoord(x);
            final String coordY = formatCoord(y);
            final String coordZ = formatCoord(z);
            boolean started = manager.startTeleport(source, destination, TeleportType.ADMIN, () -> {
                CommandHelper.sendSuccess(source, "blpe.tpl.teleported_coords",
                        coordX, coordY, coordZ, dimension);
                if (!CommandHelper.samePlayer(sender, source)) {
                    CommandHelper.sendSuccess(sender, "blpe.tpl.command_success_coords",
                            sourceName, coordX, coordY, coordZ, dimension);
                }
            });
            if (!started && !CommandHelper.samePlayer(sender, source)) {
                CommandHelper.sendError(sender, "blpe.tpl.failed", sourceName);
            }
        }

        private static String formatCoord(double value) {
            if (Math.abs(value - Math.rint(value)) < 0.0001D) {
                return Long.toString((long) Math.rint(value));
            }
            return String.format(Locale.ROOT, "%.2f", value);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1 || (args.length == 2 && args[0] != null &&
                    CommandHelper.findOnlinePlayer(server, args[0]) != null)) {
                return CommandBase.getListOfStringsMatchingLastWord(args,
                        CommandHelper.onlinePlayerNames(server, null));
            }
            return Collections.emptyList();
        }
    }
}
