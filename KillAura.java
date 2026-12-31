package dev.wrench.module.combat;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import dev.wrench.core.setting.BoolSetting;
import dev.wrench.core.setting.ModeSetting;
import dev.wrench.core.setting.NumberSetting;
import dev.wrench.rotation.RotationEngine;
import dev.wrench.rotation.RotationMath;
import dev.wrench.rotation.RotationMath.Rot;
import dev.wrench.util.EntityKind;
import dev.wrench.util.FriendManager;
import dev.wrench.util.TargetFilter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.ThreadLocalRandom;

public final class KillAura extends Module {
    public static final String[] PRESETS = {"Legit-ish", "Balanced", "Rage"};

    // targeting
    private final NumberSetting range = add(new NumberSetting("Range", 3.0, 2.0, 6.0, 0.1));
    private final ModeSetting priority = add(new ModeSetting("Priority", "Distance", "Distance", "Health", "Angle"));
    private final NumberSetting fov = add(new NumberSetting("FOV", 180, 30, 360, 5));
    private final ModeSetting targets = add(new ModeSetting("Targets", "Players", TargetFilter.OPTIONS));
    private final BoolSetting invisible = add(new BoolSetting("Invisible", false));
    private final BoolSetting ignoreFriends = add(new BoolSetting("Ignore friends", true));
    private final BoolSetting walls = add(new BoolSetting("Through walls", false));
    private final BoolSetting keepTarget = add(new BoolSetting("Keep target", true));

    // timing
    private final ModeSetting timing = add(new ModeSetting("Timing", "Cooldown", "Cooldown", "CPS"));
    private final NumberSetting cooldown = add(new NumberSetting("Cooldown", 0.95, 0.5, 1.0, 0.01));
    private final NumberSetting cpsMin = add(new NumberSetting("CPS min", 8, 1, 20, 1));
    private final NumberSetting cpsMax = add(new NumberSetting("CPS max", 12, 1, 20, 1));
    private final BoolSetting swing = add(new BoolSetting("Swing hand", true));
    private final BoolSetting pauseUsing = add(new BoolSetting("Pause while eating", true));

    // rotation
    private final ModeSetting rotMode = add(new ModeSetting("Rotation", "Humanized", "Off", "Instant", "Smooth", "Humanized"));
    private final BoolSetting silent = add(new BoolSetting("Silent", false));
    private final ModeSetting aimPoint = add(new ModeSetting("Aim point", "Closest", "Eyes", "Body", "Closest"));
    private final NumberSetting speed = add(new NumberSetting("Turn speed", 30, 5, 180, 1));
    private final NumberSetting ease = add(new NumberSetting("Ease", 0.35, 0.1, 1.0, 0.05));
    private final NumberSetting jitter = add(new NumberSetting("Jitter", 0.4, 0.0, 3.0, 0.1));
    private final BoolSetting gcd = add(new BoolSetting("GCD snap", true));
    private final NumberSetting hitAngle = add(new NumberSetting("Hit angle", 12, 1, 90, 1));

    private LivingEntity target;
    private boolean aimed;
    private long nextAttackAt;

    public KillAura() {
        super("KillAura", Category.COMBAT, GLFW.GLFW_KEY_R);
        cooldown.visibleWhen(() -> timing.is("Cooldown"));
        cpsMin.visibleWhen(() -> timing.is("CPS"));
        cpsMax.visibleWhen(() -> timing.is("CPS"));
        silent.visibleWhen(() -> !rotMode.is("Off"));
        aimPoint.visibleWhen(() -> !rotMode.is("Off"));
        speed.visibleWhen(() -> rotMode.is("Smooth") || rotMode.is("Humanized"));
        ease.visibleWhen(() -> rotMode.is("Humanized"));
        jitter.visibleWhen(() -> rotMode.is("Humanized"));
        gcd.visibleWhen(() -> !rotMode.is("Off"));
        hitAngle.visibleWhen(() -> !rotMode.is("Off"));
    }

    public LivingEntity getTarget() { return target; }

    @Override public String suffix() { return rotMode.get() + (silent.on() && !rotMode.is("Off") ? " silent" : ""); }

    /** Preset values are starting points and are not calibrated against any particular server. */
    public void applyPreset(String name) {
        switch (name) {
            case "Legit-ish" -> {
                range.set(3.0); fov.set(120.0); walls.set(false);
                timing.set("Cooldown"); cooldown.set(0.95);
                rotMode.set("Humanized"); silent.set(false); aimPoint.set("Closest");
                speed.set(22.0); ease.set(0.30); jitter.set(0.5); gcd.set(true); hitAngle.set(10.0);
            }
            case "Balanced" -> {
                range.set(3.2); fov.set(180.0); walls.set(false);
                timing.set("Cooldown"); cooldown.set(0.92);
                rotMode.set("Smooth"); silent.set(true); aimPoint.set("Closest");
                speed.set(55.0); jitter.set(0.3); gcd.set(true); hitAngle.set(15.0);
            }
            case "Rage" -> {
                range.set(4.2); fov.set(360.0); walls.set(true);
                timing.set("CPS"); cpsMin.set(12.0); cpsMax.set(16.0);
                rotMode.set("Instant"); silent.set(true); aimPoint.set("Body");
                gcd.set(true); hitAngle.set(30.0);
            }
            default -> { }
        }
    }

    @Override
    protected void onDisable() {
        target = null;
        aimed = false;
        RotationEngine.clearSilent();
    }

    @Override
    public void onPreTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        ClientWorld w = mc.world;
        aimed = false;
        if (p == null || w == null || mc.currentScreen != null || (pauseUsing.on() && p.isUsingItem())) {
            target = null;
            RotationEngine.clearSilent();
            return;
        }

