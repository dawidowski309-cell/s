package com.clickgui;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Module {
    public enum Category {
        COMBAT("Combat"),
        MOVEMENT("Movement"),
        VISUALS("Visuals"),
        HUD("HUD"),
        MISC("Misc");

        public final String displayName;
        Category(String displayName) {
            this.displayName = displayName;
        }
    }

    public final String name;
    public final String description;
    public final Category category;
    public boolean enabled = false;
    public boolean expanded = false;
    public int keybind = GLFW.GLFW_KEY_UNKNOWN;
    public final List<Setting> settings = new ArrayList<>();

    public float hoverAnim = 0f;
    public float toggleAnim = 0f;

    public Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    public void toggle() {
        this.enabled = !this.enabled;
        if (this.enabled) {
            onEnable();
        } else {
            onDisable();
        }
        ConfigManager.save();
    }

    public void onEnable() {}
    public void onDisable() {}

    public Module addSetting(Setting setting) {
        this.settings.add(setting);
        return this;
    }

    public String getKeyName() {
        if (keybind == GLFW.GLFW_KEY_UNKNOWN || keybind <= 0) return "NONE";
        String name = GLFW.glfwGetKeyName(keybind, 0);
        if (name != null) return name.toUpperCase();
        return switch (keybind) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            default -> "KEY " + keybind;
        };
    }

    public static abstract class Setting {
        public final String name;
        public Setting(String name) { this.name = name; }
    }

    public static class BoolSetting extends Setting {
        public boolean value;
        public float anim;
        public BoolSetting(String name, boolean defaultValue) {
            super(name);
            this.value = defaultValue;
            this.anim = defaultValue ? 1f : 0f;
        }
    }

    public static class SliderSetting extends Setting {
        public double value, min, max, step;
        public SliderSetting(String name, double defaultValue, double min, double max, double step) {
            super(name);
            this.value = defaultValue;
            this.min = min;
            this.max = max;
            this.step = step;
        }
    }

    public static class ModeSetting extends Setting {
        public final List<String> modes;
        public int index;
        public ModeSetting(String name, String defaultMode, String... modes) {
            super(name);
            this.modes = Arrays.asList(modes);
            this.index = Math.max(0, this.modes.indexOf(defaultMode));
        }
        public String getMode() {
            return modes.get(index);
        }
        public void cycle() {
            index = (index + 1) % modes.size();
        }
        public void setMode(String mode) {
            int i = modes.indexOf(mode);
            if (i >= 0) index = i;
        }
    }
}
