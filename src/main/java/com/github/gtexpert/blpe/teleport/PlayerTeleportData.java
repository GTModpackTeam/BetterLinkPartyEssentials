package com.github.gtexpert.blpe.teleport;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;
import java.util.TreeMap;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import com.github.gtexpert.blpe.common.ModLog;

/**
 * Per-player persistent teleport data: personal homes, back history and last
 * teleport timestamps (used for cooldowns).
 */
public final class PlayerTeleportData {

    private final TreeMap<String, TeleportPoint> homes = new TreeMap<>();
    /** Newest entry first. */
    private final Deque<TeleportPoint> backHistory = new ArrayDeque<>();
    private final EnumMap<TeleportType, Long> lastTeleports = new EnumMap<>(TeleportType.class);

    public Map<String, TeleportPoint> getHomes() {
        return Collections.unmodifiableMap(homes);
    }

    @Nullable
    public TeleportPoint getHome(String name) {
        return homes.get(name);
    }

    public void setHome(String name, TeleportPoint point) {
        if (name != null && point != null) {
            homes.put(name, point);
        }
    }

    public boolean removeHome(String name) {
        return name != null && homes.remove(name) != null;
    }

    @Nullable
    public TeleportPoint peekBack() {
        return backHistory.peekFirst();
    }

    public void pushBack(TeleportPoint point, int maxEntries) {
        if (point == null) return;
        backHistory.addFirst(point);
        int limit = Math.max(1, maxEntries);
        while (backHistory.size() > limit) {
            backHistory.removeLast();
        }
    }

    /** Removes the first back-history entry equal to {@code expected}, if still present. */
    public boolean consumeBack(TeleportPoint expected) {
        if (expected == null) return false;
        for (TeleportPoint point : backHistory) {
            if (point.equals(expected)) {
                backHistory.removeFirstOccurrence(point);
                return true;
            }
        }
        return false;
    }

    public int getBackHistorySize() {
        return backHistory.size();
    }

    public long getLastTeleport(TeleportType type) {
        if (type == null) return 0L;
        return lastTeleports.getOrDefault(type, 0L);
    }

    public void setLastTeleport(TeleportType type, long timestamp) {
        if (type != null) {
            lastTeleports.put(type, timestamp);
        }
    }

    public NBTTagCompound writeToNBT() {
        NBTTagCompound tag = new NBTTagCompound();

        NBTTagList homeList = new NBTTagList();
        for (Map.Entry<String, TeleportPoint> entry : homes.entrySet()) {
            NBTTagCompound homeTag = new NBTTagCompound();
            homeTag.setString("Name", entry.getKey());
            homeTag.setTag("Point", entry.getValue().writeToNBT());
            homeList.appendTag(homeTag);
        }
        tag.setTag("Homes", homeList);

        NBTTagList backList = new NBTTagList();
        for (TeleportPoint point : backHistory) {
            backList.appendTag(point.writeToNBT());
        }
        tag.setTag("BackHistory", backList);

        NBTTagList lastList = new NBTTagList();
        for (Map.Entry<TeleportType, Long> entry : lastTeleports.entrySet()) {
            NBTTagCompound lastTag = new NBTTagCompound();
            lastTag.setString("Type", entry.getKey().name());
            lastTag.setLong("Time", entry.getValue());
            lastList.appendTag(lastTag);
        }
        tag.setTag("LastTeleports", lastList);

        return tag;
    }

    public void readFromNBT(NBTTagCompound tag) {
        homes.clear();
        backHistory.clear();
        lastTeleports.clear();
        if (tag == null) return;

        NBTTagList homeList = tag.getTagList("Homes", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < homeList.tagCount(); i++) {
            NBTTagCompound homeTag = homeList.getCompoundTagAt(i);
            String name = homeTag.getString("Name");
            TeleportPoint point = TeleportPoint.readFromNBT(homeTag.getCompoundTag("Point"));
            if (name != null && !name.isEmpty() && point != null) {
                homes.put(name, point);
            }
        }

        NBTTagList backList = tag.getTagList("BackHistory", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < backList.tagCount(); i++) {
            TeleportPoint point = TeleportPoint.readFromNBT(backList.getCompoundTagAt(i));
            if (point != null) {
                backHistory.addLast(point);
            }
        }

        NBTTagList lastList = tag.getTagList("LastTeleports", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < lastList.tagCount(); i++) {
            NBTTagCompound lastTag = lastList.getCompoundTagAt(i);
            String typeName = lastTag.getString("Type");
            try {
                TeleportType type = TeleportType.valueOf(typeName);
                lastTeleports.put(type, lastTag.getLong("Time"));
            } catch (IllegalArgumentException e) {
                ModLog.DATA.debug("Ignoring unknown teleport type '{}' in player data", typeName);
            }
        }
    }
}
