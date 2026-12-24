package com.github.gtexpert.blpe.common;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.server.permission.DefaultPermissionLevel;
import net.minecraftforge.server.permission.PermissionAPI;

import com.github.gtexpert.blpe.Tags;

/**
 * Forge permission nodes used by BLPE.
 * <p>
 * Nodes are registered with {@link DefaultPermissionLevel#OP}. Server owners can
 * grant them to non-op players using any Forge PermissionAPI-compatible
 * permission plugin.
 */
public final class Permissions {

    /** Access to admin commands: /setwarp, /delwarp, /tpl. Default: OP. */
    public static final String COMMAND_ADMIN = Tags.MODID + ".command.admin";

    /** Bypass the per-type cross-dimension restriction. Default: OP. */
    public static final String CROSS_DIM = Tags.MODID + ".teleport.cross_dim";

    /** Skip teleport warmup timers. Default: OP. */
    public static final String BYPASS_WARMUP = Tags.MODID + ".teleport.bypass_warmup";

    /** Skip teleport cooldowns. Default: OP. */
    public static final String BYPASS_COOLDOWN = Tags.MODID + ".teleport.bypass_cooldown";

    private Permissions() {}

    /** Must be called after Pre-Init (done in {@link com.github.gtexpert.blpe.core.CoreModule#init}). */
    public static void registerNodes() {
        PermissionAPI.registerNode(COMMAND_ADMIN, DefaultPermissionLevel.OP,
                "Allows use of BLPE admin commands (/setwarp, /delwarp, /tpl)");
        PermissionAPI.registerNode(CROSS_DIM, DefaultPermissionLevel.OP,
                "Allows cross-dimension teleportation even when a teleport type disallows it");
        PermissionAPI.registerNode(BYPASS_WARMUP, DefaultPermissionLevel.OP,
                "Skips BLPE teleport warmup timers");
        PermissionAPI.registerNode(BYPASS_COOLDOWN, DefaultPermissionLevel.OP,
                "Skips BLPE teleport cooldowns");
    }

    public static boolean hasPermission(EntityPlayer player, String node) {
        return player != null && PermissionAPI.hasPermission(player, node);
    }

    /**
     * Admin permission check that also works for non-player senders (console, command blocks).
     */
    public static boolean hasAdminPermission(ICommandSender sender) {
        if (sender instanceof EntityPlayer) {
            return PermissionAPI.hasPermission((EntityPlayer) sender, COMMAND_ADMIN);
        }
        return sender != null && sender.canUseCommand(2, Tags.MODID);
    }
}
