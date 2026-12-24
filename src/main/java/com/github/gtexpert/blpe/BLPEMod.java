package com.github.gtexpert.blpe;

import net.minecraftforge.fml.common.Mod;

/**
 * Forge entry point for Better Link Party Essentials (BLPE).
 * <p>
 * BLPE is a standalone addon for BetterLinkPartyClaim (BLPC). It uses BLPC's
 * public module manager and party API and adds personal/party homes, warps,
 * spawn/back/random teleport, player-to-player requests and an admin teleport
 * command on top of them.
 * <p>
 * BLPC's module manager scans the Forge ASM data table at construction and
 * discovers BLPE's {@code @ModuleContainer} and {@code @TModule} classes along
 * with its own, so this class does not need to register or drive the module
 * lifecycle itself.
 */
@Mod(modid = Tags.MODID,
     version = Tags.VERSION,
     name = Tags.MODNAME,
     acceptedMinecraftVersions = "[1.12.2]",
     dependencies = "required-after:blpc@[0.19.0-beta,);required-after:modularui;")
public class BLPEMod {

    public static BLPEMod INSTANCE;

    public BLPEMod() {
        INSTANCE = this;
    }
}
