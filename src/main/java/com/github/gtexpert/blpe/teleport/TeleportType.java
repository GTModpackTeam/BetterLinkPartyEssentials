package com.github.gtexpert.blpe.teleport;

import com.github.gtexpert.blpe.common.ModConfig;

/**
 * Teleport categories with independent enabled/warmup/cooldown/cross-dimension settings.
 */
public enum TeleportType {

    HOME("home"),
    PARTY_HOME("party_home"),
    WARP("warp"),
    SPAWN("spawn"),
    BACK("back"),
    TPA("tpa"),
    PARTY_TELEPORT("party_teleport"),
    RTP("rtp"),
    ADMIN("admin");

    private final String configKey;

    TeleportType(String configKey) {
        this.configKey = configKey;
    }

    public String getConfigKey() {
        return configKey;
    }

    public ModConfig.TeleportSettings getSettings() {
        switch (this) {
            case HOME:
                return ModConfig.teleport.home;
            case PARTY_HOME:
                return ModConfig.teleport.partyHome;
            case WARP:
                return ModConfig.teleport.warp;
            case SPAWN:
                return ModConfig.teleport.spawn;
            case BACK:
                return ModConfig.teleport.back;
            case TPA:
                return ModConfig.teleport.tpa;
            case PARTY_TELEPORT:
                return ModConfig.teleport.partyTeleport;
            case RTP:
                return ModConfig.teleport.rtp;
            case ADMIN:
                return ModConfig.teleport.admin;
            default:
                return ModConfig.teleport.home;
        }
    }

    public boolean isEnabled() {
        return getSettings().enabled;
    }

    public int getWarmupSeconds() {
        return Math.max(0, getSettings().warmupSeconds);
    }

    public int getCooldownSeconds() {
        return Math.max(0, getSettings().cooldownSeconds);
    }

    public boolean allowsCrossDimension() {
        return getSettings().allowCrossDimension;
    }

    /** Translation key for the teleport type name, e.g. {@code blpe.teleport.type.home}. */
    public String getTranslationKey() {
        return "blpe.teleport.type." + configKey;
    }
}
