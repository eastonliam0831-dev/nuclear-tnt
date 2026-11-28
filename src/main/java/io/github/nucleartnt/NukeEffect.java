package io.github.nucleartnt;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/**
 * One running nuclear explosion. Every tick it emits vanilla particles that sketch a 3D mushroom
 * cloud (fireball cap, stem, ground fire, shockwave ring, condensation ring, smoke). Because it
 * only spawns local particles it works on any server.
 */
final class NukeEffect {
    private static final double TAU = Math.PI * 2.0;

    final double ox, oy, oz;
    final int total;
    int age;

    private final NukeConfig c;
    private final NukeConfig.Model m;
    private final Random rng = new Random();

    private final double baseY, yawBase, shear, shearCos, shearSin, spinRad;
    private final double sizeScale, capR, capT, stemH, stemR, shockMax, liftFinal, flat;
    private final boolean ringOn;
    private final int fire, core, ember, smokeCol, ringCol, flashCol;

    // per tick state
    private double curDens, curP, curG, curCool, curR, curT, curCy;

    NukeEffect(double x, double y, double z, NukeConfig cfg) {
        this.ox = x;
        this.oy = y;
        this.oz = z;
        this.c = cfg;
        this.m = cfg.model;

        double u = cfg.scale;
        this.baseY = y + cfg.heightOffset;
        this.total = Math.max(40, (int) (cfg.duration * 20.0));
        this.yawBase = Math.toRadians(cfg.rotation) + (cfg.randomRotation ? rng.nextDouble() * TAU : 0.0);
        this.spinRad = Math.toRadians(cfg.spin);
        this.shear = Math.tan(Math.toRadians(cfg.tilt));
        this.shearCos = Math.cos(Math.toRadians(cfg.tiltDirection));
        this.shearSin = Math.sin(Math.toRadians(cfg.tiltDirection));

        this.sizeScale = clamp(Math.sqrt(u), 0.8, 2.2) * cfg.particleSize;
        this.capR = 11.0 * u * m.capW * cfg.capWidth;
        this.capT = capR * m.capThick * cfg.capThickness;
        this.stemH = 24.0 * u * m.stemLen * cfg.stemLength;
        this.stemR = 4.0 * u * m.stemW * cfg.stemWidth;
        this.shockMax = 28.0 * u;
        this.liftFinal = stemH + capT * 0.55 + capR * m.lift;
        this.flat = clamp(m.underFlat + (cfg.underside - 0.5), 0.0, 0.9);

        this.ringOn = cfg.ringMode == NukeConfig.RingMode.ON
                || (cfg.ringMode == NukeConfig.RingMode.AUTO && m.ringDefault());

        this.fire = cfg.fireColor;
        this.core = lerp(fire, 0xFFF2B0, 0.6);
        this.ember = scaleColor(fire, 0.30);
        this.smokeCol = cfg.smokeColor;
        this.ringCol = lerp(fire, 0xFFE6A0, 0.65);
        this.flashCol = lerp(fire, 0xFFFFFF, 0.85);
    }

    /** @return true when finished. */
    boolean tick(ClientLevel lv, Minecraft mc) {
        age++;
        if (age >= total) {
            return true;
        }
        if (mc.player != null && mc.player.distanceToSqr(ox, oy, oz) > c.maxDistance * c.maxDistance) {
            return false;
        }

        curP = age / (double) total;
        double ta = age * c.riseSpeed / total;
        double fade = curP < 0.7 ? 1.0 : Math.max(0.0, 1.0 - (curP - 0.7) / 0.3);
        curDens = c.density * fade;
        curG = ease(clamp01(ta / 0.5));
        double rise = ease(clamp01(ta / 0.55));
        curCool = c.cooling * smooth(0.40, 1.0, curP);
        curR = capR * (0.22 + 0.78 * curG);
        curT = capT * (0.22 + 0.78 * curG);
        double drift = capR * 0.2 * clamp01((ta - 0.55) / 0.45);
        curCy = m.dome ? 0.0 : Math.max(liftFinal * rise, curT * 0.8) + drift;

        if (age <= 4) {
            flash(lv);
        }
        cap(lv);
        if (m.hasStem) {
            stem(lv);
        }
        if (c.groundFire && curP < 0.75) {
            groundFire(lv);
        }
        if (c.shockwave && curP < 0.4) {
            shockwave(lv);
        }
        if (ringOn && ta > 0.25 && curP < 0.8) {
            condensationRing(lv);
        }
        if (c.smoke && curP > 0.12) {
            smoke(lv);
        }
        return false;
    }

