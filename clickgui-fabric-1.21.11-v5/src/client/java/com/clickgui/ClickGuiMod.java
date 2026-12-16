package com.clickgui;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ClickGuiMod implements ClientModInitializer {

    public static List<Module> modules;
    public static Module.ModeSetting themeSetting;
    public static FlyModule flyModule;
    public static FakeLagModule fakeLagModule;
    public static BacktrackModule backtrackModule;

    private static Module watermarkModule;
    private static Module fpsModule;
    private static Module coordsModule;
    private static Module fullbrightModule;
    private static Module toggleSprintModule;
    private static Module.BoolSetting hudShadow;

    private final Map<Integer, Boolean> keyStates = new HashMap<>();

    @Override
    public void onInitializeClient() {
        hudShadow = new Module.BoolSetting("Cien tekstu", true);
        watermarkModule = new Module("Watermark", "Nazwa klienta w lewym gornym rogu", Module.Category.HUD);
        watermarkModule.enabled = true;

        fpsModule = new Module("FPS Display", "Licznik klatek na ekranie", Module.Category.HUD)
                .addSetting(hudShadow);
        fpsModule.enabled = true;

        coordsModule = new Module("Coordinates", "Aktualne koordynaty XYZ", Module.Category.HUD);
        coordsModule.enabled = true;

        fullbrightModule = new Module("Fullbright", "Rozjasnia jaskinie i noc (Gamma)", Module.Category.VISUALS)
                .addSetting(new Module.SliderSetting("Gamma", 12.0, 1.0, 15.0, 0.5));

        Module zoomModule = new Module("Zoom", "Przyblizenie kamery (FOV)", Module.Category.VISUALS)
                .addSetting(new Module.SliderSetting("FOV", 30.0, 10.0, 60.0, 1.0));

        toggleSprintModule = new Module("ToggleSprint", "Automatyczny sprint podczas chodzenia", Module.Category.MOVEMENT);

        flyModule = new FlyModule();
        fakeLagModule = new FakeLagModule();
        backtrackModule = new BacktrackModule();

        themeSetting = new Module.ModeSetting("Motyw", "Neon Purple",
                "Neon Purple", "Cyber Cyan", "Crimson", "Emerald", "Gold", "Rainbow");
        Module guiConfigModule = new Module("GUI Theme", "Zmiana koloru akcentu calego Click GUI", Module.Category.MISC)
                .addSetting(themeSetting);
        guiConfigModule.expanded = true;

        modules = List.of(
                fakeLagModule,
                backtrackModule,
                toggleSprintModule,
                flyModule,
                fullbrightModule,
                zoomModule,
                watermarkModule,
                fpsModule,
                coordsModule,
                guiConfigModule
        );

        ConfigManager.load();
        Theme.currentTheme = themeSetting.getMode();

        KeyBinding guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.clickgui.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.clickgui"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (guiKey.wasPressed()) {
                client.setScreen(new ClickGuiScreen(modules));
            }

            if (client.player == null) {
                fakeLagModule.flushAll();
                backtrackModule.releaseAll();
                return;
            }

            if (client.currentScreen == null) {
                long handle = client.getWindow().getHandle();
                for (Module mod : modules) {
                    if (mod.keybind != GLFW.GLFW_KEY_UNKNOWN) {
                        boolean pressed = GLFW.glfwGetKey(handle, mod.keybind) == GLFW.GLFW_PRESS;
                        boolean wasPressed = keyStates.getOrDefault(mod.keybind, false);
                        if (pressed && !wasPressed) {
                            mod.toggle();
                        }
                        keyStates.put(mod.keybind, pressed);
                    }
                }
            }

            if (toggleSprintModule.enabled && client.player.forwardSpeed > 0 && !client.player.isSneaking()) {
                client.player.setSprinting(true);
            }

            flyModule.onTick(client);
            fakeLagModule.onTick(client);
            backtrackModule.onTick(client);
        });

        // 3D Visuals (obrys gracza dla Fake Lag i Backtrack)
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            fakeLagModule.onRenderWorld(context);
            backtrackModule.onRenderWorld(context);
        });

        // HUD
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden) return;

            int accent = Theme.getAccent();
            int y = 8;

            if (watermarkModule.enabled) {
                String wm = "ClickGUI v5";
                ctx.fill(6, y - 2, 12 + client.textRenderer.getWidth(wm), y + 11, 0xB0101018);
                ctx.fill(6, y - 2, 8, y + 11, accent);
                ctx.drawTextWithShadow(client.textRenderer, wm, 10, y, accent);
                y += 16;
            }

            if (fpsModule.enabled) {
                String text = "FPS: " + client.getCurrentFps();
                if (hudShadow.value) {
                    ctx.drawTextWithShadow(client.textRenderer, text, 8, y, 0xFFF0F0F5);
                } else {
                    ctx.drawText(client.textRenderer, text, 8, y, 0xFFF0F0F5, false);
                }
                y += 12;
            }

            if (coordsModule.enabled) {
                String coords = String.format("XYZ: %d / %d / %d",
                        (int) client.player.getX(),
                        (int) client.player.getY(),
                        (int) client.player.getZ());
                ctx.drawTextWithShadow(client.textRenderer, coords, 8, y, 0xFFD0D0E0);
                y += 12;
            }

            if (flyModule.enabled) {
                ctx.drawTextWithShadow(client.textRenderer,
                        "Fly [" + flyModule.mode.getMode() + "]", 8, y, accent);
                y += 12;
            }

            if (fakeLagModule.enabled) {
                ctx.drawTextWithShadow(client.textRenderer,
                        "Fake Lag [" + (int) fakeLagModule.delayMs.value + "ms | " + fakeLagModule.getQueuedCount() + " pkt]",
                        8, y, accent);
                y += 12;
            }

            if (backtrackModule.enabled) {
                ctx.drawTextWithShadow(client.textRenderer,
                        "Backtrack [" + (int) backtrackModule.delayMs.value + "ms | " + backtrackModule.getQueuedCount() + " pkt]",
                        8, y, accent);
            }
        });
    }
}
