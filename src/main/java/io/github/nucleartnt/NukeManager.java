package io.github.nucleartnt;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.phys.Vec3;

/**
 * Detects TNT exploding on the client (no server support needed) and runs the nuke animations.
 *
 * A primed TNT counts down its fuse on the client as well and is removed when it reaches 0, so
 * "TNT entity removed with fuse <= 1" is a reliable client-side explosion signal. Entities that
 * merely leave render distance still have a long fuse left and are ignored.
 */
public final class NukeManager {
    private static final List<NukeEffect> ACTIVE = new ArrayList<>();
    private static ClientLevel lastLevel;

    private NukeManager() {
    }

    public static void init() {
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> onEntityUnload(entity, level));
        ClientTickEvents.END_CLIENT_TICK.register(NukeManager::tick);
    }

    private static void onEntityUnload(Entity entity, ClientLevel level) {
        if (!(entity instanceof PrimedTnt tnt)) {
            return;
        }
        NukeConfig cfg = NukeConfig.get();
        if (!cfg.enabled || tnt.getFuse() > 1) {
            return;
        }
        Entity.RemovalReason reason = tnt.getRemovalReason();
        if (reason != null && !reason.shouldDestroy()) {
            return;
        }
        spawn(tnt.getX(), tnt.getY(), tnt.getZ());
    }

    public static void spawn(double x, double y, double z) {
        NukeConfig cfg = NukeConfig.get();
        // Skip TNT cannons/duplicators that would stack dozens of nukes in one spot.
        for (NukeEffect e : ACTIVE) {
            double dx = e.ox - x, dy = e.oy - y, dz = e.oz - z;
            if (e.age < 60 && dx * dx + dy * dy + dz * dz < cfg.minSeparation * cfg.minSeparation) {
                return;
            }
        }
        while (ACTIVE.size() >= cfg.maxActive) {
            ACTIVE.remove(0);
        }
        ACTIVE.add(new NukeEffect(x, y, z, cfg.copy()));
    }

    /** Spawns a nuke in front of the player (used by the Preview button). */
    public static void spawnPreview(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            return;
        }
        NukeConfig cfg = NukeConfig.get();
        Vec3 look = mc.player.getLookAngle();
        double hx = look.x, hz = look.z;
        double len = Math.sqrt(hx * hx + hz * hz);
        if (len < 1.0e-4) {
            hx = 0;
            hz = 1;
            len = 1;
        }
        double d = cfg.previewDistance;
        ACTIVE.add(new NukeEffect(
                mc.player.getX() + hx / len * d,
                mc.player.getY(),
                mc.player.getZ() + hz / len * d,
                cfg.copy()));
    }

    private static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || level != lastLevel) {
            ACTIVE.clear();
            lastLevel = level;
        }
        if (level == null || mc.isPaused()) {
            return;
        }
        Iterator<NukeEffect> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (it.next().tick(level, mc)) {
                it.remove();
            }
        }
    }
}