    // ------------------------------------------------------------------ layers

    private void flash(ClientLevel lv) {
        double r = capR * 0.5 * (age / 4.0);
        int n = (int) Math.round(140 * c.density);
        for (int i = 0; i < n; i++) {
            double cosT = rng.nextDouble() * 2 - 1;
            if (m.dome) cosT = Math.abs(cosT);
            double sinT = Math.sqrt(1 - cosT * cosT);
            double phi = rng.nextDouble() * TAU;
            double dx = sinT * Math.cos(phi), dz = sinT * Math.sin(phi);
            double rr = r * (0.6 + 0.4 * rng.nextDouble());
            double ly = capR * 0.2 + rr * cosT;
            if (ly < 0.2) ly = 0.2 - ly * 0.3;
            ParticleOptions o = opt(c.flashTex, bright(flashCol), 4.0);
            put(lv, o, rr * dx, ly, rr * dz, dx * 0.3, cosT * 0.3, dz * 0.3, false);
        }
        if (c.sparks) {
            int s = (int) Math.round(40 * c.density);
            for (int i = 0; i < s; i++) {
                double cosT = rng.nextDouble() * 2 - 1;
                if (m.dome) cosT = Math.abs(cosT);
                double sinT = Math.sqrt(1 - cosT * cosT);
                double phi = rng.nextDouble() * TAU;
                double sp = 0.4 + rng.nextDouble() * 0.6;
                put(lv, ParticleTypes.END_ROD, 0, capR * 0.2, 0,
                        sinT * Math.cos(phi) * sp, cosT * sp, sinT * Math.sin(phi) * sp, false);
            }
        }
    }