        target = selectTarget(p, w);
        if (target == null || rotMode.is("Off")) {
            RotationEngine.clearSilent();
            aimed = target != null;
            return;
        }

        Vec3d eye = p.getEyePos();
        Vec3d point = aimPointOf(target, eye);
        Rot base = currentRotation(p);
        Rot goal = new Rot(
                RotationMath.yawTo(point.x - eye.x, point.z - eye.z),
                RotationMath.pitchTo(point.x - eye.x, point.y - eye.y, point.z - eye.z));

        RotationMath.Mode mode = switch (rotMode.get()) {
            case "Instant" -> RotationMath.Mode.INSTANT;
            case "Smooth" -> RotationMath.Mode.SMOOTH;
            default -> RotationMath.Mode.HUMANIZED;
        };
        Rot next = RotationMath.step(base, goal, mode, speed.f(), ease.f(), jitter.f(), ThreadLocalRandom.current());
        if (gcd.on()) {
            next = RotationMath.snapToGrid(base, next, RotationMath.gcdStep(mc.options.getMouseSensitivity().getValue()));
        }

        if (silent.on()) {
            RotationEngine.setSilent(next.yaw(), next.pitch());
        } else {
            RotationEngine.clearSilent();
            p.setYaw(next.yaw());
            p.setPitch(next.pitch());
        }
        aimed = RotationMath.error(next, goal) <= hitAngle.f();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || target == null || !aimed || mc.interactionManager == null || mc.currentScreen != null) return;
        if (!target.isAlive() || !timingReady(p)) return;

        mc.interactionManager.attackEntity(p, target);
        if (swing.on()) p.swingHand(Hand.MAIN_HAND);
        scheduleNext();
    }

    private boolean timingReady(ClientPlayerEntity p) {
        if (timing.is("Cooldown")) return p.getAttackCooldownProgress(0.5f) >= cooldown.f();
        return System.currentTimeMillis() >= nextAttackAt;
    }

    private void scheduleNext() {
        double lo = Math.min(cpsMin.d(), cpsMax.d());
        double hi = Math.max(cpsMin.d(), cpsMax.d());
        double cps = lo + (hi - lo) * ThreadLocalRandom.current().nextDouble();
        nextAttackAt = System.currentTimeMillis() + (long) (1000.0 / Math.max(1.0, cps));
    }

    private Rot currentRotation(ClientPlayerEntity p) {
        Rot s = silent.on() ? RotationEngine.silentOrNull() : null;
        return s != null ? s : new Rot(p.getYaw(), p.getPitch());
    }

    private LivingEntity selectTarget(ClientPlayerEntity p, ClientWorld w) {
        Vec3d eye = p.getEyePos();
        double rSq = range.d() * range.d();
        Rot look = currentRotation(p);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;

        for (Entity e : w.getEntities()) {
            if (!(e instanceof LivingEntity le) || !isValid(p, le)) continue;
            double dSq = squaredDistanceToBox(eye, le.getBoundingBox());
            if (dSq > rSq) continue;

            Vec3d point = aimPointOf(le, eye);
            double angle = RotationMath.error(look, new Rot(
                    RotationMath.yawTo(point.x - eye.x, point.z - eye.z),
                    RotationMath.pitchTo(point.x - eye.x, point.y - eye.y, point.z - eye.z)));
            if (angle > fov.d() / 2.0) continue;
            if (!walls.on() && !hasLineOfSight(w, p, eye, point)) continue;
            if (keepTarget.on() && le == target) return le;

            double score = switch (priority.get()) {
                case "Health" -> le.getHealth() + dSq * 0.001;
                case "Angle" -> angle;
                default -> dSq;
            };
            if (score < bestScore) {
                best = le;
                bestScore = score;
            }
        }
        return best;
    }

    private boolean isValid(ClientPlayerEntity p, LivingEntity le) {
        if (le == p || !le.isAlive() || le.isSpectator() || le.getHealth() <= 0f) return false;
        if (le.isInvisible() && !invisible.on()) return false;
        if (ignoreFriends.on() && EntityKind.of(le) == EntityKind.PLAYER && FriendManager.isFriend(le.getName().getString())) return false;
return TargetFilter.kindAllowed(targets.get(), EntityKind.of(le));
    }

    private Vec3d aimPointOf(LivingEntity le, Vec3d eye) {
        Box b = le.getBoundingBox();
        return switch (aimPoint.get()) {
            case "Eyes" -> le.getEyePos();
            case "Body" -> b.getCenter();
            default -> {
                Vec3d c = new Vec3d(
                        Math.min(b.maxX, Math.max(b.minX, eye.x)),
                        Math.min(b.maxY, Math.max(b.minY, eye.y)),
                        Math.min(b.maxZ, Math.max(b.minZ, eye.z)));
                yield c.squaredDistanceTo(eye) < 1e-6 ? b.getCenter() : c;
            }
        };
    }

    private static boolean hasLineOfSight(ClientWorld w, ClientPlayerEntity p, Vec3d from, Vec3d to) {
        RaycastContext ctx = new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p);
        return w.raycast(ctx).getType() == HitResult.Type.MISS;
    }

    static double squaredDistanceToBox(Vec3d p, Box b) {
        double dx = Math.max(Math.max(b.minX - p.x, 0.0), p.x - b.maxX);
        double dy = Math.max(Math.max(b.minY - p.y, 0.0), p.y - b.maxY);
        double dz = Math.max(Math.max(b.minZ - p.z, 0.0), p.z - b.maxZ);
        return dx * dx + dy * dy + dz * dz;
    }
}
