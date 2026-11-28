package io.github.nucleartnt;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * In-game settings screen, opened through Mod Menu. Plain vanilla widgets, so no extra
 * config library is needed. Settings are saved when the screen is closed.
 */
public class NukeConfigScreen extends Screen {
    private static final String[] PAGES = {"General", "Shape", "Textures", "Colors", "Animation"};
    private static int lastPage = 0;

    private record Palette(String name, int fire, int smoke) {
    }

    private static final Palette[] PALETTES = {
            new Palette("Classic Orange", 0xFF6A10, 0x3A3A3A),
            new Palette("Hellfire Red", 0xE01808, 0x2A1010),
            new Palette("Golden", 0xFFC020, 0x40382A),
            new Palette("Toxic Green", 0x6AE020, 0x2F3A2A),
            new Palette("Plasma Blue", 0x30A0FF, 0x25303A),
            new Palette("Soul Cyan", 0x30E0E0, 0x1E3030),
            new Palette("Violet", 0xA040FF, 0x2E2438),
            new Palette("Ashen White", 0xD0D0D0, 0x505050)
    };
    private static int paletteIndex = 0;

    private final Screen parent;
    private int slot;

    public NukeConfigScreen(Screen parent) {
        super(Component.literal("Nuclear TNT"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        slot = 0;
        NukeConfig c = NukeConfig.get();
        int cx = this.width / 2;

        addRenderableOnly(new StringWidget(0, 8, this.width, 9, this.getTitle(), this.font));

        int tabW = 72;
        int start = cx - (PAGES.length * (tabW + 2)) / 2;
        for (int i = 0; i < PAGES.length; i++) {
            final int idx = i;
            Button tab = Button.builder(Component.literal(PAGES[i]), b -> {
                lastPage = idx;
                this.rebuildWidgets();
            }).bounds(start + i * (tabW + 2), 24, tabW, 20).build();
            tab.active = i != lastPage;
            addRenderableWidget(tab);
        }

        switch (lastPage) {
            case 0 -> pageGeneral(c);
            case 1 -> pageShape(c);
            case 2 -> pageTextures(c);
            case 3 -> pageColors(c);
            default -> pageAnimation(c);
        }

        int by = this.height - 26;
        addRenderableWidget(Button.builder(Component.literal("Preview Nuke"), b -> {
            NukeConfig.save();
            if (this.minecraft != null) {
                this.minecraft.setScreenAndShow(null);
                NukeManager.spawnPreview(this.minecraft);
            }
        }).bounds(cx - 155, by, 100, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Reset Defaults"), b -> {
            NukeConfig.reset();
            this.rebuildWidgets();
        }).bounds(cx - 50, by, 100, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                .bounds(cx + 55, by, 100, 20).build());
    }

    @Override
    public void onClose() {
        NukeConfig.save();
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(parent);
        }
    }

    // ------------------------------------------------------------------- pages

    private void pageGeneral(NukeConfig c) {
        toggle("Enabled", () -> c.enabled, v -> c.enabled = v);
        cycle("Model", NukeConfig.Model.values(), () -> c.model, v -> c.model = v, m -> m.label);
        slider("Scale", 0.25, 6.0, c.scale, "%.2f", v -> c.scale = v);
        slider("Duration (s)", 3, 40, c.duration, "%.0f", v -> c.duration = v);
        slider("Particle Density", 0.1, 25.0, c.density, "%.1f", v -> c.density = v);
        slider("Max Distance", 32, 512, c.maxDistance, "%.0f", v -> c.maxDistance = v);
        slider("Max Active Nukes", 1, 12, c.maxActive, "%.0f", v -> c.maxActive = (int) Math.round(v));
        slider("Min Separation", 0, 16, c.minSeparation, "%.1f", v -> c.minSeparation = v);
        slider("Preview Distance", 20, 150, c.previewDistance, "%.0f", v -> c.previewDistance = v);
    }

    private void pageShape(NukeConfig c) {
        slider("Cap Width", 0.4, 2.5, c.capWidth, "%.2f", v -> c.capWidth = v);
        slider("Cap Thickness", 0.3, 2.5, c.capThickness, "%.2f", v -> c.capThickness = v);
        slider("Stem Length", 0.2, 2.5, c.stemLength, "%.2f", v -> c.stemLength = v);
        slider("Stem Width", 0.3, 3.0, c.stemWidth, "%.2f", v -> c.stemWidth = v);
        slider("Lumpiness", 0, 1, c.lumpiness, "%.2f", v -> c.lumpiness = v);
        slider("Underside Flatness", 0, 1, c.underside, "%.2f", v -> c.underside = v);
        slider("Height Offset", -8, 16, c.heightOffset, "%.1f", v -> c.heightOffset = v);
        cycle("Condensation Ring", NukeConfig.RingMode.values(), () -> c.ringMode, v -> c.ringMode = v,
                v -> v.name().charAt(0) + v.name().substring(1).toLowerCase());
        toggle("Ground Fire", () -> c.groundFire, v -> c.groundFire = v);
        toggle("Shockwave Ring", () -> c.shockwave, v -> c.shockwave = v);
        toggle("Smoke", () -> c.smoke, v -> c.smoke = v);
    }

    private void pageTextures(NukeConfig c) {
        NukeConfig.Tex[] t = NukeConfig.Tex.values();
        cycle("Cap", t, () -> c.capTex, v -> c.capTex = v, x -> x.label);
        cycle("Stem", t, () -> c.stemTex, v -> c.stemTex = v, x -> x.label);
        cycle("Ground Fire", t, () -> c.groundTex, v -> c.groundTex = v, x -> x.label);
        cycle("Shockwave", t, () -> c.shockTex, v -> c.shockTex = v, x -> x.label);
        cycle("Ring", t, () -> c.ringTex, v -> c.ringTex = v, x -> x.label);
        cycle("Smoke", t, () -> c.smokeTex, v -> c.smokeTex = v, x -> x.label);
        cycle("Flash", t, () -> c.flashTex, v -> c.flashTex = v, x -> x.label);
        slider("Particle Size", 0.3, 3.0, c.particleSize, "%.2f", v -> c.particleSize = v);
        toggle("Extra Flames", () -> c.extraFlames, v -> c.extraFlames = v);
        toggle("Flash Sparks", () -> c.sparks, v -> c.sparks = v);
    }

    private void pageColors(NukeConfig c) {
        Button palette = Button.builder(Component.literal("Palette: " + PALETTES[paletteIndex].name()), b -> {
            paletteIndex = (paletteIndex + 1) % PALETTES.length;
            c.fireColor = PALETTES[paletteIndex].fire();
            c.smokeColor = PALETTES[paletteIndex].smoke();
            this.rebuildWidgets();
        }).bounds(nextX(), nextY(), 150, 20).build();
        addRenderableWidget(palette);
        slider("Fire to Ash Cooling", 0, 1, c.cooling, "%.2f", v -> c.cooling = v);

        slider("Fire Red", 0, 255, (c.fireColor >> 16) & 255, "%.0f",
                v -> c.fireColor = (c.fireColor & 0x00FFFF) | ((int) Math.round(v) << 16));
        slider("Smoke Red", 0, 255, (c.smokeColor >> 16) & 255, "%.0f",
                v -> c.smokeColor = (c.smokeColor & 0x00FFFF) | ((int) Math.round(v) << 16));
        slider("Fire Green", 0, 255, (c.fireColor >> 8) & 255, "%.0f",
                v -> c.fireColor = (c.fireColor & 0xFF00FF) | ((int) Math.round(v) << 8));
        slider("Smoke Green", 0, 255, (c.smokeColor >> 8) & 255, "%.0f",
                v -> c.smokeColor = (c.smokeColor & 0xFF00FF) | ((int) Math.round(v) << 8));
        slider("Fire Blue", 0, 255, c.fireColor & 255, "%.0f",
                v -> c.fireColor = (c.fireColor & 0xFFFF00) | (int) Math.round(v));
        slider("Smoke Blue", 0, 255, c.smokeColor & 255, "%.0f",
                v -> c.smokeColor = (c.smokeColor & 0xFFFF00) | (int) Math.round(v));
    }

    private void pageAnimation(NukeConfig c) {
        slider("Spin (deg/tick)", -8, 8, c.spin, "%.1f", v -> c.spin = v);
        slider("Rotation (deg)", 0, 360, c.rotation, "%.0f", v -> c.rotation = v);
        toggle("Random Rotation", () -> c.randomRotation, v -> c.randomRotation = v);
        slider("Tilt (deg)", 0, 45, c.tilt, "%.0f", v -> c.tilt = v);
        slider("Tilt Direction", 0, 360, c.tiltDirection, "%.0f", v -> c.tiltDirection = v);
        slider("Rise Speed", 0.3, 3.0, c.riseSpeed, "%.2f", v -> c.riseSpeed = v);
        slider("Cap Roll", 0, 3, c.roll, "%.2f", v -> c.roll = v);
        slider("Stem Twist", 0, 3, c.twist, "%.2f", v -> c.twist = v);
        slider("Shockwave Speed", 0.3, 3.0, c.shockSpeed, "%.2f", v -> c.shockSpeed = v);
    }

    // ----------------------------------------------------------------- widgets

    private int nextX() {
        return this.width / 2 - 155 + (slot % 2) * 160;
    }

    private int nextY() {
        int y = 58 + (slot / 2) * 22;
        slot++;
        return y;
    }

    private void toggle(String label, BooleanSupplier getter, Consumer<Boolean> setter) {
        int x = (this.width / 2 - 155 + (slot % 2) * 160);
        int y = nextY();
        addRenderableWidget(Button.builder(toggleText(label, getter.getAsBoolean()), b -> {
            boolean v = !getter.getAsBoolean();
            setter.accept(v);
            b.setMessage(toggleText(label, v));
        }).bounds(x, y, 150, 20).build());
    }

    private static Component toggleText(String label, boolean v) {
        return Component.literal(label + ": " + (v ? "ON" : "OFF"));
    }

    private <T> void cycle(String label, T[] values, Supplier<T> getter, Consumer<T> setter,
                           Function<T, String> name) {
        int x = (this.width / 2 - 155 + (slot % 2) * 160);
        int y = nextY();
        addRenderableWidget(Button.builder(Component.literal(label + ": " + name.apply(getter.get())), b -> {
            int cur = 0;
            for (int i = 0; i < values.length; i++) {
                if (values[i] == getter.get()) {
                    cur = i;
                    break;
                }
            }
            T next = values[(cur + 1) % values.length];
            setter.accept(next);
            b.setMessage(Component.literal(label + ": " + name.apply(next)));
        }).bounds(x, y, 150, 20).build());
    }

    private void slider(String label, double min, double max, double current, String fmt, DoubleConsumer setter) {
        int x = (this.width / 2 - 155 + (slot % 2) * 160);
        int y = nextY();
        addRenderableWidget(new ConfigSlider(x, y, 150, 20, label, min, max, current, fmt, setter));
    }

    private static final class ConfigSlider extends AbstractSliderButton {
        private final String label;
        private final double min, max;
        private final String fmt;
        private final DoubleConsumer setter;

        ConfigSlider(int x, int y, int w, int h, String label, double min, double max, double current,
                     String fmt, DoubleConsumer setter) {
            super(x, y, w, h, Component.empty(), (Math.max(min, Math.min(max, current)) - min) / (max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.fmt = fmt;
            this.setter = setter;
            updateMessage();
        }

        private double actual() {
            return min + this.value * (max - min);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(label + ": " + String.format(fmt, actual())));
        }

        @Override
        protected void applyValue() {
            setter.accept(actual());
        }
    }
}
