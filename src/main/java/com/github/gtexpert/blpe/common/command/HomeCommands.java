package com.github.gtexpert.blpe.common.command;

import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

import org.jetbrains.annotations.NotNull;

import com.github.gtexpert.blpe.common.CommandHelper;
import com.github.gtexpert.blpe.common.ModConfig;
import com.github.gtexpert.blpe.teleport.PlayerTeleportData;
import com.github.gtexpert.blpe.teleport.TeleportManager;
import com.github.gtexpert.blpe.teleport.TeleportPoint;
import com.github.gtexpert.blpe.teleport.TeleportType;

/**
 * Personal home commands: /home, /sethome, /delhome, /homes.
 */
public final class HomeCommands {

    private HomeCommands() {}

    public static class HomeCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "home";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.home.usage";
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
            String name = CommandHelper.normalizeName(args.length > 0 ? args[0] : "home");
            if (name == null) {
                CommandHelper.sendError(sender, "blpe.command.invalid_name");
                return;
            }
            TeleportPoint target = manager.getData().getPlayerData(player.getUniqueID(), false).getHome(name);
            if (target == null) {
                CommandHelper.sendError(sender, "blpe.home.not_found", name);
                return;
            }
            final String homeName = name;
            manager.startTeleport(player, target, TeleportType.HOME,
                    () -> CommandHelper.sendSuccess(player, "blpe.home.teleported", homeName));
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1 && sender instanceof EntityPlayerMP && TeleportManager.get() != null) {
                PlayerTeleportData data = TeleportManager.get().getData()
                        .getPlayerData(((EntityPlayerMP) sender).getUniqueID(), false);
                return CommandBase.getListOfStringsMatchingLastWord(args, data.getHomes().keySet());
            }
            return Collections.emptyList();
        }
    }

    public static class SetHomeCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "sethome";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.sethome.usage";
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
            String name = CommandHelper.normalizeName(args.length > 0 ? args[0] : "home");
            if (name == null) {
                CommandHelper.sendError(sender, "blpe.command.invalid_name");
                return;
            }
            int maxHomes = Math.max(0, ModConfig.general.maxHomes);
            if (maxHomes <= 0) {
                CommandHelper.sendError(sender, "blpe.home.disabled");
                return;
            }
            PlayerTeleportData data = manager.getData().getPlayerData(player.getUniqueID(), true);
            if (data.getHome(name) == null && data.getHomes().size() >= maxHomes) {
                CommandHelper.sendError(sender, "blpe.home.limit", maxHomes);
                return;
            }
            data.setHome(name, TeleportPoint.fromPlayer(player));
            manager.getData().markDirty();
            CommandHelper.sendSuccess(sender, "blpe.home.set", name);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1 && sender instanceof EntityPlayerMP && TeleportManager.get() != null) {
                PlayerTeleportData data = TeleportManager.get().getData()
                        .getPlayerData(((EntityPlayerMP) sender).getUniqueID(), false);
                return CommandBase.getListOfStringsMatchingLastWord(args, data.getHomes().keySet());
            }
            return Collections.emptyList();
        }
    }

    public static class DelHomeCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "delhome";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.delhome.usage";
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
            String name = CommandHelper.normalizeName(args.length > 0 ? args[0] : "home");
            if (name == null) {
                CommandHelper.sendError(sender, "blpe.command.invalid_name");
                return;
            }
            PlayerTeleportData data = manager.getData().getPlayerData(player.getUniqueID(), true);
            if (!data.removeHome(name)) {
                CommandHelper.sendError(sender, "blpe.home.not_found", name);
                return;
            }
            manager.getData().markDirty();
            CommandHelper.sendSuccess(sender, "blpe.home.deleted", name);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1 && sender instanceof EntityPlayerMP && TeleportManager.get() != null) {
                PlayerTeleportData data = TeleportManager.get().getData()
                        .getPlayerData(((EntityPlayerMP) sender).getUniqueID(), false);
                return CommandBase.getListOfStringsMatchingLastWord(args, data.getHomes().keySet());
            }
            return Collections.emptyList();
        }
    }

    public static class HomesCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "homes";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.homes.usage";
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
            PlayerTeleportData data = manager.getData().getPlayerData(player.getUniqueID(), false);
            if (data.getHomes().isEmpty()) {
                CommandHelper.sendInfo(sender, "blpe.home.list_empty");
                return;
            }
            CommandHelper.sendInfo(sender, "blpe.home.list_header", data.getHomes().size());
            for (String name : data.getHomes().keySet()) {
                CommandHelper.sendInfo(sender, "blpe.list.entry", name);
            }
        }
    }
}
