package com.github.gtexpert.blpe.teleport;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import com.github.gtexpert.blpc.api.event.PartyEvent;
import com.github.gtexpert.blpe.common.CommandHelper;
import com.github.gtexpert.blpe.common.ModConfig;
import com.github.gtexpert.blpe.common.ModLog;
import com.github.gtexpert.blpe.common.Permissions;

/**
 * Server-side teleport engine. Handles warmup timers, cooldowns, cross-dimension
 * checks, safe landing resolution, TPA request lifecycle, and party-home cleanup
 * when parties disband/members leave.
 */
public final class TeleportManager {

    private static TeleportManager active;

    private final MinecraftServer server;
    private final TeleportData data;
    private final Map<UUID, PendingTeleport> pending = new HashMap<>();
    /** target UUID -> (sender UUID -> request). */
    private final Map<UUID, Map<UUID, TpaRequest>> incomingTpaRequests = new HashMap<>();

    private TeleportManager(MinecraftServer server, TeleportData data) {
        this.server = server;
        this.data = data;
    }

    @Nullable
    public static TeleportManager get() {
        return active;
    }

    /**
     * Starts (or restarts) the manager for a server and loads persisted data.
     */
    public static void start(MinecraftServer server) {
        if (active != null) {
            stop();
        }
        TeleportData data = TeleportData.get(server);
        if (data == null) {
            ModLog.TELEPORT.warn("Could not load teleport data (overworld unavailable); teleport features disabled");
            return;
        }
        active = new TeleportManager(server, data);
        MinecraftForge.EVENT_BUS.register(active);
        ModLog.TELEPORT.info("Teleport manager started");
    }

    public static void stop() {
        if (active == null) return;
        MinecraftForge.EVENT_BUS.unregister(active);
        active.data.markDirty();
        active.pending.clear();
        active.incomingTpaRequests.clear();
        active = null;
    }

    public TeleportData getData() {
        return data;
    }

    // -------------------------------------------------------------------------
    // Teleport execution
    // -------------------------------------------------------------------------

    /**
     * Validates cooldown/cross-dimension/world availability and either completes
     * the teleport immediately or schedules a warmup.
     *
     * @return true if the teleport was completed immediately or a warmup was
     *         started; false if it could not be started (error already sent).
     */
    public boolean startTeleport(EntityPlayerMP player, TeleportPoint destination, TeleportType type,
                                 @Nullable Runnable onSuccess) {
        if (player == null || player.world == null || player.isDead || player.isSpectator()) {
            if (player != null) CommandHelper.sendError(player, "blpe.teleport.player_unavailable");
            return false;
        }
        if (destination == null || !destination.isValid()) {
            CommandHelper.sendError(player, "blpe.teleport.invalid");
            return false;
        }
        if (!type.isEnabled()) {
            CommandHelper.sendError(player, "blpe.teleport.disabled",
                    CommandHelper.translate(type.getTranslationKey()));
            return false;
        }
        World targetWorld = server.getWorld(destination.getDimension());
        if (targetWorld == null) {
            CommandHelper.sendError(player, "blpe.teleport.world_missing", destination.getDimension());
            return false;
        }

        PlayerTeleportData playerData = data.getPlayerData(player.getUniqueID(), true);
        long now = System.currentTimeMillis();
        int cooldownSeconds = type.getCooldownSeconds();
        long last = playerData.getLastTeleport(type);
        if (cooldownSeconds > 0 && last > 0L && !Permissions.hasPermission(player, Permissions.BYPASS_COOLDOWN)) {
            long cooldownMs = cooldownSeconds * 1000L;
            long elapsed = now - last;
            if (elapsed < cooldownMs) {
                long remaining = (cooldownMs - elapsed + 999L) / 1000L;
                CommandHelper.sendError(player, "blpe.teleport.cooldown",
                        CommandHelper.translate(type.getTranslationKey()), remaining);
                return false;
            }
        }

        if (player.dimension != destination.getDimension() && !type.allowsCrossDimension() &&
                !Permissions.hasPermission(player, Permissions.CROSS_DIM)) {
            CommandHelper.sendError(player, "blpe.teleport.cross_dimension",
                    CommandHelper.translate(type.getTranslationKey()));
            return false;
        }

        // Replacing an in-progress warmup simply cancels the old pending teleport.
        pending.remove(player.getUniqueID());

        int warmupSeconds = type.getWarmupSeconds();
        if (warmupSeconds <= 0 || Permissions.hasPermission(player, Permissions.BYPASS_WARMUP)) {
            return completeTeleport(player, destination, type, onSuccess);
        }

        PendingTeleport task = new PendingTeleport(player, destination, type, warmupSeconds * 20, onSuccess);
        pending.put(player.getUniqueID(), task);
        CommandHelper.sendActionBar(player, "blpe.teleport.warmup",
                CommandHelper.translate(type.getTranslationKey()), warmupSeconds);
        return true;
    }

