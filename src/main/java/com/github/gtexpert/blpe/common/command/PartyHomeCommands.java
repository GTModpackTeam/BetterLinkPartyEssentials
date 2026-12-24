package com.github.gtexpert.blpe.common.command;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

import org.jetbrains.annotations.NotNull;

import com.github.gtexpert.blpc.api.party.Party;
import com.github.gtexpert.blpc.api.party.PartyRole;
import com.github.gtexpert.blpc.api.util.PartyQueryUtil;
import com.github.gtexpert.blpe.common.CommandHelper;
import com.github.gtexpert.blpe.common.ModConfig;
import com.github.gtexpert.blpe.teleport.TeleportManager;
import com.github.gtexpert.blpe.teleport.TeleportPoint;
import com.github.gtexpert.blpe.teleport.TeleportType;

/**
 * Shared party home commands: /phome, /psethome, /pdelhome, /phomes.
 * Party homes are keyed by the party UUID and cleaned up when the party disbands.
 */
public final class PartyHomeCommands {

    private PartyHomeCommands() {}

    @Nullable
    private static Party requireParty(ICommandSender sender, EntityPlayerMP player) {
        Party party = PartyQueryUtil.getParty(player.getUniqueID());
        if (party == null) {
            CommandHelper.sendError(sender, "blpe.partyhome.not_in_party");
        }
        return party;
    }

    private static boolean canEdit(ICommandSender sender, EntityPlayerMP player, Party party) {
        PartyRole current = party.getRole(player.getUniqueID());
        PartyRole required = ModConfig.getPartyHomeEditRole();
        if (current == null || current.ordinal() < required.ordinal()) {
            CommandHelper.sendError(sender, "blpe.partyhome.no_permission", required.name());
            return false;
        }
        return true;
    }

    private static List<String> partyHomeNames(ICommandSender sender) {
        TeleportManager manager = TeleportManager.get();
        if (manager == null || !(sender instanceof EntityPlayerMP)) return Collections.emptyList();
        Party party = PartyQueryUtil.getParty(((EntityPlayerMP) sender).getUniqueID());
        if (party == null) return Collections.emptyList();
        return new java.util.ArrayList<>(manager.getData().getPartyHomes(party.getPartyId()).keySet());
    }

    public static class PartyHomeCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "phome";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.phome.usage";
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
            Party party = requireParty(sender, player);
            if (party == null) return;
            String name = CommandHelper.normalizeName(args.length > 0 ? args[0] : "home");
            if (name == null) {
                CommandHelper.sendError(sender, "blpe.command.invalid_name");
                return;
            }
            TeleportPoint target = manager.getData().getPartyHome(party.getPartyId(), name);
            if (target == null) {
                CommandHelper.sendError(sender, "blpe.partyhome.not_found", name);
                return;
            }
            final String homeName = name;
            manager.startTeleport(player, target, TeleportType.PARTY_HOME,
                    () -> CommandHelper.sendSuccess(player, "blpe.partyhome.teleported", homeName));
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1) {
                return CommandBase.getListOfStringsMatchingLastWord(args, partyHomeNames(sender));
            }
            return Collections.emptyList();
        }
    }

    public static class PartySetHomeCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "psethome";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.psethome.usage";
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
            Party party = requireParty(sender, player);
            if (party == null) return;
            if (!canEdit(sender, player, party)) return;
            String name = CommandHelper.normalizeName(args.length > 0 ? args[0] : "home");
            if (name == null) {
                CommandHelper.sendError(sender, "blpe.command.invalid_name");
                return;
            }
            int maxHomes = Math.max(0, ModConfig.general.maxPartyHomes);
            if (maxHomes <= 0) {
                CommandHelper.sendError(sender, "blpe.partyhome.disabled");
                return;
            }
            UUID partyId = party.getPartyId();
            if (manager.getData().getPartyHome(partyId, name) == null) {
                Map<String, TeleportPoint> homes = manager.getData().getPartyHomes(partyId);
                if (homes.size() >= maxHomes) {
                    CommandHelper.sendError(sender, "blpe.partyhome.limit", maxHomes);
                    return;
                }
            }
            manager.getData().setPartyHome(partyId, name, TeleportPoint.fromPlayer(player));
            CommandHelper.sendSuccess(sender, "blpe.partyhome.set", name);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1) {
                return CommandBase.getListOfStringsMatchingLastWord(args, partyHomeNames(sender));
            }
            return Collections.emptyList();
        }
    }

    public static class PartyDelHomeCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "pdelhome";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.pdelhome.usage";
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
            Party party = requireParty(sender, player);
            if (party == null) return;
            if (!canEdit(sender, player, party)) return;
            String name = CommandHelper.normalizeName(args.length > 0 ? args[0] : "home");
            if (name == null) {
                CommandHelper.sendError(sender, "blpe.command.invalid_name");
                return;
            }
            if (!manager.getData().removePartyHome(party.getPartyId(), name)) {
                CommandHelper.sendError(sender, "blpe.partyhome.not_found", name);
                return;
            }
            CommandHelper.sendSuccess(sender, "blpe.partyhome.deleted", name);
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                              @Nullable BlockPos targetPos) {
            if (args.length == 1) {
                return CommandBase.getListOfStringsMatchingLastWord(args, partyHomeNames(sender));
            }
            return Collections.emptyList();
        }
    }

    public static class PartyHomesCommand extends CommandBase {

        @Override
        public @NotNull String getName() {
            return "phomes";
        }

        @Override
        public @NotNull String getUsage(ICommandSender sender) {
            return "commands.blpe.phomes.usage";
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
            Party party = requireParty(sender, player);
            if (party == null) return;
            Map<String, TeleportPoint> homes = manager.getData().getPartyHomes(party.getPartyId());
            if (homes.isEmpty()) {
                CommandHelper.sendInfo(sender, "blpe.partyhome.list_empty");
                return;
            }
            CommandHelper.sendInfo(sender, "blpe.partyhome.list_header", party.getName(), homes.size());
            for (String name : homes.keySet()) {
                CommandHelper.sendInfo(sender, "blpe.list.entry", name);
            }
        }
    }
}
