package com.github.gtexpert.blpe.common.command;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

abstract class PlayerCommand extends CommandBase {

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        // Vanilla still rejects non-OP players for these commands at level 0.
        return sender instanceof EntityPlayerMP || super.checkPermission(server, sender);
    }
}
