package com.github.gtexpert.blpe.teleport;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import com.github.gtexpert.blpe.common.ModLog;

/**
 * Overworld {@link WorldSavedData} holding all BLPE persistent teleport state:
 * per-player homes/back history/last teleport times, global warps, and shared
 * party homes keyed by party UUID.
 */
public class TeleportData extends WorldSavedData {

    public static final String DATA_NAME = "blpe_teleport_data";

    private final Map<UUID, PlayerTeleportData> players = new LinkedHashMap<>();
    private final TreeMap<String, TeleportPoint> warps = new TreeMap<>();
    private final Map<UUID, TreeMap<String, TeleportPoint>> partyHomes = new LinkedHashMap<>();

    public TeleportData() {
        super(DATA_NAME);
    }

    public TeleportData(String name) {
        super(name);
    }

    // -------------------------------------------------------------------------
    // Player data
    // -------------------------------------------------------------------------

    public synchronized PlayerTeleportData getPlayerData(UUID playerId, boolean create) {
        if (playerId == null) return new PlayerTeleportData();
        PlayerTeleportData data = players.get(playerId);
        if (data == null && create) {
            data = new PlayerTeleportData();
            players.put(playerId, data);
        }
        return data != null ? data : new PlayerTeleportData();
    }

    // -------------------------------------------------------------------------
    // Global warps
    // -------------------------------------------------------------------------

    public synchronized Map<String, TeleportPoint> getWarps() {
        return Collections.unmodifiableMap(new TreeMap<>(warps));
    }

    @Nullable
    public synchronized TeleportPoint getWarp(String name) {
        return name == null ? null : warps.get(name);
    }

    public synchronized void setWarp(String name, TeleportPoint point) {
        if (name != null && point != null) {
            warps.put(name, point);
            markDirty();
        }
    }

    public synchronized boolean removeWarp(String name) {
        if (name == null) return false;
        boolean removed = warps.remove(name) != null;
        if (removed) markDirty();
        return removed;
    }

    // -------------------------------------------------------------------------
    // Party homes
    // -------------------------------------------------------------------------

    public synchronized Map<String, TeleportPoint> getPartyHomes(UUID partyId) {
        if (partyId == null) return Collections.emptyMap();
        TreeMap<String, TeleportPoint> homes = partyHomes.get(partyId);
        return homes == null ? Collections.emptyMap() : Collections.unmodifiableMap(new TreeMap<>(homes));
    }

    @Nullable
    public synchronized TeleportPoint getPartyHome(UUID partyId, String name) {
        if (partyId == null || name == null) return null;
        TreeMap<String, TeleportPoint> homes = partyHomes.get(partyId);
        return homes == null ? null : homes.get(name);
    }

    public synchronized void setPartyHome(UUID partyId, String name, TeleportPoint point) {
        if (partyId == null || name == null || point == null) return;
        partyHomes.computeIfAbsent(partyId, id -> new TreeMap<>()).put(name, point);
        markDirty();
    }

    public synchronized boolean removePartyHome(UUID partyId, String name) {
        if (partyId == null || name == null) return false;
        TreeMap<String, TeleportPoint> homes = partyHomes.get(partyId);
        if (homes == null) return false;
        boolean removed = homes.remove(name) != null;
        if (removed) {
            if (homes.isEmpty()) partyHomes.remove(partyId);
            markDirty();
        }
        return removed;
    }

    public synchronized boolean removePartyHomes(UUID partyId) {
        if (partyId == null) return false;
        boolean removed = partyHomes.remove(partyId) != null;
        if (removed) markDirty();
        return removed;
    }

    // -------------------------------------------------------------------------
    // Persistence
    // -------------------------------------------------------------------------

