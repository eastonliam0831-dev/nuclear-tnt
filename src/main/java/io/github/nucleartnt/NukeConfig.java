package io.github.nucleartnt;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** All user settings. Saved as config/nuclear_tnt.json. */
public final class NukeConfig {

    // ------------------------------------------------------------------ enums

    /** "Texture" = which particle sprite is used for a layer of the nuke. */
    public enum Tex {
        DUST("Colored Dust", null),
        FLAME("Flame", () -> ParticleTypes.FLAME),
        SMALL_FLAME("Small Flame", () -> ParticleTypes.SMALL_FLAME),
        SOUL_FLAME("Soul Flame", () -> ParticleTypes.SOUL_FIRE_FLAME),
        LAVA("Lava", () -> ParticleTypes.LAVA),
        LARGE_SMOKE("Large Smoke", () -> ParticleTypes.LARGE_SMOKE),
        SMOKE("Smoke", () -> ParticleTypes.SMOKE),
        COSY_SMOKE("Campfire Smoke", () -> ParticleTypes.CAMPFIRE_COSY_SMOKE),
        SIGNAL_SMOKE("Signal Smoke", () -> ParticleTypes.CAMPFIRE_SIGNAL_SMOKE),
        CLOUD("Cloud", () -> ParticleTypes.CLOUD),
        POOF("Poof", () -> ParticleTypes.POOF),
        ASH("Ash", () -> ParticleTypes.ASH),
        END_ROD("End Rod", () -> ParticleTypes.END_ROD),
        ELECTRIC_SPARK("Electric Spark", () -> ParticleTypes.ELECTRIC_SPARK),
        EXPLOSION("Explosion", () -> ParticleTypes.EXPLOSION),
        GLOW("Glow", () -> ParticleTypes.GLOW);

        public final String label;
        private final Supplier<ParticleOptions> supplier;

        Tex(String label, Supplier<ParticleOptions> supplier) {
            this.label = label;
            this.supplier = supplier;
        }

        public boolean isDust() {
            return supplier == null;
        }

        public ParticleOptions get() {
            return supplier.get();
        }
    }

    /** "Model" = overall 3D shape of the nuke. */
    public enum Model {
        //      label                 stem   ground dome   capW  capThick stemLen stemW  lift  underFlat
        CLASSIC("Classic Mushroom",   true,  true,  false, 1.00, 0.60,    1.00,   1.00,  0.0,  0.55),
        RINGED("Ringed Mushroom",     true,  true,  false, 1.20, 0.50,    1.20,   0.90,  0.0,  0.60),
        AIRBURST("Airburst Fireball", false, false, false, 0.90, 0.90,    0.00,   1.00,  1.4,  0.00),
        DOME("Surface Dome",          false, true,  true,  1.30, 0.80,    0.00,   1.00,  0.0,  0.00),
        PILLAR("Tall Pillar",         true,  true,  false, 0.55, 0.50,    1.90,   0.70,  0.0,  0.40);

        public final String label;
        public final boolean hasStem, groundDefault, dome;
        public final double capW, capThick, stemLen, stemW, lift, underFlat;

        Model(String label, boolean hasStem, boolean groundDefault, boolean dome,
              double capW, double capThick, double stemLen, double stemW, double lift, double underFlat) {
            this.label = label;
            this.hasStem = hasStem;
            this.groundDefault = groundDefault;
            this.dome = dome;
            this.capW = capW;
            this.capThick = capThick;
            this.stemLen = stemLen;
            this.stemW = stemW;
            this.lift = lift;
            this.underFlat = underFlat;
        }

        /** Whether the condensation ring is on by default for this model. */
        public boolean ringDefault() {
            return this == RINGED;
        }
    }

    public enum RingMode { AUTO, ON, OFF }

    // --------------------------------------------------------------- settings

