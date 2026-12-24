package com.github.gtexpert.blpe.common.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

import org.jetbrains.annotations.NotNull;

import com.github.gtexpert.blpc.api.party.Party;
import com.github.gtexpert.blpc.api.util.PartyQueryUtil;
import com.github.gtexpert.blpe.common.CommandHelper;
import com.github.gtexpert.blpe.teleport.TeleportManager;
import com.github.gtexpert.blpe.teleport.TeleportPoint;
import com.github.gtexpert.blpe.teleport.TeleportType;

/**
 * Player-to-player teleport commands: /tpa, /tpahere, /tpaccept, /tpdeny,
 * /tpcancel and the party teleport /ptp.
 */
public final class TpaCommands {

    private TpaCommands() {}

    @Nullable
    private static EntityPlayerMP requirePlayer(ICommandSender sender) {
        EntityPlayerMP player = CommandHelper.asPlayer(sender);
        if (player == null) {
            CommandHelper.sendError(sender, "blpe.command.player_only");
        }
        return player;
    }

    @Nullable
    private static EntityPlayerMP findTarget(ICommandSender sender, MinecraftServer server, String name) {
        EntityPlayerMP target = CommandHelper.findOnlinePlayer(server, name);
        if (target == null) {
            CommandHelper.sendError(sender, "blpe.player.not_found", name);
        }
        return target;
    }

    public static class TpaCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "tpa";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.tpa.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            EntityPlayerMP player = requirePlayer(sender);
            if (player == null) return;
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;
            if (args.length != 1) {
                CommandHelper.sendError(sender, getUsage(sender));
                return;
            }
            EntityPlayerMP target = findTarget(sender, server, args[0]);
            if (target == null) return;
            manager.sendTpaRequest(player, target, false);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1 && sender instanceof EntityPlayerMP) {
                return CommandBase.getListOfStringsMatchingLastWord(args,
                        CommandHelper.onlinePlayerNames(server, ((EntityPlayerMP) sender).getUniqueID()));
            }
            return Collections.emptyList();
        }
    }

    public static class TpaHereCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "tpahere";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.tpahere.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            EntityPlayerMP player = requirePlayer(sender);
            if (player == null) return;
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;
            if (args.length != 1) {
                CommandHelper.sendError(sender, getUsage(sender));
                return;
            }
            EntityPlayerMP target = findTarget(sender, server, args[0]);
            if (target == null) return;
            manager.sendTpaRequest(player, target, true);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1 && sender instanceof EntityPlayerMP) {
                return CommandBase.getListOfStringsMatchingLastWord(args,
                        CommandHelper.onlinePlayerNames(server, ((EntityPlayerMP) sender).getUniqueID()));
            }
            return Collections.emptyList();
        }
    }

    public static class TpaAcceptCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "tpaccept";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.tpaccept.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            EntityPlayerMP player = requirePlayer(sender);
            if (player == null) return;
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;
            if (args.length > 1) {
                CommandHelper.sendError(sender, getUsage(sender));
                return;
            }
            manager.acceptTpaRequest(player, args.length == 1 ? args[0] : null);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1 && sender instanceof EntityPlayerMP && TeleportManager.get() != null) {
                return CommandBase.getListOfStringsMatchingLastWord(args,
                        TeleportManager.get().getIncomingRequestSenderNames((EntityPlayerMP) sender));
            }
            return Collections.emptyList();
        }
    }

    public static class TpaDenyCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "tpdeny";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.tpdeny.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            EntityPlayerMP player = requirePlayer(sender);
            if (player == null) return;
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;
            if (args.length > 1) {
                CommandHelper.sendError(sender, getUsage(sender));
                return;
            }
            manager.denyTpaRequest(player, args.length == 1 ? args[0] : null);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1 && sender instanceof EntityPlayerMP && TeleportManager.get() != null) {
                return CommandBase.getListOfStringsMatchingLastWord(args,
                        TeleportManager.get().getIncomingRequestSenderNames((EntityPlayerMP) sender));
            }
            return Collections.emptyList();
        }
    }

    public static class TpaCancelCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "tpcancel";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.tpcancel.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            EntityPlayerMP player = requirePlayer(sender);
            if (player == null) return;
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;
            if (args.length > 1) {
                CommandHelper.sendError(sender, getUsage(sender));
                return;
            }
            manager.cancelTpaRequest(player, args.length == 1 ? args[0] : null);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1 && sender instanceof EntityPlayerMP && TeleportManager.get() != null) {
                return CommandBase.getListOfStringsMatchingLastWord(args,
                        TeleportManager.get().getOutgoingRequestTargetNames((EntityPlayerMP) sender));
            }
            return Collections.emptyList();
        }
    }

    public static class PtpCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "ptp";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.ptp.usage";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            EntityPlayerMP player = requirePlayer(sender);
            if (player == null) return;
            TeleportManager manager = CommandHelper.managerOrError(sender);
            if (manager == null) return;
            if (args.length != 1) {
                CommandHelper.sendError(sender, getUsage(sender));
                return;
            }
            EntityPlayerMP target = findTarget(sender, server, args[0]);
            if (target == null) return;
            if (player.getUniqueID().equals(target.getUniqueID())) {
                CommandHelper.sendError(sender, "blpe.ptp.self");
                return;
            }
            Party party = PartyQueryUtil.getParty(player.getUniqueID());
            if (party == null) {
                CommandHelper.sendError(sender, "blpe.ptp.not_in_party");
                return;
            }
            if (!party.isMember(target.getUniqueID())) {
                CommandHelper.sendError(sender, "blpe.ptp.not_party_member", target.getName());
                return;
            }
            TeleportPoint destination = TeleportPoint.fromPlayer(target);
            final String playerName = player.getName();
            final EntityPlayerMP targetPlayer = target;
            manager.startTeleport(player, destination, TeleportType.PARTY_TELEPORT, () -> {
                CommandHelper.sendSuccess(player, "blpe.ptp.teleported", targetPlayer.getName());
                CommandHelper.sendInfo(targetPlayer, "blpe.ptp.arrived", playerName);
            });
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length != 1 || !(sender instanceof EntityPlayerMP)) {
                return Collections.emptyList();
            }
            EntityPlayerMP player = (EntityPlayerMP) sender;
            Party party = PartyQueryUtil.getParty(player.getUniqueID());
            if (party == null) {
                return Collections.emptyList();
            }
            List<String> members = new ArrayList<>();
            for (EntityPlayerMP online : server.getPlayerList().getPlayers()) {
                if (!online.getUniqueID().equals(player.getUniqueID()) && party.isMember(online.getUniqueID())) {
                    members.add(online.getName());
                }
            }
            return CommandBase.getListOfStringsMatchingLastWord(args, members);
        }
    }
}
