package com.github.gtexpert.blpe.core;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;

import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import com.github.gtexpert.blpc.api.modules.IModule;
import com.github.gtexpert.blpc.api.modules.TModule;
import com.github.gtexpert.blpe.Tags;
import com.github.gtexpert.blpe.common.ModLog;
import com.github.gtexpert.blpe.common.Permissions;
import com.github.gtexpert.blpe.common.command.HomeCommands;
import com.github.gtexpert.blpe.common.command.PartyHomeCommands;
import com.github.gtexpert.blpe.common.command.TeleportCommands;
import com.github.gtexpert.blpe.common.command.TpaCommands;
import com.github.gtexpert.blpe.common.command.WarpCommands;
import com.github.gtexpert.blpe.module.Modules;
import com.github.gtexpert.blpe.teleport.TeleportManager;

/**
 * Core module of BLPE — always loaded, runs first.
 * <p>
 * Registers permission nodes during init, then registers all commands and
 * starts the teleport manager on server start. The teleport manager persists
 * homes, warps, party homes and back history in a {@code WorldSavedData}.
 */
@TModule(
         moduleID = Modules.MODULE_CORE,
         containerID = Tags.MODID,
         name = "BLPE Core",
         description = "Core module: teleport commands, homes, warps, party homes and teleport persistence",
         coreModule = true)
public class CoreModule implements IModule {

    @Override
    public @NotNull Logger getLogger() {
        return ModLog.ROOT;
    }

    @Override
    public Set<ResourceLocation> getDependencyUids() {
        return Collections.emptySet();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        Permissions.registerNodes();
        ModLog.ROOT.info("BLPE core module initialized");
    }

    @Override
    public void serverStarting(FMLServerStartingEvent event) {
        TeleportManager.start(event.getServer());

        // Personal homes
        event.registerServerCommand(new HomeCommands.HomeCommand());
        event.registerServerCommand(new HomeCommands.SetHomeCommand());
        event.registerServerCommand(new HomeCommands.DelHomeCommand());
        event.registerServerCommand(new HomeCommands.HomesCommand());

        // Party homes
        event.registerServerCommand(new PartyHomeCommands.PartyHomeCommand());
        event.registerServerCommand(new PartyHomeCommands.PartySetHomeCommand());
        event.registerServerCommand(new PartyHomeCommands.PartyDelHomeCommand());
        event.registerServerCommand(new PartyHomeCommands.PartyHomesCommand());

        // Warps
        event.registerServerCommand(new WarpCommands.WarpCommand());
        event.registerServerCommand(new WarpCommands.SetWarpCommand());
        event.registerServerCommand(new WarpCommands.DelWarpCommand());
        event.registerServerCommand(new WarpCommands.WarpsCommand());

        // Misc teleport
        event.registerServerCommand(new TeleportCommands.SpawnCommand());
        event.registerServerCommand(new TeleportCommands.BackCommand());
        event.registerServerCommand(new TeleportCommands.RtpCommand());
        event.registerServerCommand(new TeleportCommands.TplCommand());

        // Player-to-player and party teleport
        event.registerServerCommand(new TpaCommands.TpaCommand());
        event.registerServerCommand(new TpaCommands.TpaHereCommand());
        event.registerServerCommand(new TpaCommands.TpaAcceptCommand());
        event.registerServerCommand(new TpaCommands.TpaDenyCommand());
        event.registerServerCommand(new TpaCommands.TpaCancelCommand());
        event.registerServerCommand(new TpaCommands.PtpCommand());

        ModLog.ROOT.info("BLPE commands and teleport manager started");
    }

    @Override
    public void serverStopping(FMLServerStoppingEvent event) {
        TeleportManager.stop();
        ModLog.ROOT.info("BLPE core shutting down");
    }

    @Override
    public void registerPackets() {}

    @Override
    public @NotNull List<Class<?>> getEventBusSubscribers() {
        return Collections.emptyList();
    }
}
