package com.clickgui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class FlyModule extends Module {

    public final ModeSetting mode;
    public final SliderSetting speed;
    public final SliderSetting verticalSpeed;
    public final BoolSetting antiKick;

    private int tickCounter = 0;

    public FlyModule() {
        super("Fly", "Pozwala latac w powietrzu (tryb Vanilla lub Velocity)", Category.MOVEMENT);
        this.keybind = GLFW.GLFW_KEY_F;

        this.mode = new ModeSetting("Tryb", "Vanilla", "Vanilla", "Velocity");
        this.speed = new SliderSetting("Predkosc", 0.08, 0.02, 0.50, 0.01);
        this.verticalSpeed = new SliderSetting("Pionowo", 0.50, 0.10, 2.00, 0.05);
        this.antiKick = new BoolSetting("Anti-Kick", true);

        addSetting(mode);
        addSetting(speed);
        addSetting(verticalSpeed);
        addSetting(antiKick);
    }

    @Override
    public void onDisable() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && !client.player.isCreative() && !client.player.isSpectator()) {
            client.player.getAbilities().allowFlying = false;
            client.player.getAbilities().flying = false;
            client.player.getAbilities().setFlySpeed(0.05f);
        }
        tickCounter = 0;
    }

    public void onTick(MinecraftClient client) {
        if (!this.enabled || client.player == null) return;
        ClientPlayerEntity player = client.player;
        tickCounter++;

        if (mode.getMode().equals("Vanilla")) {
            player.getAbilities().allowFlying = true;
            player.getAbilities().flying = true;
            player.getAbilities().setFlySpeed((float) speed.value);
        } else {
            player.getAbilities().flying = false;
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().allowFlying = false;
            }

            double moveSpeed = speed.value * 10.0;
            double motionY = 0.0;

            if (client.options.jumpKey.isPressed()) motionY += verticalSpeed.value;
            if (client.options.sneakKey.isPressed()) motionY -= verticalSpeed.value;

            float yaw = player.getYaw();
            double forward = 0.0;
            double strafe = 0.0;

            if (client.options.forwardKey.isPressed()) forward += 1.0;
            if (client.options.backKey.isPressed()) forward -= 1.0;
            if (client.options.leftKey.isPressed()) strafe += 1.0;
            if (client.options.rightKey.isPressed()) strafe -= 1.0;

            double motionX = 0.0;
            double motionZ = 0.0;

            if (forward != 0.0 || strafe != 0.0) {
                double rad = Math.toRadians(yaw);
                double sin = Math.sin(rad);
                double cos = Math.cos(rad);
                double len = Math.hypot(forward, strafe);
                forward /= len;
                strafe /= len;

                motionX = (strafe * cos - forward * sin) * moveSpeed;
                motionZ = (forward * cos + strafe * sin) * moveSpeed;
            }

            player.setVelocity(new Vec3d(motionX, motionY, motionZ));
        }

        if (antiKick.value && tickCounter % 35 == 0 && !player.isOnGround()) {
            Vec3d pos = player.getPos();
            player.setPosition(pos.x, pos.y - 0.04, pos.z);
            if (client.getNetworkHandler() != null) {
                client.getNetworkHandler().sendPacket(
                        new PlayerMoveC2SPacket.PositionAndOnGround(
                                pos.x, pos.y - 0.04, pos.z, false, player.horizontalCollision
                        )
                );
            }
        }
    }
}
