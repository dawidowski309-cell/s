package com.clickgui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends Screen {

    private static final int COL_HEADER      = 0xF514141D;
    private static final int COL_PANEL_BG    = 0xE80F0F16;
    private static final int COL_SETTING_BG  = 0xF00B0B11;
    private static final int COL_BORDER      = 0xFF262636;
    private static final int COL_TEXT        = 0xFFF4F4FA;
    private static final int COL_TEXT_DIM    = 0xFF8E8EA6;

    private final List<Panel> panels = new ArrayList<>();
    private Module.SliderSetting draggingSlider = null;
    private Panel draggingSliderPanel = null;
    private Module bindingModule = null;

    private String searchQuery = "";
    private float openAnim = 0f;

    public ClickGuiScreen(List<Module> allModules) {
        super(Text.literal("ClickGUI v5"));

        int panelWidth = 118;
        int gap = 10;
        int startX = 16;
        int startY = 44;

        for (Module.Category category : Module.Category.values()) {
            List<Module> catModules = allModules.stream()
                    .filter(m -> m.category == category)
                    .toList();
            int px = startX;
            int py = startY;
            boolean open = true;
            if (ConfigManager.PANEL_POSITIONS.containsKey(category.name())) {
                int[] saved = ConfigManager.PANEL_POSITIONS.get(category.name());
                px = saved[0];
                py = saved[1];
                open = saved[2] == 1;
            }
            Panel panel = new Panel(category, catModules, px, py, panelWidth);
            panel.open = open;
            panels.add(panel);
            startX += panelWidth + gap;
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        openAnim = MathHelper.lerp(Math.min(1f, delta * 0.35f), openAnim, 1f);

        int accent = Theme.getAccent();
        int accent2 = Theme.getAccentSecondary();

        int bgAlpha = (int) (openAnim * 135);
        ctx.fillGradient(0, 0, this.width, this.height,
                Theme.withAlpha(accent, (int) (openAnim * 28)),
                (bgAlpha << 24));

        renderSearchBar(ctx, accent);

        String hoveredDescription = null;

        for (Panel panel : panels) {
            String desc = panel.render(ctx, mouseX, mouseY, delta, accent, accent2);
            if (desc != null) hoveredDescription = desc;
        }

        String footerText = bindingModule != null
                ? "Nacisnij klawisz dla [" + bindingModule.name + "] (ESC/Backspace = usun)"
                : (hoveredDescription != null ? hoveredDescription : "LPM: wlacz | PPM: ustawienia | Srodkowy przycisk: keybind | Pisz, aby szukac");

        int textW = this.textRenderer.getWidth(footerText);
        int boxW = textW + 20;
        int boxX = (this.width - boxW) / 2;
        int boxY = this.height - 26;

        drawRoundedRect(ctx, boxX, boxY, boxW, 18, COL_HEADER);
        ctx.fill(boxX + 2, boxY, boxX + boxW - 2, boxY + 1, accent);
        ctx.drawTextWithShadow(this.textRenderer, footerText, boxX + 10, boxY + 5,
                bindingModule != null ? accent : COL_TEXT);
    }

    private void renderSearchBar(DrawContext ctx, int accent) {
        int barW = 190;
        int barH = 18;
        int barX = (this.width - barW) / 2;
        int barY = 12;

        drawRoundedRect(ctx, barX, barY, barW, barH, COL_HEADER);
        ctx.fill(barX + 2, barY + barH - 1, barX + barW - 2, barY + barH,
                searchQuery.isEmpty() ? COL_BORDER : accent);

        String display = searchQuery.isEmpty() ? "Szukaj modulu..." : searchQuery + "_";
        int color = searchQuery.isEmpty() ? COL_TEXT_DIM : COL_TEXT;
        ctx.drawTextWithShadow(this.textRenderer, display, barX + 8, barY + 5, color);
    }

    private static void drawRoundedRect(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 1, y, x + w - 1, y + h, color);
        ctx.fill(x, y + 1, x + 1, y + h - 1, color);
        ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private static void drawHorizontalGradient(DrawContext ctx, int x, int y, int w, int h, int leftCol, int rightCol) {
        int steps = Math.max(1, Math.min(w, 24));
        float stepW = (float) w / steps;
        for (int i = 0; i < steps; i++) {
            float t = (float) i / (steps - 1);
            int c = Theme.lerpColor(leftCol, rightCol, t);
            int sx = x + Math.round(i * stepW);
            int ex = x + Math.round((i + 1) * stepW);
            ctx.fill(sx, y, ex, y + h, c);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (bindingModule != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_BACKSPACE || keyCode == GLFW.GLFW_KEY_DELETE) {
                bindingModule.keybind = GLFW.GLFW_KEY_UNKNOWN;
            } else {
                bindingModule.keybind = keyCode;
            }
            bindingModule = null;
            ConfigManager.save();
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
            searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && !searchQuery.isEmpty()) {
            searchQuery = "";
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (bindingModule != null) return true;
        if (chr >= 32 && chr != 127 && searchQuery.length() < 24) {
            searchQuery += chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = panels.size() - 1; i >= 0; i--) {
            Panel panel = panels.get(i);
            if (panel.mouseClicked(mouseX, mouseY, button)) {
                panels.remove(i);
                panels.add(panel);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingSlider != null) {
            ConfigManager.save();
        }
        draggingSlider = null;
        draggingSliderPanel = null;
        boolean saved = false;
        for (Panel panel : panels) {
            if (panel.dragging) {
                panel.dragging = false;
                panel.savePosition();
                saved = true;
            }
        }
        if (saved) ConfigManager.save();
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingSlider != null && draggingSliderPanel != null) {
            draggingSliderPanel.updateSlider(draggingSlider, mouseX);
            return true;
        }
        for (Panel panel : panels) {
            if (panel.dragging) {
                panel.x = (int) (mouseX - panel.dragX);
                panel.y = (int) (mouseY - panel.dragY);
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public void close() {
        for (Panel p : panels) p.savePosition();
        ConfigManager.save();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private class Panel {
        final Module.Category category;
        final List<Module> modules;
        int x, y, width;
        final int headerHeight = 20;
        final int moduleHeight = 18;
        final int settingHeight = 17;

        boolean open = true;
        boolean dragging = false;
        int dragX, dragY;

        Panel(Module.Category category, List<Module> modules, int x, int y, int width) {
            this.category = category;
            this.modules = modules;
            this.x = x;
            this.y = y;
            this.width = width;
        }

        void savePosition() {
            ConfigManager.PANEL_POSITIONS.put(category.name(), new int[]{x, y, open ? 1 : 0});
        }

        List<Module> getVisibleModules() {
            if (searchQuery.isEmpty()) return modules;
            String q = searchQuery.toLowerCase();
            return modules.stream().filter(m -> m.name.toLowerCase().contains(q)).toList();
        }

        String render(DrawContext ctx, int mouseX, int mouseY, float delta, int accent, int accent2) {
            String hoveredDesc = null;
            List<Module> visible = getVisibleModules();

            int totalHeight = headerHeight;
            if (open) {
                for (Module m : visible) {
                    totalHeight += moduleHeight;
                    if (m.expanded) {
                        totalHeight += m.settings.size() * settingHeight;
                    }
                }
                totalHeight += 3;
            }

            drawRoundedRect(ctx, x + 3, y + 4, width, totalHeight, 0x66000000);
            drawRoundedRect(ctx, x, y, width, totalHeight, COL_PANEL_BG);

            drawRoundedRect(ctx, x, y, width, headerHeight, COL_HEADER);
            drawHorizontalGradient(ctx, x + 1, y, width - 2, 2, accent, accent2);

            ctx.drawTextWithShadow(textRenderer, category.displayName, x + 8, y + 6, COL_TEXT);
            String arrow = open ? "v" : "<";
            ctx.drawTextWithShadow(textRenderer, arrow, x + width - 12, y + 6, COL_TEXT_DIM);

            if (!open) return null;

            int currentY = y + headerHeight;

            for (Module mod : visible) {
                boolean hovered = isHovered(mouseX, mouseY, x, currentY, width, moduleHeight);
                if (hovered) hoveredDesc = mod.description;

                float animSpeed = Math.min(1f, delta * 0.35f);
                mod.hoverAnim = MathHelper.lerp(animSpeed, mod.hoverAnim, hovered ? 1f : 0f);
                mod.toggleAnim = MathHelper.lerp(animSpeed, mod.toggleAnim, mod.enabled ? 1f : 0f);

                int activeBg = Theme.withAlpha(accent, (int) (mod.toggleAnim * 70));
                if (mod.toggleAnim > 0.01f) {
                    ctx.fill(x + 2, currentY + 1, x + width - 2, currentY + moduleHeight - 1, activeBg);
                }

                if (mod.hoverAnim > 0.01f) {
                    ctx.fill(x + 2, currentY + 1, x + width - 2, currentY + moduleHeight - 1,
                            ((int) (mod.hoverAnim * 28) << 24) | 0x00FFFFFF);
                }

                if (mod.toggleAnim > 0.05f) {
                    int barH = (int) ((moduleHeight - 4) * mod.toggleAnim);
                    int barY = currentY + (moduleHeight - barH) / 2;
                    ctx.fill(x + 2, barY, x + 4, barY + barH, accent);
                }

                int textOffset = (int) (mod.hoverAnim * 3);
                int textCol = Theme.lerpColor(COL_TEXT_DIM, COL_TEXT, Math.max(mod.toggleAnim, mod.hoverAnim * 0.7f));
                String title = (bindingModule == mod) ? "Bind: ..." : mod.name;
                ctx.drawTextWithShadow(textRenderer, title, x + 8 + textOffset, currentY + 5, textCol);

                int rightX = x + width - 6;
                if (!mod.settings.isEmpty()) {
                    String sym = mod.expanded ? "-" : "+";
                    rightX -= textRenderer.getWidth(sym);
                    ctx.drawTextWithShadow(textRenderer, sym, rightX, currentY + 5, COL_TEXT_DIM);
                    rightX -= 4;
                }
                if (mod.keybind != GLFW.GLFW_KEY_UNKNOWN) {
                    String keyStr = "[" + mod.getKeyName() + "]";
                    int kw = textRenderer.getWidth(keyStr);
                    ctx.drawTextWithShadow(textRenderer, keyStr, rightX - kw, currentY + 5, 0xFF6E6E85);
                }

                currentY += moduleHeight;

                if (mod.expanded) {
                    for (Module.Setting setting : mod.settings) {
                        ctx.fill(x + 2, currentY, x + width - 2, currentY + settingHeight, COL_SETTING_BG);

                        if (setting instanceof Module.BoolSetting boolSet) {
                            boolSet.anim = MathHelper.lerp(animSpeed, boolSet.anim, boolSet.value ? 1f : 0f);
                            ctx.drawTextWithShadow(textRenderer, boolSet.name, x + 8, currentY + 4, COL_TEXT_DIM);

                            int swW = 16, swH = 8;
                            int sx = x + width - swW - 6;
                            int sy = currentY + 4;
                            int trackCol = Theme.lerpColor(0xFF282838, accent, boolSet.anim);
                            drawRoundedRect(ctx, sx, sy, swW, swH, trackCol);

                            int knobX = sx + 1 + (int) (boolSet.anim * (swW - swH));
                            ctx.fill(knobX, sy + 1, knobX + swH - 2, sy + swH - 1, COL_TEXT);

                        } else if (setting instanceof Module.SliderSetting slider) {
                            double percent = (slider.value - slider.min) / (slider.max - slider.min);
                            int trackX = x + 8;
                            int trackW = width - 16;
                            int fillW = (int) (trackW * percent);

                            String valStr = slider.step >= 1.0
                                    ? String.valueOf((int) Math.round(slider.value))
                                    : String.format("%.2f", slider.value);

                            ctx.drawTextWithShadow(textRenderer, slider.name, trackX, currentY + 2, COL_TEXT_DIM);
                            ctx.drawTextWithShadow(textRenderer, valStr, x + width - textRenderer.getWidth(valStr) - 8, currentY + 2, COL_TEXT);

                            int barY = currentY + settingHeight - 4;
                            ctx.fill(trackX, barY, trackX + trackW, barY + 2, 0xFF282838);
                            drawHorizontalGradient(ctx, trackX, barY, Math.max(1, fillW), 2, accent, accent2);
                            ctx.fill(trackX + fillW - 2, barY - 1, trackX + fillW + 2, barY + 3, COL_TEXT);

                        } else if (setting instanceof Module.ModeSetting modeSet) {
                            ctx.drawTextWithShadow(textRenderer, modeSet.name, x + 8, currentY + 4, COL_TEXT_DIM);
                            String val = modeSet.getMode();
                            ctx.drawTextWithShadow(textRenderer, val, x + width - textRenderer.getWidth(val) - 6, currentY + 4, accent);
                        }

                        currentY += settingHeight;
                    }
                }
            }

            return hoveredDesc;
        }

        boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (isHovered(mouseX, mouseY, x, y, width, headerHeight)) {
                if (button == 0) {
                    dragging = true;
                    dragX = (int) (mouseX - x);
                    dragY = (int) (mouseY - y);
                } else if (button == 1) {
                    open = !open;
                    savePosition();
                    ConfigManager.save();
                }
                return true;
            }

            if (!open) return false;

            int currentY = y + headerHeight;
            for (Module mod : getVisibleModules()) {
                if (isHovered(mouseX, mouseY, x, currentY, width, moduleHeight)) {
                    if (button == 0) {
                        mod.toggle();
                    } else if (button == 1 && !mod.settings.isEmpty()) {
                        mod.expanded = !mod.expanded;
                    } else if (button == 2) {
                        bindingModule = mod;
                    }
                    return true;
                }
                currentY += moduleHeight;

                if (mod.expanded) {
                    for (Module.Setting setting : mod.settings) {
                        if (isHovered(mouseX, mouseY, x, currentY, width, settingHeight)) {
                            if (setting instanceof Module.BoolSetting boolSet && button == 0) {
                                boolSet.value = !boolSet.value;
                                ConfigManager.save();
                            } else if (setting instanceof Module.SliderSetting slider && button == 0) {
                                draggingSlider = slider;
                                draggingSliderPanel = this;
                                updateSlider(slider, mouseX);
                            } else if (setting instanceof Module.ModeSetting modeSet && button == 0) {
                                modeSet.cycle();
                                if (modeSet == ClickGuiMod.themeSetting) {
                                    Theme.currentTheme = modeSet.getMode();
                                }
                                ConfigManager.save();
                            }
                            return true;
                        }
                        currentY += settingHeight;
                    }
                }
            }
            return false;
        }

        void updateSlider(Module.SliderSetting slider, double mouseX) {
            double percent = MathHelper.clamp((mouseX - (x + 8)) / (width - 16), 0.0, 1.0);
            double raw = slider.min + percent * (slider.max - slider.min);
            slider.value = Math.round(raw / slider.step) * slider.step;
            slider.value = MathHelper.clamp(slider.value, slider.min, slider.max);
        }

        private boolean isHovered(double mx, double my, int x, int y, int w, int h) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }
}
