package com.github.gtexpert.blpe.common;

import java.util.Locale;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import com.github.gtexpert.blpc.api.party.PartyRole;
import com.github.gtexpert.blpe.Tags;

/**
 * Configuration for Better Link Party Essentials.
 * <p>
 * Values are synchronized immediately when changed through the in-game config
 * GUI, and are read by {@link com.github.gtexpert.blpe.teleport.TeleportType}
 * at command/teleport time so edits take effect without a restart.
 */
@Config(modid = Tags.MODID, name = Tags.MODID + "/" + Tags.MODID)
public final class ModConfig {

    @Config.LangKey("config.blpe.general")
    public static final General general = new General();

    @Config.LangKey("config.blpe.teleport")
    public static final Teleport teleport = new Teleport();

    @Config.LangKey("config.blpe.rtp")
    public static final Rtp rtp = new Rtp();

    private ModConfig() {}

    public static class General {

        @Config.Name("Max Homes")
        @Config.Comment("Maximum number of personal homes per player. Set to 0 to disable personal homes.")
        @Config.RangeInt(min = 0, max = 1000)
        public int maxHomes = 3;

        @Config.Name("Max Party Homes")
        @Config.Comment("Maximum number of shared homes per party. Set to 0 to disable party homes.")
        @Config.RangeInt(min = 0, max = 1000)
        public int maxPartyHomes = 5;

        @Config.Name("Party Home Edit Role")
        @Config.Comment("Minimum party role allowed to set or delete shared party homes: MEMBER, ADMIN or OWNER.")
        public String partyHomeEditRole = "ADMIN";

        @Config.Name("TPA Request Timeout Seconds")
        @Config.Comment("How long a /tpa or /tpahere request stays valid, in seconds.")
        @Config.RangeInt(min = 5, max = 600)
        public int tpaRequestTimeoutSeconds = 60;

        @Config.Name("Max Back History")
        @Config.Comment("Maximum number of recent teleport/death locations kept per player for /back.")
        @Config.RangeInt(min = 1, max = 100)
        public int maxBackHistory = 16;

        @Config.Name("Spawn Dimension")
        @Config.Comment("Dimension used by /spawn. Must be loaded on the server (0 = Overworld).")
        @Config.RangeInt(min = -100, max = 10000)
        public int spawnDimension = 0;
    }

    public static class Teleport {

        @Config.Name("Home")
        public TeleportSettings home = new TeleportSettings(true, 3, 30, true);

        @Config.Name("Party Home")
        public TeleportSettings partyHome = new TeleportSettings(true, 3, 30, true);

        @Config.Name("Warp")
        public TeleportSettings warp = new TeleportSettings(true, 3, 30, true);

        @Config.Name("Spawn")
        public TeleportSettings spawn = new TeleportSettings(true, 3, 60, true);

        @Config.Name("Back")
        public TeleportSettings back = new TeleportSettings(true, 3, 60, true);

        @Config.Name("TPA")
        public TeleportSettings tpa = new TeleportSettings(true, 3, 30, true);

        @Config.Name("Party Teleport")
        public TeleportSettings partyTeleport = new TeleportSettings(true, 3, 30, true);

        @Config.Name("RTP")
        public TeleportSettings rtp = new TeleportSettings(true, 3, 300, true);

        @Config.Name("Admin Teleport")
        public TeleportSettings admin = new TeleportSettings(true, 0, 0, true);
    }

    public static class TeleportSettings {

        @Config.Name("Enabled")
        @Config.Comment("Whether this teleport type is enabled.")
        public boolean enabled = true;

        @Config.Name("Warmup Seconds")
        @Config.Comment("Seconds the player must stand still before teleporting. 0 = instant.")
        @Config.RangeInt(min = 0, max = 3600)
        public int warmupSeconds = 3;

        @Config.Name("Cooldown Seconds")
        @Config.Comment("Seconds before the same player can use this teleport type again. 0 = no cooldown.")
        @Config.RangeInt(min = 0, max = 86400)
        public int cooldownSeconds = 30;

        @Config.Name("Allow Cross-Dimension")
        @Config.Comment("Whether this teleport type can move players between dimensions. OP bypass: blpe.teleport.cross_dim")
        public boolean allowCrossDimension = true;

        public TeleportSettings() {}

        public TeleportSettings(boolean enabled, int warmupSeconds, int cooldownSeconds, boolean allowCrossDimension) {
            this.enabled = enabled;
            this.warmupSeconds = warmupSeconds;
            this.cooldownSeconds = cooldownSeconds;
            this.allowCrossDimension = allowCrossDimension;
        }
    }

    public static class Rtp {

        @Config.Name("Dimension")
        @Config.Comment("Dimension used by /rtp. Set to -1 to use the player's current dimension.")
        @Config.RangeInt(min = -100, max = 10000)
        public int dimension = 0;

        @Config.Name("Minimum Distance")
        @Config.Comment("Minimum random distance from the world spawn.")
        @Config.RangeInt(min = 0, max = 30000000)
        public int minDistance = 100;

        @Config.Name("Maximum Distance")
        @Config.Comment("Maximum random distance from the world spawn.")
        @Config.RangeInt(min = 1, max = 30000000)
        public int maxDistance = 5000;

        @Config.Name("Max Tries")
        @Config.Comment("Maximum random columns to try before /rtp gives up.")
        @Config.RangeInt(min = 1, max = 256)
        public int maxTries = 20;

        @Config.Name("Avoid Water Biomes")
        @Config.Comment("Skip ocean, river, beach and swamp biomes when choosing a random destination.")
        public boolean avoidWaterBiomes = true;

        @Config.Name("Avoid Claimed Chunks")
        @Config.Comment("Skip chunks claimed by BLPC players or parties when choosing a random destination.")
        public boolean avoidClaimedChunks = true;
    }

    /**
     * Parses the configured party-home edit role, falling back to ADMIN for invalid values.
     */
    public static PartyRole getPartyHomeEditRole() {
        String configured = general.partyHomeEditRole;
        if (configured == null) return PartyRole.ADMIN;
        try {
            return PartyRole.valueOf(configured.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return PartyRole.ADMIN;
        }
    }

    // Sync config values immediately when changed via the in-game settings GUI.
    @Mod.EventBusSubscriber(modid = Tags.MODID)
    private static class EventHandler {

        @SubscribeEvent
        public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (event.getModID().equals(Tags.MODID)) {
                ConfigManager.sync(Tags.MODID, Config.Type.INSTANCE);
            }
        }
    }
}