    private void cap(ClientLevel lv) {
        int n = (int) Math.round(90 * curDens * (0.35 + 0.65 * curG));
        double ang = yawBase + spinRad * age;
        double ca = Math.cos(ang), sa = Math.sin(ang);
        double swirl = spinRad * 0.25;

        for (int i = 0; i < n; i++) {
            double phi = rng.nextDouble() * TAU;
            double cosT = rng.nextDouble() * 2 - 1;
            if (m.dome) cosT = Math.abs(cosT);
            double sinT = Math.sqrt(1 - cosT * cosT);
            double dx = sinT * Math.cos(phi), dz = sinT * Math.sin(phi);

            double rx = dx * ca - dz * sa, rz = dx * sa + dz * ca;
            double nz = noise(rx * 2.4, cosT * 2.4, rz * 2.4 + age * 0.015);
            double lump = 1.0 + c.lumpiness * 0.32 * (nz - 0.5) * 2.0;
            boolean shell = rng.nextDouble() < 0.7;
            double rf = (shell ? 0.86 + 0.14 * rng.nextDouble() : Math.cbrt(rng.nextDouble()) * 0.86) * lump;

            double ex = curR * rf * dx, ez = curR * rf * dz, ey = curT * rf * cosT;
            if (cosT < 0) ey *= (1.0 - flat);
            double ly = curCy + ey;
            if (ly < 0.2) ly = 0.2 + Math.abs(ly) * 0.3;

            double heat = 0.30 + 0.45 * nz + 0.25 * (cosT + 1.0) * 0.5;
            int col = bright(fireGradient(heat, curCool));
            double size = 3.0 * (0.75 + 0.4 * rng.nextDouble());

            // roll (donut flow) + swirl, only visible on particle types that honor velocity
            double tx = curR * cosT * Math.cos(phi), ty = -curT * sinT, tz = curR * cosT * Math.sin(phi);
            double tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl < 1.0e-6) tl = 1.0;
            double rv = 0.05 * c.roll;
            double vx = tx / tl * rv - ez * swirl;
            double vy = ty / tl * rv + 0.01;
            double vz = tz / tl * rv + ex * swirl;

            put(lv, opt(c.capTex, col, size), ex, ly, ez, vx, vy, vz, true);

            if (c.extraFlames && i % 5 == 0) {
                put(lv, ParticleTypes.FLAME, ex, ly, ez, dx * 0.03, 0.02, dz * 0.03, true);
            }
        }
    }

    private void stem(ClientLevel lv) {
        double top = curCy - curT * 0.55;
        if (top <= 1.0) {
            return;
        }
        int n = (int) Math.round(40 * curDens);
        double swirl = spinRad * 1.2;
        for (int i = 0; i < n; i++) {
            double yf = Math.pow(rng.nextDouble(), 1.2);
            double y = yf * top;
            double flare = 1.0 + 1.6 * Math.pow(1.0 - yf, 3.0);
            double wob = 1.0 + 0.2 * Math.sin(y * 0.5 - age * 0.2);
            double nz = noise(y * 0.35, age * 0.02, yf * 3.0);
            double r = stemR * flare * wob * (0.9 + 0.3 * nz);
            double rho = r * (rng.nextDouble() < 0.65 ? 0.85 + 0.15 * rng.nextDouble() : Math.sqrt(rng.nextDouble()));
            double phi = rng.nextDouble() * TAU + c.twist * yf * 3.0;
            double x = rho * Math.cos(phi), z = rho * Math.sin(phi);

            double heat = 0.15 + 0.6 * (1.0 - yf) + 0.2 * nz;
            int col = bright(fireGradient(heat, curCool));
            double size = 3.0 * (0.75 + 0.4 * rng.nextDouble());

            put(lv, opt(c.stemTex, col, size), x, y, z,
                    -z * swirl * 0.2, 0.06, x * swirl * 0.2, true);
        }
    }

    private void groundFire(ClientLevel lv) {
        double gr = capR * 0.62 * (0.35 + 0.65 * curG);
        int n = (int) Math.round(25 * curDens);
        for (int i = 0; i < n; i++) {
            double phi = rng.nextDouble() * TAU;
            double nz = noise(Math.cos(phi) * 2.0, age * 0.02, Math.sin(phi) * 2.0);
            double r = gr * Math.sqrt(rng.nextDouble()) * (0.85 + 0.3 * nz);
            double x = r * Math.cos(phi), z = r * Math.sin(phi);
            double heat = 0.85 - 0.6 * (r / Math.max(gr, 0.001)) + 0.25 * nz;
            int col = bright(fireGradient(heat, curCool * 0.6));
            put(lv, opt(c.groundTex, col, 3.2 * (0.75 + 0.4 * rng.nextDouble())),
                    x, 0.3 + rng.nextDouble() * 1.4, z, 0, 0.04, 0, false);
        }
    }

    private void shockwave(ClientLevel lv) {
        double rad = shockMax * ease(clamp01(age * c.shockSpeed / (0.35 * total)));
        int n = (int) Math.round(22 * c.density);
        double width = 2.0 * Math.sqrt(c.scale);
        for (int i = 0; i < n; i++) {
            double phi = rng.nextDouble() * TAU;
            double r = rad - rng.nextDouble() * width;
            if (r < 0) r = 0;
            double dx = Math.cos(phi), dz = Math.sin(phi);
            int col = bright(lerp(ringCol, 0xFFFFFF, 0.3));
            put(lv, opt(c.shockTex, col, 3.0 * (0.75 + 0.4 * rng.nextDouble())),
                    r * dx, 0.3 + rng.nextDouble() * 1.5 * Math.sqrt(c.scale), r * dz,
                    dx * 0.18, 0.01, dz * 0.18, false);
        }
    }

    private void condensationRing(ClientLevel lv) {
        double rr = curR * 1.4;
        double ly = curCy - curT * 0.9;
        if (ly < 1.0) {
            return;
        }
        int n = (int) Math.round(25 * curDens);
        double jitter = 0.5 * Math.sqrt(c.scale);
        for (int i = 0; i < n; i++) {
            double phi = rng.nextDouble() * TAU;
            double dx = Math.cos(phi), dz = Math.sin(phi);
            double r = rr * (1.0 + 0.05 * (rng.nextDouble() - 0.5));
            int col = bright(ringCol);
            put(lv, opt(c.ringTex, col, 2.4 * (0.75 + 0.4 * rng.nextDouble())),
                    r * dx, ly + (rng.nextDouble() - 0.5) * 2 * jitter, r * dz,
                    dx * 0.04, 0.0, dz * 0.04, true);
        }
    }

    private void smoke(ClientLevel lv) {
        int n = (int) Math.round(15 * curDens);
        for (int i = 0; i < n; i++) {
            if (i % 2 == 0) {
                // rising from the top of the cap
                double phi = rng.nextDouble() * TAU;
                double cosT = rng.nextDouble() * 0.9 + 0.1;
                double sinT = Math.sqrt(1 - cosT * cosT);
                double ex = curR * sinT * Math.cos(phi), ez = curR * sinT * Math.sin(phi);
                put(lv, opt(c.smokeTex, bright(smokeCol), 3.0), ex, curCy + curT * cosT, ez,
                        0, 0.03, 0, true);
            } else {
                // dark skirt around the ground
                double phi = rng.nextDouble() * TAU;
                double r = capR * (0.3 + 0.7 * rng.nextDouble());
                put(lv, opt(c.smokeTex, bright(smokeCol), 3.0), r * Math.cos(phi), rng.nextDouble() * 2.0,
                        r * Math.sin(phi), 0, 0.03, 0, false);
            }
        }
    }

    // ----------------------------------------------------------------- helpers

    private ParticleOptions opt(NukeConfig.Tex tex, int rgb, double baseSize) {
        if (tex.isDust()) {
            float s = (float) clamp(baseSize * sizeScale, 0.2, 4.0);
            return new DustParticleOptions(rgb & 0xFFFFFF, s);
        }
        return tex.get();
    }

    private void put(ClientLevel lv, ParticleOptions o, double lx, double ly, double lz,
                     double vx, double vy, double vz, boolean tilt) {
        double x = lx, z = lz;
        if (tilt && shear != 0.0) {
            x += ly * shear * shearCos;
            z += ly * shear * shearSin;
        }
        lv.addAlwaysVisibleParticle(o, ox + x, baseY + ly, oz + z, vx, vy, vz);
    }

    private int fireGradient(double heat, double coolMix) {
        heat = clamp01(heat);
        int col = heat > 0.5 ? lerp(fire, core, (heat - 0.5) * 2.0) : lerp(ember, fire, heat * 2.0);
        if (coolMix > 0.0) {
            col = lerp(col, smokeCol, clamp01(coolMix * (0.6 + 0.4 * (1.0 - heat))));
        }
        return col;
    }

    private int bright(int col) {
        return scaleColor(col, 0.85 + 0.3 * rng.nextDouble());
    }

    private static int lerp(int a, int b, double t) {
        t = clamp01(t);
        int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static int scaleColor(int col, double f) {
        int r = (int) clamp(((col >> 16) & 255) * f, 0, 255);
        int g = (int) clamp(((col >> 8) & 255) * f, 0, 255);
        int b = (int) clamp((col & 255) * f, 0, 255);
        return (r << 16) | (g << 8) | b;
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    private static double clamp01(double v) {
        return clamp(v, 0.0, 1.0);
    }

    private static double ease(double x) {
        return 1.0 - Math.pow(1.0 - x, 2.4);
    }

    private static double smooth(double e0, double e1, double x) {
        double t = clamp01((x - e0) / (e1 - e0));
        return t * t * (3 - 2 * t);
    }

    /** Cheap smooth pseudo-noise in [0,1]. */
    private static double noise(double x, double y, double z) {
        double v = Math.sin(x * 1.7 + Math.sin(y * 1.3 + z * 0.9)) * 0.5
                + Math.sin(y * 2.1 + Math.sin(z * 1.7 + x * 1.1)) * 0.3
                + Math.sin(z * 1.9 + Math.sin(x * 1.4 + y * 0.8)) * 0.2;
        return 0.5 + 0.5 * v;
    }
}
