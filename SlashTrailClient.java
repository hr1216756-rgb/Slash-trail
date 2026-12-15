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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/**
 * Port addon Bedrock "Slash Trail". Versi Bedrock menggambar pita (ribbon mesh) dari posisi bilah;
 * di Java versi ini menyusun partikel bertekstur di sepanjang bilah selama ayunan.
 */
public class SlashTrailClient implements ClientModInitializer {
    public static final String MOD_ID = "slash_trail";
    public static SimpleParticleType TRAIL;

    @Override
    public void onInitializeClient() {
        Config.load();
        TRAIL = FabricParticleTypes.simple();
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, Identifier.fromNamespaceAndPath(MOD_ID, "slash_trail"), TRAIL);
        ParticleProviderRegistry.getInstance().register(TRAIL, TrailParticle.Provider::new);
        ClientTickEvents.END_CLIENT_TICK.register(SlashTrailClient::tick);
    }

    private static void tick(Minecraft mc) {
        if (!Config.enabled || mc.level == null || mc.isPaused()) return;
        for (Player p : mc.level.players()) {
            if (!p.swinging || p.swingingArm != InteractionHand.MAIN_HAND) continue;
            if (Config.swordsOnly && !p.getMainHandItem().is(ItemTags.SWORDS)) continue;
            if (p == mc.player && mc.options.getCameraType().isFirstPerson() && !Config.firstPerson) continue;
            for (int s = 1; s <= Config.substeps; s++) {
                spawnSlice(mc, p, p.getAttackAnim(s / (float) Config.substeps));
            }
        }
    }

    /** Hitung posisi bilah untuk progres ayunan [0..1] memakai rumus animasi serang vanilla, lalu sebar partikel. */
    private static void spawnSlice(Minecraft mc, Player p, float prog) {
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
            mc.level.addParticle(TRAIL, hx + bx * d, hy + by * d, hz + bz * d, 0.0, 0.0, 0.0);
        }
    }

    private static void rotate(double[] v, double cs, double sn) {
        double r = v[0] * cs + v[2] * sn;
        double fwd = v[2] * cs - v[0] * sn;
        v[0] = r;
        v[2] = fwd;
    }
}
