package com.github.gtexpert.blpe.teleport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

class TeleportDataTest {

    private static final UUID PLAYER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PARTY_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    void teleportPointRoundTripsAndValidatesCoordinates() {
        TeleportPoint point = new TeleportPoint(0, 12.5D, 64.0D, -3.25D, 90.0F, 10.0F);
        assertTrue(point.isValid());

        TeleportPoint read = TeleportPoint.readFromNBT(point.writeToNBT());
        assertEquals(point, read);
        assertEquals(0, read.getDimension());
        assertEquals(12.5D, read.getX());
        assertEquals(64.0D, read.getY());
        assertEquals(-3.25D, read.getZ());
        assertEquals(90.0F, read.getYaw());
        assertEquals(10.0F, read.getPitch());

        assertFalse(new TeleportPoint(0, 30_000_001.0D, 64.0D, 0.0D, 0.0F, 0.0F).isValid());
        assertFalse(new TeleportPoint(0, Double.NaN, 64.0D, 0.0D, 0.0F, 0.0F).isValid());
        assertNull(TeleportPoint.readFromNBT(new TeleportPoint(0, 30_000_001.0D, 64.0D, 0.0D, 0.0F, 0.0F)
                .writeToNBT()));
    }

    @Test
    void playerDataRoundTripsHomesBackHistoryAndCooldowns() {
        PlayerTeleportData data = new PlayerTeleportData();
        TeleportPoint home = new TeleportPoint(0, 1.5D, 70.0D, 2.5D, 0.0F, 0.0F);
        TeleportPoint firstBack = new TeleportPoint(0, 10.5D, 71.0D, 10.5D, 0.0F, 0.0F);
        TeleportPoint secondBack = new TeleportPoint(-1, 20.5D, 80.0D, 20.5D, 0.0F, 0.0F);
        TeleportPoint thirdBack = new TeleportPoint(0, 30.5D, 90.0D, 30.5D, 0.0F, 0.0F);

        data.setHome("home", home);
        data.setHome("farm", new TeleportPoint(0, 100.0D, 64.0D, 100.0D, 0.0F, 0.0F));
        assertTrue(data.removeHome("farm"));
        assertFalse(data.removeHome("missing"));

        data.pushBack(firstBack, 2);
        data.pushBack(secondBack, 2);
        data.pushBack(thirdBack, 2);
        assertEquals(2, data.getBackHistorySize());
        assertEquals(thirdBack, data.peekBack());
        assertTrue(data.consumeBack(thirdBack));
        assertEquals(secondBack, data.peekBack());
        assertEquals(1, data.getBackHistorySize());

        data.setLastTeleport(TeleportType.HOME, 123456789L);

        PlayerTeleportData loaded = new PlayerTeleportData();
        loaded.readFromNBT(data.writeToNBT());
        assertEquals(home, loaded.getHome("home"));
        assertNull(loaded.getHome("farm"));
        assertEquals(1, loaded.getBackHistorySize());
        assertEquals(secondBack, loaded.peekBack());
        assertEquals(123456789L, loaded.getLastTeleport(TeleportType.HOME));
        assertEquals(0L, loaded.getLastTeleport(TeleportType.WARP));
    }

    @Test
    void worldDataPersistsWarpsPartyHomesAndPlayerData() {
        TeleportData data = new TeleportData();
        TeleportPoint warp = new TeleportPoint(0, 50.5D, 65.0D, 60.5D, 180.0F, 0.0F);
        TeleportPoint partyHome = new TeleportPoint(-1, -100.5D, 70.0D, 200.5D, 45.0F, 15.0F);
        TeleportPoint personalHome = new TeleportPoint(0, 3.5D, 64.0D, 4.5D, 0.0F, 0.0F);

        data.setWarp("spawn", warp);
        data.setPartyHome(PARTY_ID, "base", partyHome);
        data.setPartyHome(PARTY_ID, "outpost", partyHome);
        data.getPlayerData(PLAYER_ID, true).setHome("home", personalHome);

        NBTTagCompound written = data.writeToNBT(new NBTTagCompound());
        TeleportData loaded = new TeleportData();
        loaded.readFromNBT(written);

        assertEquals(warp, loaded.getWarp("spawn"));
        assertEquals(partyHome, loaded.getPartyHome(PARTY_ID, "base"));
        assertEquals(partyHome, loaded.getPartyHome(PARTY_ID, "outpost"));
        assertEquals(personalHome, loaded.getPlayerData(PLAYER_ID, false).getHome("home"));
        assertNotNull(loaded.getPartyHomes(PARTY_ID).get("base"));

        assertTrue(loaded.removeWarp("spawn"));
        assertFalse(loaded.removeWarp("spawn"));
        assertTrue(loaded.removePartyHome(PARTY_ID, "base"));
        assertFalse(loaded.removePartyHome(PARTY_ID, "base"));
        assertEquals(1, loaded.getPartyHomes(PARTY_ID).size());
        assertTrue(loaded.removePartyHomes(PARTY_ID));
        assertFalse(loaded.removePartyHomes(PARTY_ID));
        assertEquals(0, loaded.getPartyHomes(PARTY_ID).size());
    }
}