    private boolean completeTeleport(EntityPlayerMP player, TeleportPoint destination, TeleportType type,
                                     @Nullable Runnable onSuccess) {
        if (player == null || player.isDead || player.isSpectator()) {
            if (player != null) CommandHelper.sendError(player, "blpe.teleport.player_unavailable");
            return false;
        }
        World world = server.getWorld(destination.getDimension());
        if (world == null) {
            CommandHelper.sendError(player, "blpe.teleport.world_missing", destination.getDimension());
            return false;
        }
        TeleportPoint safe = TeleportSafety.findSafeLanding(world, destination);
        if (safe == null) {
            CommandHelper.sendError(player, "blpe.teleport.unsafe");
            return false;
        }

        TeleportPoint origin = TeleportPoint.fromPlayer(player);
        if (!performTeleport(player, safe)) {
            CommandHelper.sendError(player, "blpe.teleport.failed");
            return false;
        }

        PlayerTeleportData playerData = data.getPlayerData(player.getUniqueID(), true);
        playerData.setLastTeleport(type, System.currentTimeMillis());
        if (type != TeleportType.BACK) {
            playerData.pushBack(origin, ModConfig.general.maxBackHistory);
        }
        data.markDirty();

        if (onSuccess != null) {
            onSuccess.run();
        }
        return true;
    }

    private boolean performTeleport(EntityPlayerMP player, TeleportPoint safe) {
        try {
            if (player.isRiding()) {
                player.dismountRidingEntity();
            }
            ITeleporter teleporter = new PointTeleporter(safe);
            if (player.dimension != safe.getDimension()) {
                player.changeDimension(safe.getDimension(), teleporter);
            } else {
                teleporter.placeEntity(player.world, player, safe.getYaw());
            }
            if (!player.isDead && player.dimension == safe.getDimension()) {
                player.setRotationYawHead(safe.getYaw());
                return true;
            }
            return false;
        } catch (Exception e) {
            ModLog.TELEPORT.error("Failed to teleport player to " + safe, e);
            return false;
        }
    }

    private static final class PointTeleporter implements ITeleporter {

        private final TeleportPoint point;

        private PointTeleporter(TeleportPoint point) {
            this.point = point;
        }

        @Override
        public void placeEntity(World world, Entity entity, float yaw) {
            entity.motionX = 0.0D;
            entity.motionY = 0.0D;
            entity.motionZ = 0.0D;
            entity.fallDistance = 0.0F;
            entity.onGround = true;
            if (entity instanceof EntityPlayerMP) {
                EntityPlayerMP player = (EntityPlayerMP) entity;
                if (player.connection != null) {
                    player.connection.setPlayerLocation(point.getX(), point.getY(), point.getZ(),
                            point.getYaw(), point.getPitch());
                } else {
                    player.setLocationAndAngles(point.getX(), point.getY(), point.getZ(),
                            point.getYaw(), point.getPitch());
                }
                player.setRotationYawHead(point.getYaw());
            } else {
                entity.setLocationAndAngles(point.getX(), point.getY(), point.getZ(),
                        point.getYaw(), point.getPitch());
            }
        }
    }

    // -------------------------------------------------------------------------
    // Back history helpers
    // -------------------------------------------------------------------------

    @Nullable
    public TeleportPoint peekBack(UUID playerId) {
        return data.getPlayerData(playerId, false).peekBack();
    }

