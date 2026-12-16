package com.clickgui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("clickgui_v5.json");

    public static final Map<String, int[]> PANEL_POSITIONS = new HashMap<>();

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("theme", Theme.currentTheme);

            JsonObject panelsObj = new JsonObject();
            for (Map.Entry<String, int[]> entry : PANEL_POSITIONS.entrySet()) {
                JsonObject p = new JsonObject();
                p.addProperty("x", entry.getValue()[0]);
                p.addProperty("y", entry.getValue()[1]);
                p.addProperty("open", entry.getValue()[2] == 1);
                panelsObj.add(entry.getKey(), p);
            }
            root.add("panels", panelsObj);

            JsonObject modulesObj = new JsonObject();
            for (Module mod : ClickGuiMod.modules) {
                JsonObject mObj = new JsonObject();
                mObj.addProperty("enabled", mod.enabled);
                mObj.addProperty("keybind", mod.keybind);

                JsonObject settingsObj = new JsonObject();
                for (Module.Setting s : mod.settings) {
                    if (s instanceof Module.BoolSetting b) {
                        settingsObj.addProperty(b.name, b.value);
                    } else if (s instanceof Module.SliderSetting sl) {
                        settingsObj.addProperty(sl.name, sl.value);
                    } else if (s instanceof Module.ModeSetting ms) {
                        settingsObj.addProperty(ms.name, ms.getMode());
                    }
                }
                mObj.add("settings", settingsObj);
                modulesObj.add(mod.name, mObj);
            }
            root.add("modules", modulesObj);

            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(root));
        } catch (IOException ignored) {
        }
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(CONFIG_PATH)).getAsJsonObject();
            if (root.has("theme")) {
                Theme.currentTheme = root.get("theme").getAsString();
            }
            if (root.has("panels")) {
                JsonObject panelsObj = root.getAsJsonObject("panels");
                for (String key : panelsObj.keySet()) {
                    JsonObject p = panelsObj.getAsJsonObject(key);
                    PANEL_POSITIONS.put(key, new int[]{
                            p.get("x").getAsInt(),
                            p.get("y").getAsInt(),
                            p.get("open").getAsBoolean() ? 1 : 0
                    });
                }
            }
            if (root.has("modules")) {
                JsonObject modulesObj = root.getAsJsonObject("modules");
                for (Module mod : ClickGuiMod.modules) {
                    if (!modulesObj.has(mod.name)) continue;
                    JsonObject mObj = modulesObj.getAsJsonObject(mod.name);
                    if (mObj.has("enabled")) {
                        mod.enabled = mObj.get("enabled").getAsBoolean();
                        mod.toggleAnim = mod.enabled ? 1f : 0f;
                    }
                    if (mObj.has("keybind")) {
                        mod.keybind = mObj.get("keybind").getAsInt();
                    }
                    if (mObj.has("settings")) {
                        JsonObject sObj = mObj.getAsJsonObject("settings");
                        for (Module.Setting s : mod.settings) {
                            if (!sObj.has(s.name)) continue;
                            if (s instanceof Module.BoolSetting b) {
                                b.value = sObj.get(s.name).getAsBoolean();
                                b.anim = b.value ? 1f : 0f;
                            } else if (s instanceof Module.SliderSetting sl) {
                                sl.value = sObj.get(s.name).getAsDouble();
                            } else if (s instanceof Module.ModeSetting ms) {
                                ms.setMode(sObj.get(s.name).getAsString());
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }
}
