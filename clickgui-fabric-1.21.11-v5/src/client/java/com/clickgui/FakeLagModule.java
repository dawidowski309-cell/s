package com.clickgui;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.ConcurrentLinkedQueue;

public class FakeLagModule extends Module {

    public final ModeSetting mode;
    public final SliderSetting delayMs;
    public final SliderSetting maxPackets;
    public final BoolSetting flushOnAttack;
    public final BoolSetting showVisuals;
    public final ModeSetting visualStyle;

    private final ConcurrentLinkedQueue<QueuedPacket> packetQueue = new ConcurrentLinkedQueue<>();
    private volatile boolean flushing = false;
    private long lastPulseTime = 0L;

    // Ostatnia pozycja gracza znana serwerowi (do rysowania 3D obrysu)
    private volatile Vec3d serverPos = null;
    private volatile float serverYaw = 0f;

    private record QueuedPacket(Packet<?> packet, long timestamp) {}

    public FakeLagModule() {
        super("Fake Lag", "Buforuje pakiety ruchu (1-2000ms) i rysuje 3D obrys pozycji serwerowej", Category.COMBAT);
        this.keybind = GLFW.GLFW_KEY_G;

        this.mode = new ModeSetting("Tryb", "Pulse", "Pulse", "Delay");
        this.delayMs = new SliderSetting("Ping ms", 250.0, 1.0, 2000.0, 1.0);
        this.maxPackets = new SliderSetting("Max pakietow", 50.0, 5.0, 120.0, 1.0);
        this.flushOnAttack = new BoolSetting("Wyslij przy ataku", true);
        this.showVisuals = new BoolSetting("Obrys gracza", true);
        this.visualStyle = new ModeSetting("Styl obrysu", "Sylwetka", "Sylwetka", "Hitbox");

        addSetting(mode);
        addSetting(delayMs);
        addSetting(maxPackets);
        addSetting(flushOnAttack);
        addSetting(showVisuals);
        addSetting(visualStyle);
        this.expanded = true;
    }

    public int getQueuedCount() {
        return packetQueue.size();
    }

    @Override
    public void onEnable() {
        lastPulseTime = System.currentTimeMillis();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            serverPos = client.player.getPos();
            serverYaw = client.player.getYaw();
        }
    }

    @Override
    public void onDisable() {
        flushAll();
        serverPos = null;
    }

    private void recordSentPacket(Packet<?> packet) {
        if (packet instanceof PlayerMoveC2SPacket move) {
            Vec3d base = serverPos;
            if (base == null) {
                MinecraftClient client = MinecraftClient.getInstance();
                base = client.player != null ? client.player.getPos() : Vec3d.ZERO;
            }
            if (move.changesPosition()) {
                serverPos = new Vec3d(
                        move.getX(base.x),
                        move.getY(base.y),
                        move.getZ(base.z)
                );
            }
            if (move.changesLook()) {
                serverYaw = move.getYaw(serverYaw);
            }
        }
    }

    /**
     * Wywolywane przez ClientConnectionMixin przy wysylaniu pakietu C2S.
     */
    public boolean onOutgoingPacket(Packet<?> packet) {
        if (!this.enabled || flushing) {
            recordSentPacket(packet);
            return false;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.getNetworkHandler() == null) {
            packetQueue.clear();
            return false;
        }

        if (serverPos == null) {
            serverPos = client.player.getPos();
            serverYaw = client.player.getYaw();
        }

        if (flushOnAttack.value && (packet instanceof PlayerInteractEntityC2SPacket || packet instanceof HandSwingC2SPacket)) {
            flushAll();
            return false;
        }

        if (packet instanceof PlayerMoveC2SPacket || packet instanceof PlayerActionC2SPacket) {
            packetQueue.add(new QueuedPacket(packet, System.currentTimeMillis()));
            if (packetQueue.size() >= (int) maxPackets.value) {
                flushAll();
            }
            return true;
        }

        return false;
    }

    public void onTick(MinecraftClient client) {
        if (!this.enabled) return;
        if (client.player == null || client.getNetworkHandler() == null) {
            packetQueue.clear();
            serverPos = null;
            return;
        }

        long now = System.currentTimeMillis();
        long delay = (long) delayMs.value;

        if (mode.getMode().equals("Pulse")) {
            if (now - lastPulseTime >= delay) {
                flushAll();
                lastPulseTime = now;
            }
        } else {
            flushExpired(now, delay);
        }
    }

    private void flushExpired(long now, long delay) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getNetworkHandler() == null) {
            packetQueue.clear();
            return;
        }
        flushing = true;
        try {
            while (!packetQueue.isEmpty()) {
                QueuedPacket head = packetQueue.peek();
                if (head != null && now - head.timestamp >= delay) {
                    packetQueue.poll();
                    recordSentPacket(head.packet);
                    client.getNetworkHandler().getConnection().send(head.packet);
                } else {
                    break;
                }
            }
        } finally {
            flushing = false;
        }
    }

    public void flushAll() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getNetworkHandler() == null) {
            packetQueue.clear();
            return;
        }
        flushing = true;
        try {
            QueuedPacket qp;
            while ((qp = packetQueue.poll()) != null) {
                recordSentPacket(qp.packet);
                client.getNetworkHandler().getConnection().send(qp.packet);
            }
        } finally {
            flushing = false;
        }
    }

    public void onRenderWorld(WorldRenderContext context) {
        if (!this.enabled || !showVisuals.value || serverPos == null) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        // Rysuj obrys tylko gdy jestesmy odsuniety od pozycji serwerowej (albo w 3. osobie)
        if (client.options.getPerspective().isFirstPerson()
                && serverPos.squaredDistanceTo(client.player.getPos()) < 0.08) {
            return;
        }

        Render3DUtil.drawPlayerOutline(
                context.matrixStack(),
                context.consumers(),
                context.camera().getPos(),
                serverPos,
                serverYaw,
                Theme.getAccent(),
                visualStyle.getMode()
        );
    }
}
