package com.freecampro;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

public class Freecam implements ClientModInitializer {
    public record Point(Vec3 pos, float yaw, float pitch) {}

    public static boolean active, sneakAtStart;
    public static Vec3 pos = Vec3.ZERO;
    public static float yaw, pitch;
    public static double speed = 12;           // blok/saniye
    public static double zoom = 1;

    private static Vec3 velocity = Vec3.ZERO;
    private static boolean smooth = true, orbit, playing, oldSmartCull;
    private static double orbitAngle, orbitRadius = 6, playTime;
    private static final List<Point> path = new ArrayList<>();
    private static long lastNanos;
    private static float lastHealth;
    private static Object level;

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("freecampro", "main"));
    private static KeyMapping toggleKey, zoomKey, smoothKey, orbitKey, addKey, playKey, clearKey;

    @Override
    public void onInitializeClient() {
        toggleKey = key("toggle", InputConstants.KEY_F6);
        zoomKey = key("zoom", InputConstants.KEY_C);
        smoothKey = key("smooth", InputConstants.KEY_K);
        orbitKey = key("orbit", InputConstants.KEY_O);
        addKey = key("add", InputConstants.KEY_B);
        playKey = key("play", InputConstants.KEY_N);
        clearKey = key("clear", InputConstants.KEY_DELETE);
        ClientTickEvents.END_CLIENT_TICK.register(Freecam::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("freecampro", "hud"), Freecam::hud);
    }

    private static KeyMapping key(String name, int code) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.freecampro." + name,
                InputConstants.Type.KEYBOARD, code, CATEGORY));
    }

    private static void tick(Minecraft mc) {
        if (mc.level != level) {
            disable();
            path.clear();
            level = mc.level;
        }
        if (mc.player == null) return;
        while (toggleKey.consumeClick()) {
            if (active) disable(); else enable(mc);
        }
        if (active) {
            // Hasar alınca veya ölünce otomatik kapan
            if (!mc.player.isAlive() || mc.player.getHealth() < lastHealth) {
                disable();
                say("Hasar aldın, freecam kapatıldı");
                return;
            }
            lastHealth = mc.player.getHealth();
        }
        while (smoothKey.consumeClick()) { smooth = !smooth; say("Yumuşak hareket: " + onOff(smooth)); }
        while (orbitKey.consumeClick()) if (active) { orbit = !orbit; playing = false; say("Yörünge: " + onOff(orbit)); }
        while (addKey.consumeClick()) if (active) {
            float y = yaw;
            if (!path.isEmpty()) {
                float prev = path.get(path.size() - 1).yaw();
                y = prev + (float) Math.IEEEremainder(yaw - prev, 360);
            }
            path.add(new Point(pos, y, pitch));
            say("Rota noktası " + path.size() + " eklendi");
        }
        while (playKey.consumeClick()) if (active) {
            if (path.size() < 2) say("En az 2 rota noktası gerekli");
            else { playing = !playing; orbit = false; playTime = 0; }
        }
        while (clearKey.consumeClick()) { path.clear(); playing = false; say("Rota temizlendi"); }
    }

    private static void enable(Minecraft mc) {
        pos = mc.player.getEyePosition();
        yaw = mc.player.getYRot();
        pitch = mc.player.getXRot();
        velocity = Vec3.ZERO;
        sneakAtStart = mc.player.isShiftKeyDown();
        lastHealth = mc.player.getHealth();
        oldSmartCull = mc.smartCull;
        mc.smartCull = false;                   // blok içindeyken görüntü bozulmasın
        lastNanos = System.nanoTime();
        active = true;
    }

    private static void disable() {
        if (!active) return;
        active = orbit = playing = false;
        Minecraft.getInstance().smartCull = oldSmartCull;
    }

    /** Her karede çağrılır: FPS'ten bağımsız akıcı hareket. */
    public static void update(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        double dt = Math.min((now - lastNanos) / 1e9, 0.1);
        lastNanos = now;
        if (mc.player == null || mc.isPaused()) return;

        if (playing) { follow(dt); return; }
        if (orbit) {
            orbitAngle += dt * speed / 25.0;
            Vec3 target = mc.player.getEyePosition(partialTick);
            pos = target.add(Math.cos(orbitAngle) * orbitRadius, 2, Math.sin(orbitAngle) * orbitRadius);
            Vec3 d = target.subtract(pos);
            yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
            return;
        }

        Vec3 wish = Vec3.ZERO;
        if (mc.gui.screen() == null) {
            var o = mc.options;
            double f = axis(o.keyUp, o.keyDown);
            double s = axis(o.keyLeft, o.keyRight);
            double v = axis(o.keyJump, o.keyShift);
            double r = Math.toRadians(yaw);
            wish = new Vec3(-Math.sin(r) * f + Math.cos(r) * s, v, Math.cos(r) * f + Math.sin(r) * s);
            if (wish.lengthSqr() > 0) wish = wish.normalize();
            wish = wish.scale(o.keySprint.isDown() ? speed * 3 : speed);
        }
        velocity = smooth ? velocity.lerp(wish, 1 - Math.exp(-6 * dt)) : wish;
        pos = pos.add(velocity.scale(dt));
    }

    private static double axis(KeyMapping plus, KeyMapping minus) {
        return (plus.isDown() ? 1 : 0) - (minus.isDown() ? 1 : 0);
    }

    /** Catmull-Rom eğrisiyle sinematik rota. */
    private static void follow(double dt) {
        playTime += dt;
        double t = playTime;
        for (int i = 0; i < path.size() - 1; i++) {
            Point a = path.get(Math.max(i - 1, 0)), b = path.get(i), c = path.get(i + 1),
                    d = path.get(Math.min(i + 2, path.size() - 1));
            double length = Math.max(1.0, b.pos().distanceTo(c.pos()) / speed);
            if (t <= length) {
                double u = t / length;
                pos = new Vec3(spline(a.pos().x, b.pos().x, c.pos().x, d.pos().x, u),
                        spline(a.pos().y, b.pos().y, c.pos().y, d.pos().y, u),
                        spline(a.pos().z, b.pos().z, c.pos().z, d.pos().z, u));
                yaw = (float) spline(a.yaw(), b.yaw(), c.yaw(), d.yaw(), u);
                pitch = Math.clamp((float) spline(a.pitch(), b.pitch(), c.pitch(), d.pitch(), u), -90f, 90f);
                return;
            }
            t -= length;
        }
        playing = false;
        velocity = Vec3.ZERO;
    }

    private static double spline(double a, double b, double c, double d, double t) {
        return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t
                + (3 * b - a - 3 * c + d) * t * t * t);
    }

    public static void scroll(double amount) {
        if (orbit) orbitRadius = Math.clamp(orbitRadius - amount, 2, 40);
        else speed = Math.clamp(speed * Math.pow(1.2, amount), 1, 150);
    }

    public static double updateZoom() {
        boolean held = Minecraft.getInstance().gui.screen() == null && zoomKey.isDown();
        zoom += ((held ? 0.25 : 1) - zoom) * 0.2;
        return zoom;
    }

    private static void hud(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!active || mc.gui.hud.isHidden() || mc.player == null) return;
        g.text(mc.font, String.format("FREECAM  %.1f %.1f %.1f", pos.x, pos.y, pos.z), 6, 6, 0xFF55FFFF, true);
        g.text(mc.font, String.format("Hız %.0f | Uzaklık %.0f | Rota %d%s", speed,
                pos.distanceTo(mc.player.position()), path.size(), playing ? " (oynuyor)" : ""), 6, 18, 0xFFFFFFFF, true);
    }

    private static String onOff(boolean b) { return b ? "açık" : "kapalı"; }

    private static void say(String text) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendOverlayMessage(Component.literal(text));
    }
}