    public boolean consumeBack(UUID playerId, TeleportPoint expected) {
        PlayerTeleportData playerData = data.getPlayerData(playerId, true);
        boolean removed = playerData.consumeBack(expected);
        if (removed) {
            data.markDirty();
        }
        return removed;
    }

    // -------------------------------------------------------------------------
    // Event handlers
    // -------------------------------------------------------------------------

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        tickPendingTeleports();
        tickTpaRequests();
    }

    private void tickPendingTeleports() {
        if (pending.isEmpty()) return;
        Iterator<Map.Entry<UUID, PendingTeleport>> iterator = pending.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, PendingTeleport> entry = iterator.next();
            PendingTeleport task = entry.getValue();
            EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(entry.getKey());
            if (player == null) {
                iterator.remove();
                continue;
            }
            if (isWarmupInvalid(player, task)) {
                iterator.remove();
                if (!player.isDead) {
                    CommandHelper.sendError(player, "blpe.teleport.cancelled");
                }
                continue;
            }
            task.remainingTicks--;
            if (task.remainingTicks <= 0) {
                iterator.remove();
                completeTeleport(player, task.destination, task.type, task.onSuccess);
            } else {
                int seconds = (task.remainingTicks + 19) / 20;
                if (seconds != task.lastShownSeconds) {
                    task.lastShownSeconds = seconds;
                    CommandHelper.sendActionBar(player, "blpe.teleport.countdown", seconds);
                }
            }
        }
    }

    private static boolean isWarmupInvalid(EntityPlayerMP player, PendingTeleport task) {
        if (player.isDead || player.isSpectator() || player.dimension != task.startDimension) {
            return true;
        }
        if (player.getHealth() + 0.0001F < task.startHealth) {
            return true;
        }
        double dx = player.posX - task.startX;
        double dy = player.posY - task.startY;
        double dz = player.posZ - task.startZ;
        return dx * dx + dy * dy + dz * dz > 0.0625D;
    }

    private void tickTpaRequests() {
        if (incomingTpaRequests.isEmpty()) return;
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Map<UUID, TpaRequest>>> outer = incomingTpaRequests.entrySet().iterator();
        while (outer.hasNext()) {
            Map.Entry<UUID, Map<UUID, TpaRequest>> targetEntry = outer.next();
            Iterator<Map.Entry<UUID, TpaRequest>> inner = targetEntry.getValue().entrySet().iterator();
            while (inner.hasNext()) {
                TpaRequest request = inner.next().getValue();
                if (request.expiresAt <= now) {
                    inner.remove();
                    EntityPlayerMP sender = server.getPlayerList().getPlayerByUUID(request.senderId);
                    EntityPlayerMP target = server.getPlayerList().getPlayerByUUID(request.targetId);
                    String senderName = sender != null ? sender.getName() :
                            CommandHelper.playerName(server, request.senderId);
                    String targetName = target != null ? target.getName() :
                            CommandHelper.playerName(server, request.targetId);
                    if (sender != null) {
                        CommandHelper.sendInfo(sender, "blpe.tpa.expired_sender", targetName);
                    }
                    if (target != null) {
                        CommandHelper.sendInfo(target, "blpe.tpa.expired_target", senderName);
                    }
                }
            }
            if (targetEntry.getValue().isEmpty()) {
                outer.remove();
            }
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) entity;
        if (player.getServer() != server) return;
        TeleportPoint deathPoint = TeleportPoint.fromPlayer(player);
        if (!deathPoint.isValid()) return;
        PlayerTeleportData playerData = data.getPlayerData(player.getUniqueID(), true);
        playerData.pushBack(deathPoint, ModConfig.general.maxBackHistory);
        data.markDirty();
        // Dying cancels any warmup silently.
        pending.remove(player.getUniqueID());
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        UUID playerId = event.player.getUniqueID();
        pending.remove(playerId);
        incomingTpaRequests.remove(playerId);
        Iterator<Map.Entry<UUID, Map<UUID, TpaRequest>>> iterator = incomingTpaRequests.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Map<UUID, TpaRequest>> entry = iterator.next();
            entry.getValue().values().removeIf(request -> request.senderId.equals(playerId));
            if (entry.getValue().isEmpty()) {
                iterator.remove();
            }
        }
    }

    @SubscribeEvent
    public void onPartyDisbanded(PartyEvent.Post.Disbanded event) {
        boolean removed = data.removePartyHomes(event.getPartyId());
        for (UUID backingId : event.getBackingPartyIds()) {
            removed |= data.removePartyHomes(backingId);
        }
        if (removed) {
            data.markDirty();
            ModLog.TELEPORT.info("Removed party homes for disbanded party {}", event.getPartyName());
        }
        for (UUID memberId : event.getMemberUUIDs()) {
            cancelPartyWarmup(memberId);
        }
    }

    @SubscribeEvent
    public void onPartyMemberLeft(PartyEvent.Post.MemberLeft event) {
        cancelPartyWarmup(event.getMemberUUID());
    }

    private void cancelPartyWarmup(UUID playerId) {
        PendingTeleport task = pending.get(playerId);
        if (task == null) return;
        if (task.type == TeleportType.PARTY_HOME || task.type == TeleportType.PARTY_TELEPORT) {
            pending.remove(playerId);
            EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(playerId);
            if (player != null) {
                CommandHelper.sendError(player, "blpe.teleport.party_cancelled");
            }
        }
    }

    // -------------------------------------------------------------------------
    // TPA request lifecycle
    // -------------------------------------------------------------------------

    public void sendTpaRequest(EntityPlayerMP sender, EntityPlayerMP target, boolean here) {
        if (sender == null || target == null) return;
        if (sender.getUniqueID().equals(target.getUniqueID())) {
            CommandHelper.sendError(sender, "blpe.tpa.self");
            return;
        }
        if (!TeleportType.TPA.isEnabled()) {
            CommandHelper.sendError(sender, "blpe.teleport.disabled",
                    CommandHelper.translate(TeleportType.TPA.getTranslationKey()));
            return;
        }
        long now = System.currentTimeMillis();
        int timeoutSeconds = Math.max(5, ModConfig.general.tpaRequestTimeoutSeconds);
        // A player can have one outgoing request at a time.
        removeOutgoingRequests(sender.getUniqueID());
        TpaRequest request = new TpaRequest(sender.getUniqueID(), target.getUniqueID(), here, now,
                now + timeoutSeconds * 1000L);
        incomingTpaRequests.computeIfAbsent(target.getUniqueID(), id -> new LinkedHashMap<>())
                .put(sender.getUniqueID(), request);
        CommandHelper.sendSuccess(sender, here ? "blpe.tpa.sent_here" : "blpe.tpa.sent", target.getName());
        CommandHelper.sendInfo(target, here ? "blpe.tpa.received_here" : "blpe.tpa.received",
                sender.getName(), timeoutSeconds);
    }

    public void acceptTpaRequest(EntityPlayerMP accepter, @Nullable String senderName) {
        Map<UUID, TpaRequest> requests = incomingTpaRequests.get(accepter.getUniqueID());
        if (requests == null || requests.isEmpty()) {
            CommandHelper.sendError(accepter, "blpe.tpa.no_requests");
            return;
        }
        TpaRequest request = selectRequest(requests, senderName);
        if (request == null) {
            CommandHelper.sendError(accepter, "blpe.tpa.no_request_from", senderName == null ? "?" : senderName);
            return;
        }
        removeRequest(request);
        EntityPlayerMP sender = server.getPlayerList().getPlayerByUUID(request.senderId);
        if (sender == null) {
            CommandHelper.sendError(accepter, "blpe.tpa.sender_offline",
                    senderName != null ? senderName : CommandHelper.playerName(server, request.senderId));
            return;
        }

        EntityPlayerMP traveler = request.here ? accepter : sender;
        EntityPlayerMP destinationPlayer = request.here ? sender : accepter;
        TeleportPoint destination = TeleportPoint.fromPlayer(destinationPlayer);
        final UUID requestSenderId = request.senderId;
        final UUID requestTargetId = request.targetId;
        final boolean here = request.here;
        Runnable onSuccess = () -> {
            EntityPlayerMP reqSender = server.getPlayerList().getPlayerByUUID(requestSenderId);
            EntityPlayerMP reqTarget = server.getPlayerList().getPlayerByUUID(requestTargetId);
            if (here) {
                // TPAHERE: accepter (target) travels to sender.
                if (reqTarget != null) {
                    CommandHelper.sendSuccess(reqTarget, "blpe.tpa.accepted_traveler",
                            reqSender != null ? reqSender.getName() : "?");
                }
                if (reqSender != null) {
                    CommandHelper.sendSuccess(reqSender, "blpe.tpa.accepted_target",
                            reqTarget != null ? reqTarget.getName() : "?");
                }
            } else {
                // TPA: sender travels to accepter (target).
                if (reqSender != null) {
                    CommandHelper.sendSuccess(reqSender, "blpe.tpa.accepted_traveler",
                            reqTarget != null ? reqTarget.getName() : "?");
                }
                if (reqTarget != null) {
                    CommandHelper.sendSuccess(reqTarget, "blpe.tpa.accepted_target",
                            reqSender != null ? reqSender.getName() : "?");
                }
            }
        };

        boolean started = startTeleport(traveler, destination, TeleportType.TPA, onSuccess);
        if (!started) {
            if (request.expiresAt > System.currentTimeMillis()) {
                putRequest(request);
            }
            if (traveler == sender) {
                CommandHelper.sendError(accepter, "blpe.tpa.failed", sender.getName());
            } else {
                CommandHelper.sendError(sender, "blpe.tpa.failed", accepter.getName());
            }
        }
    }

    public void denyTpaRequest(EntityPlayerMP target, @Nullable String senderName) {
        Map<UUID, TpaRequest> requests = incomingTpaRequests.get(target.getUniqueID());
        if (requests == null || requests.isEmpty()) {
            CommandHelper.sendError(target, "blpe.tpa.no_requests");
            return;
        }
        TpaRequest request = selectRequest(requests, senderName);
        if (request == null) {
            CommandHelper.sendError(target, "blpe.tpa.no_request_from", senderName == null ? "?" : senderName);
            return;
        }
        removeRequest(request);
        EntityPlayerMP sender = server.getPlayerList().getPlayerByUUID(request.senderId);
        String senderDisplay = sender != null ? sender.getName() :
                (senderName != null ? senderName : CommandHelper.playerName(server, request.senderId));
        CommandHelper.sendSuccess(target, "blpe.tpa.denied_target", senderDisplay);
        if (sender != null) {
            CommandHelper.sendInfo(sender, "blpe.tpa.denied_sender", target.getName());
        }
    }

    public void cancelTpaRequest(EntityPlayerMP sender, @Nullable String targetName) {
        if (targetName == null) {
            List<TpaRequest> removed = removeOutgoingRequests(sender.getUniqueID());
            if (removed.isEmpty()) {
                CommandHelper.sendError(sender, "blpe.tpa.no_outgoing");
                return;
            }
            for (TpaRequest request : removed) {
                EntityPlayerMP target = server.getPlayerList().getPlayerByUUID(request.targetId);
                if (target != null) {
                    CommandHelper.sendInfo(target, "blpe.tpa.cancelled_target", sender.getName());
                }
            }
            CommandHelper.sendSuccess(sender, "blpe.tpa.cancelled_all", removed.size());
            return;
        }
        EntityPlayerMP target = CommandHelper.findOnlinePlayer(server, targetName);
        if (target == null) {
            CommandHelper.sendError(sender, "blpe.player.not_found", targetName);
            return;
        }
        Map<UUID, TpaRequest> requests = incomingTpaRequests.get(target.getUniqueID());
        TpaRequest request = requests != null ? requests.get(sender.getUniqueID()) : null;
        if (request == null) {
            CommandHelper.sendError(sender, "blpe.tpa.no_request_to", target.getName());
            return;
        }
        removeRequest(request);
        CommandHelper.sendSuccess(sender, "blpe.tpa.cancelled", target.getName());
        CommandHelper.sendInfo(target, "blpe.tpa.cancelled_target", sender.getName());
    }

    public List<String> getIncomingRequestSenderNames(EntityPlayerMP target) {
        Map<UUID, TpaRequest> requests = incomingTpaRequests.get(target.getUniqueID());
        if (requests == null || requests.isEmpty()) return Collections.emptyList();
        List<String> names = new ArrayList<>();
        for (TpaRequest request : requests.values()) {
            EntityPlayerMP sender = server.getPlayerList().getPlayerByUUID(request.senderId);
            if (sender != null) names.add(sender.getName());
        }
        return names;
    }

    public List<String> getOutgoingRequestTargetNames(EntityPlayerMP sender) {
        if (incomingTpaRequests.isEmpty()) return Collections.emptyList();
        List<String> names = new ArrayList<>();
        UUID senderId = sender.getUniqueID();
        for (Map.Entry<UUID, Map<UUID, TpaRequest>> entry : incomingTpaRequests.entrySet()) {
            if (entry.getValue().containsKey(senderId)) {
                EntityPlayerMP target = server.getPlayerList().getPlayerByUUID(entry.getKey());
                if (target != null) names.add(target.getName());
            }
        }
        return names;
    }

    @Nullable
    private TpaRequest selectRequest(Map<UUID, TpaRequest> requests, @Nullable String senderName) {
        if (requests == null || requests.isEmpty()) return null;
        if (senderName != null) {
            for (TpaRequest request : requests.values()) {
                EntityPlayerMP sender = server.getPlayerList().getPlayerByUUID(request.senderId);
                if (sender != null && sender.getName().equalsIgnoreCase(senderName)) {
                    return request;
                }
            }
            return null;
        }
        TpaRequest latest = null;
        for (TpaRequest request : requests.values()) {
            if (latest == null || request.createdAt >= latest.createdAt) {
                latest = request;
            }
        }
        return latest;
    }

    private void putRequest(TpaRequest request) {
        Map<UUID, TpaRequest> requests = incomingTpaRequests.computeIfAbsent(request.targetId,
                id -> new LinkedHashMap<>());
        requests.putIfAbsent(request.senderId, request);
    }

    private boolean removeRequest(TpaRequest request) {
        Map<UUID, TpaRequest> requests = incomingTpaRequests.get(request.targetId);
        if (requests == null) return false;
        boolean removed = requests.remove(request.senderId) != null;
        if (requests.isEmpty()) {
            incomingTpaRequests.remove(request.targetId);
        }
        return removed;
    }

    private List<TpaRequest> removeOutgoingRequests(UUID senderId) {
        List<TpaRequest> removed = new ArrayList<>();
        Iterator<Map.Entry<UUID, Map<UUID, TpaRequest>>> iterator = incomingTpaRequests.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Map<UUID, TpaRequest>> entry = iterator.next();
            TpaRequest request = entry.getValue().remove(senderId);
            if (request != null) {
                removed.add(request);
            }
            if (entry.getValue().isEmpty()) {
                iterator.remove();
            }
        }
        return removed;
    }

    // -------------------------------------------------------------------------
    // Internal data holders
    // -------------------------------------------------------------------------

    private static final class PendingTeleport {

        final TeleportPoint destination;
        final TeleportType type;
        final double startX;
        final double startY;
        final double startZ;
        final int startDimension;
        final float startHealth;
        int remainingTicks;
        int lastShownSeconds = -1;
        @Nullable
        final Runnable onSuccess;

        PendingTeleport(EntityPlayerMP player, TeleportPoint destination, TeleportType type,
                        int warmupTicks, @Nullable Runnable onSuccess) {
            this.destination = destination;
            this.type = type;
            this.startX = player.posX;
            this.startY = player.posY;
            this.startZ = player.posZ;
            this.startDimension = player.dimension;
            this.startHealth = player.getHealth();
            this.remainingTicks = warmupTicks;
            this.onSuccess = onSuccess;
        }
    }

    private static final class TpaRequest {

        final UUID senderId;
        final UUID targetId;
        final boolean here;
        final long createdAt;
        final long expiresAt;

        TpaRequest(UUID senderId, UUID targetId, boolean here, long createdAt, long expiresAt) {
            this.senderId = senderId;
            this.targetId = targetId;
            this.here = here;
            this.createdAt = createdAt;
            this.expiresAt = expiresAt;
        }
    }
}
