package com.oryan.modrename;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

public class ModRename implements ClientModInitializer {
    private static KeyBinding openKey;
    static final Map<String, OverrideEntry> OVERRIDES = new LinkedHashMap<>();
    static Path configFile;

    @Override
    public void onInitializeClient() {
        configFile = FabricLoader.getInstance().getConfigDir().resolve("mod-rename.properties");
        load();
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.modrename.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.wasPressed()) client.setScreen(new EditorScreen());
        });
    }

    static void load() {
        OVERRIDES.clear();
        Properties p = new Properties();
        if (!Files.exists(configFile)) return;
        try (var in = Files.newInputStream(configFile)) {
            p.load(in);
            for (String id : p.stringPropertyNames()) {
                String[] parts = p.getProperty(id, "|").split("\\|", 2);
                OVERRIDES.put(id, new OverrideEntry(unescape(parts[0]), parts.length > 1 ? unescape(parts[1]) : ""));
            }
        } catch (IOException e) { System.err.println("[Mod Rename] Could not read config: " + e); }
    }

    static void save() {
        Properties p = new Properties();
        OVERRIDES.forEach((id, value) -> p.setProperty(id, escape(value.name) + "|" + escape(value.iconPath)));
        try { Files.createDirectories(configFile.getParent());
            try (var out = Files.newOutputStream(configFile)) { p.store(out, "Mod Rename local overrides"); }
        } catch (IOException e) { System.err.println("[Mod Rename] Could not save config: " + e); }
    }

    private static String escape(String s) { return s.replace("\\", "\\\\").replace("|", "\\p").replace("\n", "\\n"); }
    private static String unescape(String s) { return s.replace("\\n", "\n").replace("\\p", "|").replace("\\\\", "\\"); }

    record OverrideEntry(String name, String iconPath) {}

    static class EditorScreen extends Screen {
        private TextFieldWidget modId, customName, iconPath;
        private String status = "Enter a mod ID, then set its display name and optional PNG path.";

        protected EditorScreen() { super(Text.literal("Mod Rename")); }

        @Override protected void init() {
            int left = width / 2 - 150;
            modId = new TextFieldWidget(textRenderer, left, 55, 300, 20, Text.literal("Mod ID"));
            modId.setPlaceholder(Text.literal("example: sodium"));
            customName = new TextFieldWidget(textRenderer, left, 100, 300, 20, Text.literal("Display name"));
            customName.setPlaceholder(Text.literal("My custom name"));
            iconPath = new TextFieldWidget(textRenderer, left, 145, 300, 20, Text.literal("PNG icon path"));
            iconPath.setPlaceholder(Text.literal("C:/Users/You/Pictures/icon.png"));
            addDrawableChild(modId); addDrawableChild(customName); addDrawableChild(iconPath);
            addDrawableChild(ButtonWidget.builder(Text.literal("Load saved override"), b -> loadFields())
                    .dimensions(left, 180, 145, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Save override"), b -> saveFields())
                    .dimensions(left + 155, 180, 145, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Reset override"), b -> reset())
                    .dimensions(left, 210, 145, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                    .dimensions(left + 155, 210, 145, 20).build());
        }

        private void loadFields() {
            OverrideEntry e = OVERRIDES.get(modId.getText().trim());
            if (e == null) { status = "No saved override for that ID."; return; }
            customName.setText(e.name); iconPath.setText(e.iconPath); status = "Loaded saved override.";
        }
        private void saveFields() {
            String id = modId.getText().trim();
            if (id.isEmpty()) { status = "Enter a mod ID first."; return; }
            boolean found = FabricLoader.getInstance().getAllMods().stream().anyMatch(m -> m.getMetadata().getId().equals(id));
            if (!found) { status = "That mod ID is not installed. Check the ID and try again."; return; }
            OVERRIDES.put(id, new OverrideEntry(customName.getText(), iconPath.getText().trim()));
            ModRename.save(); status = "Saved locally for " + id + ".";
        }
        private void reset() {
            String id = modId.getText().trim();
            if (OVERRIDES.remove(id) != null) { ModRename.save(); status = "Override removed."; }
            else status = "No override to reset.";
        }
        @Override public void render(net.minecraft.client.gui.DrawContext context, int mouseX, int mouseY, float delta) {
            renderBackground(context, mouseX, mouseY, delta);
            context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 25, 0xFFFFFF);
            context.drawTextWithShadow(textRenderer, "Installed mods:", width / 2 - 150, 39, 0xAAAAAA);
            context.drawTextWithShadow(textRenderer, "Mod ID", width / 2 - 150, 44, 0xFFFFFF);
            context.drawTextWithShadow(textRenderer, "Display name", width / 2 - 150, 89, 0xFFFFFF);
            context.drawTextWithShadow(textRenderer, "Icon PNG path (saved for future icon support)", width / 2 - 150, 134, 0xFFFFFF);
            super.render(context, mouseX, mouseY, delta);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal(status), width / 2, 245, 0xFFFFFF);
            int y = 265;
            for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                if (y > height - 15) break;
                String id = mod.getMetadata().getId();
                String name = mod.getMetadata().getName();
                OverrideEntry e = OVERRIDES.get(id);
                String line = id + "  —  " + (e == null || e.name.isBlank() ? name : e.name);
                context.drawTextWithShadow(textRenderer, line, width / 2 - 150, y, 0xBBBBBB);
                y += 12;
            }
        }

        @Override public boolean shouldPause() { return false; }
    }
}