    @Override
    public synchronized void readFromNBT(NBTTagCompound compound) {
        players.clear();
        warps.clear();
        partyHomes.clear();
        if (compound == null) return;

        NBTTagList playerList = compound.getTagList("Players", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < playerList.tagCount(); i++) {
            NBTTagCompound entry = playerList.getCompoundTagAt(i);
            try {
                UUID playerId = UUID.fromString(entry.getString("UUID"));
                PlayerTeleportData data = new PlayerTeleportData();
                data.readFromNBT(entry.getCompoundTag("Data"));
                players.put(playerId, data);
            } catch (IllegalArgumentException e) {
                ModLog.DATA.warn("Skipping player teleport data with invalid UUID", e);
            }
        }

        NBTTagList warpList = compound.getTagList("Warps", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < warpList.tagCount(); i++) {
            NBTTagCompound entry = warpList.getCompoundTagAt(i);
            String name = entry.getString("Name");
            TeleportPoint point = TeleportPoint.readFromNBT(entry.getCompoundTag("Point"));
            if (name != null && !name.isEmpty() && point != null) {
                warps.put(name, point);
            }
        }

        NBTTagList partyList = compound.getTagList("PartyHomes", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < partyList.tagCount(); i++) {
            NBTTagCompound entry = partyList.getCompoundTagAt(i);
            try {
                UUID partyId = UUID.fromString(entry.getString("Party"));
                TreeMap<String, TeleportPoint> homes = new TreeMap<>();
                NBTTagList homeList = entry.getTagList("Homes", Constants.NBT.TAG_COMPOUND);
                for (int j = 0; j < homeList.tagCount(); j++) {
                    NBTTagCompound homeTag = homeList.getCompoundTagAt(j);
                    String name = homeTag.getString("Name");
                    TeleportPoint point = TeleportPoint.readFromNBT(homeTag.getCompoundTag("Point"));
                    if (name != null && !name.isEmpty() && point != null) {
                        homes.put(name, point);
                    }
                }
                if (!homes.isEmpty()) {
                    partyHomes.put(partyId, homes);
                }
            } catch (IllegalArgumentException e) {
                ModLog.DATA.warn("Skipping party home data with invalid party UUID", e);
            }
        }
    }

    @Override
    public synchronized NBTTagCompound writeToNBT(NBTTagCompound compound) {
        NBTTagList playerList = new NBTTagList();
        for (Map.Entry<UUID, PlayerTeleportData> entry : players.entrySet()) {
            NBTTagCompound playerTag = new NBTTagCompound();
            playerTag.setString("UUID", entry.getKey().toString());
            playerTag.setTag("Data", entry.getValue().writeToNBT());
            playerList.appendTag(playerTag);
        }
        compound.setTag("Players", playerList);

        NBTTagList warpList = new NBTTagList();
        for (Map.Entry<String, TeleportPoint> entry : warps.entrySet()) {
            NBTTagCompound warpTag = new NBTTagCompound();
            warpTag.setString("Name", entry.getKey());
            warpTag.setTag("Point", entry.getValue().writeToNBT());
            warpList.appendTag(warpTag);
        }
        compound.setTag("Warps", warpList);

        NBTTagList partyList = new NBTTagList();
        for (Map.Entry<UUID, TreeMap<String, TeleportPoint>> entry : partyHomes.entrySet()) {
            NBTTagCompound partyTag = new NBTTagCompound();
            partyTag.setString("Party", entry.getKey().toString());
            NBTTagList homeList = new NBTTagList();
            for (Map.Entry<String, TeleportPoint> home : entry.getValue().entrySet()) {
                NBTTagCompound homeTag = new NBTTagCompound();
                homeTag.setString("Name", home.getKey());
                homeTag.setTag("Point", home.getValue().writeToNBT());
                homeList.appendTag(homeTag);
            }
            partyTag.setTag("Homes", homeList);
            partyList.appendTag(partyTag);
        }
        compound.setTag("PartyHomes", partyList);

        return compound;
    }

    /**
     * Loads (or creates and registers) the singleton data instance for the
     * server's overworld.
     */
    @Nullable
    public static TeleportData get(MinecraftServer server) {
        if (server == null) return null;
        World overworld = server.getWorld(0);
        if (overworld == null) return null;
        WorldSavedData data = overworld.loadData(TeleportData.class, DATA_NAME);
        if (data instanceof TeleportData) {
            return (TeleportData) data;
        }
        TeleportData created = new TeleportData();
        overworld.setData(DATA_NAME, created);
        return created;
    }
}