    // General
    public boolean enabled = true;
    public double scale = 1.0;
    public Model model = Model.CLASSIC;
    public double duration = 14.0;          // seconds
    public double density = 1.0;
    public double maxDistance = 256.0;      // blocks, effects further away than this are skipped
    public int maxActive = 3;
    public double minSeparation = 5.0;      // blocks, ignore TNT that blows up right next to a fresh nuke
    public double previewDistance = 60.0;

    // Shape
    public double capWidth = 1.0;
    public double capThickness = 1.0;
    public double stemLength = 1.0;
    public double stemWidth = 1.0;
    public double lumpiness = 0.6;
    public double underside = 0.5;
    public RingMode ringMode = RingMode.AUTO;
    public boolean groundFire = true;
    public boolean shockwave = true;
    public boolean smoke = true;
    public double heightOffset = 0.0;

    // Textures
    public Tex capTex = Tex.DUST;
    public Tex stemTex = Tex.DUST;
    public Tex groundTex = Tex.DUST;
    public Tex shockTex = Tex.CLOUD;
    public Tex ringTex = Tex.DUST;
    public Tex smokeTex = Tex.LARGE_SMOKE;
    public Tex flashTex = Tex.DUST;
    public double particleSize = 1.0;
    public boolean extraFlames = true;
    public boolean sparks = true;

    // Colors
    public int fireColor = 0xFF6A10;
    public int smokeColor = 0x3A3A3A;
    public double cooling = 0.8;

    // Animation
    public double spin = 1.5;               // degrees per tick
    public double rotation = 0.0;           // degrees
    public boolean randomRotation = true;
    public double tilt = 0.0;               // degrees
    public double tiltDirection = 0.0;      // degrees
    public double riseSpeed = 1.0;
    public double roll = 1.0;
    public double twist = 1.0;
    public double shockSpeed = 1.0;

    // ------------------------------------------------------------ persistence

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static NukeConfig instance;

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("nuclear_tnt.json");
    }

    public static NukeConfig get() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static void load() {
        NukeConfig loaded = null;
        try {
            Path p = path();
            if (Files.exists(p)) {
                loaded = GSON.fromJson(Files.readString(p), NukeConfig.class);
            }
        } catch (Exception e) {
            System.err.println("[Nuclear TNT] Could not read config, using defaults: " + e);
        }
        instance = loaded != null ? loaded : new NukeConfig();
        instance.sanitize();
        save();
    }

    public static void save() {
        try {
            Files.writeString(path(), GSON.toJson(get()));
        } catch (Exception e) {
            System.err.println("[Nuclear TNT] Could not save config: " + e);
        }
    }

    public static void reset() {
        instance = new NukeConfig();
        save();
    }

    /** Independent copy so a running nuke is not changed by the menu mid-animation. */
    public NukeConfig copy() {
        NukeConfig c = GSON.fromJson(GSON.toJson(this), NukeConfig.class);
        c.sanitize();
        return c;
    }

    private void sanitize() {
        NukeConfig d = new NukeConfig();
        if (model == null) model = d.model;
        if (ringMode == null) ringMode = d.ringMode;
        if (capTex == null) capTex = d.capTex;
        if (stemTex == null) stemTex = d.stemTex;
        if (groundTex == null) groundTex = d.groundTex;
        if (shockTex == null) shockTex = d.shockTex;
        if (ringTex == null) ringTex = d.ringTex;
        if (smokeTex == null) smokeTex = d.smokeTex;
        if (flashTex == null) flashTex = d.flashTex;
        scale = Math.max(0.1, Math.min(10.0, scale));
        duration = Math.max(3.0, Math.min(60.0, duration));
        density = Math.max(0.05, Math.min(100.0, density));
        maxActive = Math.max(1, Math.min(20, maxActive));
        particleSize = Math.max(0.2, Math.min(4.0, particleSize));
        riseSpeed = Math.max(0.1, Math.min(5.0, riseSpeed));
        shockSpeed = Math.max(0.1, Math.min(5.0, shockSpeed));
        fireColor &= 0xFFFFFF;
        smokeColor &= 0xFFFFFF;
    }
}
