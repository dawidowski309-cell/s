package com.clickgui;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.listener.PacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class BacktrackModule extends Module {

    public final SliderSetting delayMs;
    public final SliderSetting maxRange;
    public final BoolSetting onlyPlayers;
    public final BoolSetting delayVelocity;
    public final BoolSetting showVisuals;
    public final ModeSetting visualStyle;

    private final ConcurrentLinkedQueue<DelayedPacket> incomingQueue = new ConcurrentLinkedQueue<>();
    // Sledzenie realnej (serwerowej) pozycji celow podczas opozniania pakietow
    private final Map<Integer, Vec3d> trackedRealPositions = new ConcurrentHashMap<>();
    private volatile boolean releasing = false;

    private record DelayedPacket(Packet<?> packet, PacketListener listener, long releaseAt) {}

    public BacktrackModule() {
        super("Backtrack", "Opoznia pakiety pozycji celow (1-2000ms) i rysuje 3D obrys gracza", Category.COMBAT);
        this.keybind = GLFW.GLFW_KEY_B;

        this.delayMs = new SliderSetting("Ping ms", 180.0, 1.0, 2000.0, 1.0);
        this.maxRange = new SliderSetting("Zasieg", 6.0, 3.0, 10.0, 0.5);
        this.onlyPlayers = new BoolSetting("Tylko gracze", true);
        this.delayVelocity = new BoolSetting("Opoznij velocity", false);
        this.showVisuals = new BoolSetting("Obrys gracza", true);
        this.visualStyle = new ModeSetting("Styl obrysu", "Sylwetka", "Sylwetka", "Hitbox");

        addSetting(delayMs);
        addSetting(maxRange);
        addSetting(onlyPlayers);
        addSetting(delayVelocity);
        addSetting(showVisuals);
        addSetting(visualStyle);
        this.expanded = true;
    }

    public int getQueuedCount() {
        return incomingQueue.size();
    }

    @Override
    public void onDisable() {
        releaseAll();
        trackedRealPositions.clear();
    }

    public boolean onIncomingPacket(Packet<?> packet, PacketListener listener) {
        if (!this.enabled || releasing) return false;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) {
            incomingQueue.clear();
            trackedRealPositions.clear();
            return false;
        }

        boolean isMovementPacket = packet instanceof EntityS2CPacket
                || packet instanceof EntityPositionS2CPacket
                || (delayVelocity.value && packet instanceof EntityVelocityUpdateS2CPacket);

        if (!isMovementPacket) return false;

        if (!hasTargetInRange(client)) {
            if (!incomingQueue.isEmpty()) {
                client.execute(this::releaseAll);
            }
            trackedRealPositions.clear();
            return false;
        }

        // Aktualizuj przyblizona pozycje serwerowa na podstawie delty ruchu
        if (packet instanceof EntityS2CPacket movePkt) {
            Entity entity = movePkt.getEntity(client.world);
            if (entity != null && entity != client.player) {
                if (!onlyPlayers.value || entity instanceof PlayerEntity) {
                    Vec3d base = trackedRealPositions.getOrDefault(entity.getId(), entity.getPos());
                    if (movePkt.isPositionChanged()) {
                        double dx = movePkt.getDeltaX() / 4096.0;
                        double dy = movePkt.getDeltaY() / 4096.0;
                        double dz = movePkt.getDeltaZ() / 4096.0;
                        trackedRealPositions.put(entity.getId(), base.add(dx, dy, dz));
                    } else {
                        trackedRealPositions.putIfAbsent(entity.getId(), base);
                    }
                }
            }
        }

        long releaseTime = System.currentTimeMillis() + (long) delayMs.value;
        incomingQueue.add(new DelayedPacket(packet, listener, releaseTime));
        return true;
    }

    private boolean hasTargetInRange(MinecraftClient client) {
        if (client.player == null || client.world == null) return false;
        double maxDistSq = maxRange.value * maxRange.value;

        for (Entity entity : client.world.getEntities()) {
            if (entity == client.player || !entity.isAlive()) continue;
            if (onlyPlayers.value && !(entity instanceof PlayerEntity)) continue;
            if (client.player.squaredDistanceTo(entity) <= maxDistSq) {
                return true;
            }
        }
        return false;
    }

    public void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            incomingQueue.clear();
            trackedRealPositions.clear();
            return;
        }

        if (!this.enabled) {
            if (!incomingQueue.isEmpty()) releaseAll();
            trackedRealPositions.clear();
            return;
        }

        long now = System.currentTimeMillis();
        releasing = true;
        try {
            while (!incomingQueue.isEmpty()) {
                DelayedPacket head = incomingQueue.peek();
                if (head != null && now >= head.releaseAt) {
                    incomingQueue.poll();
                    applyPacket(head.packet, head.listener);
                } else {
                    break;
                }
            }
        } finally {
            releasing = false;
        }

        if (incomingQueue.isEmpty()) {
            trackedRealPositions.clear();
        }
    }

    public void releaseAll() {
        releasing = true;
        try {
            DelayedPacket dp;
            while ((dp = incomingQueue.poll()) != null) {
                applyPacket(dp.packet, dp.listener);
            }
        } finally {
            releasing = false;
        }
        trackedRealPositions.clear();
    }

    public void onRenderWorld(WorldRenderContext context) {
        if (!this.enabled || !showVisuals.value) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;

        double maxDistSq = maxRange.value * maxRange.value;
        int accent = Theme.getAccent();
        int secondary = Theme.getAccentSecondary();

        for (Entity entity : client.world.getEntities()) {
            if (entity == client.player || !entity.isAlive()) continue;
            if (onlyPlayers.value && !(entity instanceof PlayerEntity)) continue;
            if (client.player.squaredDistanceTo(entity) > maxDistSq) continue;

            // 1. Obrys realnej (serwerowej) pozycji celu, jesli jest sledzona przez kolejke
            Vec3d realPos = trackedRealPositions.get(entity.getId());
            if (realPos != null) {
                Render3DUtil.drawPlayerOutline(
                        context.matrixStack(),
                        context.consumers(),
                        context.camera().getPos(),
                        realPos,
                        entity.getYaw(),
                        secondary,
                        visualStyle.getMode()
                );
            }

            // 2. Obrys aktualnej (opoznionej / backtracked) pozycji celu do trafienia
            Render3DUtil.drawPlayerOutline(
                    context.matrixStack(),
                    context.consumers(),
                    context.camera().getPos(),
                    entity.getPos(),
                    entity.getYaw(),
                    accent,
                    visualStyle.getMode()
            );
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends PacketListener> void applyPacket(Packet<?> packet, PacketListener listener) {
        try {
            ((Packet<T>) packet).apply((T) listener);
        } catch (Exception ignored) {
        }
    }
}
