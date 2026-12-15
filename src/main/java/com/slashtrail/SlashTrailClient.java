package com.slashtrail;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * Port addon Bedrock "Slash Trail". Versi Bedrock menggambar pita (ribbon mesh) dari posisi bilah;
 * di Java versi ini menyusun partikel bertekstur (ribbon.png asli) di sepanjang bilah selama ayunan.
 */
public class SlashTrailClient implements ClientModInitializer {
    public static final String MOD_ID = "slash_trail";
    public static SimpleParticleType TRAIL;

    /** Lama ayunan serangan (tick). Default vanilla 6. */
    private static final int SWING_TICKS = 6;
    /** Jendela progres ayunan yang merekam jejak; sama dengan v.nc>.015 && v.nc<.88 di animasi Bedrock. */
    private static final float ATTACK_MIN = 0.015f;
    private static final float ATTACK_MAX = 0.88f;
    private static final Map<Integer, Integer> SWING_AGE = new HashMap<>();

    @Override
    public void onInitializeClient() {
        Config.load();
        SwingProbe.init();
        TRAIL = FabricParticleTypes.simple();
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, Identifier.fromNamespaceAndPath(MOD_ID, "slash_trail"), TRAIL);
        ParticleProviderRegistry.getInstance().register(TRAIL, TrailParticle.Provider::new);
        ClientTickEvents.END_CLIENT_TICK.register(SlashTrailClient::tick);
    }

    private static void tick(Minecraft mc) {
        if (!Config.enabled || mc.level == null || mc.isPaused()) return;
        for (Player p : mc.level.players()) {
            int id = p.getId();
            if (!SwingProbe.isSwinging(p)) {
                SWING_AGE.remove(id);
                continue;
            }
            int age = SWING_AGE.merge(id, 1, Integer::sum) - 1;   // 0 pada tick pertama ayunan
            if (age >= SWING_TICKS) continue;
            if (Config.swordsOnly && !p.getMainHandItem().is(ItemTags.SWORDS)) continue;
            boolean firstPerson = p == mc.player && mc.options.getCameraType().isFirstPerson();
            if (firstPerson && !Config.firstPerson) continue;
            float scale = firstPerson ? Config.firstPersonScale : 1.0f;
            for (int s = 1; s <= Config.substeps; s++) {
                float prog = (age + s / (float) Config.substeps) / SWING_TICKS;
                if (prog < ATTACK_MIN || prog > ATTACK_MAX) continue;
                spawnSlice(mc, p, prog, scale);
            }
        }
    }

    /** Hitung posisi bilah untuk progres ayunan [0..1] memakai rumus animasi serang vanilla, lalu sebar partikel. Skala ukuran dititipkan lewat parameter kecepatan X. */
    private static void spawnSlice(Minecraft mc, Player p, float prog, float scale) {
        double side = p.getMainArm() == HumanoidArm.RIGHT ? 1.0 : -1.0;
        double yaw = Math.toRadians(p.getYRot());
        double pitch = Math.toRadians(p.getXRot());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);     // maju
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);    // kanan pemain

        // sudut lengan (rumus HumanoidModel.setupAttackAnimation)
        double f = 1.0 - Math.pow(1.0 - prog, 4);
        double f1 = Math.sin(f * Math.PI);
        double f2 = Math.sin(prog * Math.PI) * -(pitch - 0.7) * 0.75;
        double theta = -0.314 - (f1 * 1.2 + f2);

        // vektor lokal (samping tangan, atas, depan)
        double[] arm = {0.0, -Math.cos(theta), -Math.sin(theta)};
        double[] blade = {0.0, -Math.sin(theta), Math.cos(theta)};

        // sapuan menyamping dari sisi tangan ke sisi berlawanan
        double psi = Mth.lerp(prog, Config.sweepStart, Config.sweepEnd);
        double cs = Math.cos(psi), sn = Math.sin(psi);
        rotate(arm, cs, sn);
        rotate(blade, cs, sn);

        double sx = p.getX() + rx * 0.32 * side;
        double sy = p.getY() + (p.isCrouching() ? 1.1 : 1.38);
        double sz = p.getZ() + rz * 0.32 * side;

        double hx = sx + (rx * side * arm[0] + fx * arm[2]) * Config.armLength;
        double hy = sy + arm[1] * Config.armLength;
        double hz = sz + (rz * side * arm[0] + fz * arm[2]) * Config.armLength;

        double bx = rx * side * blade[0] + fx * blade[2];
        double by = blade[1];
        double bz = rz * side * blade[0] + fz * blade[2];

        for (int i = 0; i < Config.density; i++) {
            double d = Config.bladeStart + Config.bladeLength * i / (double) (Config.density - 1);
            mc.level.addParticle(TRAIL, hx + bx * d, hy + by * d, hz + bz * d, scale, 0.0, 0.0);
        }
    }

    private static void rotate(double[] v, double cs, double sn) {
        double r = v[0] * cs + v[2] * sn;
        double fwd = v[2] * cs - v[0] * sn;
        v[0] = r;
        v[2] = fwd;
    }

    /**
     * Di 26.3 data ayunan LivingEntity dipindah ke swingState (private), jadi dibaca lewat refleksi.
     * Kalau nama berubah lagi, daftar anggota "swing" dicetak ke log (latest.log) untuk diagnosis.
     */
    static final class SwingProbe {
        private static Method direct;
        private static Field stateField;
        private static Method stateMethod;
        private static Field stateBool;
        private static boolean ready;

        static void init() {
            Class<?> c = LivingEntity.class;
            direct = method(c, "isSwinging");
            if (direct == null) {
                stateField = field(c, "swingState");
                if (stateField != null) {
                    Class<?> sc = stateField.getType();
                    stateMethod = method(sc, "isSwinging");
                    if (stateMethod == null) stateMethod = method(sc, "isActive");
                    if (stateMethod == null) stateMethod = method(sc, "isRunning");
                    if (stateMethod == null) stateBool = field(sc, "swinging");
                    if (stateMethod == null && stateBool == null) stateBool = field(sc, "active");
                }
            }
            ready = direct != null || stateMethod != null || stateBool != null;
            System.out.println("[SlashTrail] deteksi ayunan " + (ready ? "OK" : "GAGAL - kirim baris [SlashTrail] di bawah ke pembuat mod"));
            if (!ready) dump(c);
        }

        static boolean isSwinging(LivingEntity e) {
            if (!ready) return false;
            try {
                if (direct != null) return (Boolean) direct.invoke(e);
                Object st = stateField.get(e);
                if (st == null) return false;
                if (stateMethod != null) return (Boolean) stateMethod.invoke(st);
                return stateBool.getBoolean(st);
            } catch (Throwable t) {
                return false;
            }
        }

        private static Method method(Class<?> start, String name) {
            for (Class<?> k = start; k != null && k != Object.class; k = k.getSuperclass()) {
                for (Method m : k.getDeclaredMethods()) {
                    if (m.getName().equals(name) && m.getParameterCount() == 0
                            && (m.getReturnType() == boolean.class || m.getReturnType() == Boolean.class)) {
                        m.setAccessible(true);
                        return m;
                    }
                }
            }
            return null;
        }

        private static Field field(Class<?> start, String name) {
            for (Class<?> k = start; k != null && k != Object.class; k = k.getSuperclass()) {
                try {
                    Field f = k.getDeclaredField(name);
                    f.setAccessible(true);
                    return f;
                } catch (NoSuchFieldException ignored) {
                }
            }
            return null;
        }

        private static void dump(Class<?> c) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getName().toLowerCase().contains("swing"))
                    System.out.println("[SlashTrail] field " + f.getName() + " : " + f.getType().getName());
            }
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().toLowerCase().contains("swing"))
                    System.out.println("[SlashTrail] method " + m);
            }
            for (Class<?> n : c.getDeclaredClasses()) {
                if (n.getSimpleName().toLowerCase().contains("swing")) {
                    System.out.println("[SlashTrail] class " + n.getName());
                    for (Field f : n.getDeclaredFields()) System.out.println("[SlashTrail]   field " + f.getName() + " : " + f.getType().getName());
                    for (Method m : n.getDeclaredMethods()) System.out.println("[SlashTrail]   method " + m);
                }
            }
        }
    }
}
