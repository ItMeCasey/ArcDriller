package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.beam.BeamMath;
import com.itmecasey.arcdriller.beam.Vec;
import com.itmecasey.arcdriller.block.WirelessChargerBlock;
import com.itmecasey.arcdriller.block.WirelessChargerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The arcs over a wireless charger that is charging, and the thin one to each player it charges. */
public final class ChargerArcs {
    private static final Set<WirelessChargerBlockEntity> SEEN = Collections.newSetFromMap(new IdentityHashMap<>());

    private ChargerArcs() {
    }

    public static void track(WirelessChargerBlockEntity charger) {
        SEEN.add(charger);
    }

    public static void render(PoseStack poseStack, MultiBufferSource.BufferSource buffers, Vec3 camera, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        SEEN.removeIf(charger -> charger.isRemoved() || charger.getLevel() != minecraft.level);
        if (minecraft.level == null || SEEN.isEmpty()) {
            return;
        }
        double time = minecraft.level.getGameTime() + partialTick;
        for (WirelessChargerBlockEntity charger : SEEN) {
            var state = charger.getBlockState();
            BlockPos pos = charger.getBlockPos();
            if (!(state.getBlock() instanceof WirelessChargerBlock)
                    || state.getValue(WirelessChargerBlock.STATUS) != WirelessChargerBlock.Status.CHARGING
                    || Vec3.atCenterOf(pos).distanceToSqr(camera) > 96 * 96) {
                continue;
            }
            Vec crown = local(pos.getX() + 0.5, pos.getY() + 0.97, pos.getZ() + 0.5, camera);
            {
                BeamQuads quads = new BeamQuads(poseStack.last(), buffers.getBuffer(BeamPipeline.TYPE));
                int arc = 0;
                for (double x : new double[] {2.6 / 16, 13.4 / 16}) {
                    for (double z : new double[] {2.6 / 16, 13.4 / 16}) {
                        Vec cap = local(pos.getX() + x, pos.getY() + 10.2 / 16, pos.getZ() + z, camera);
                        bolt(quads, crown, cap, time, pos.asLong() + arc * 977L, arc++, 0.14, 1.0);
                    }
                }
                for (int id : charger.targets()) {
                    Entity player = minecraft.level.getEntity(id);
                    if (player == null) {
                        continue;
                    }
                    Vec3 at = player.getPosition(partialTick);
                    Vec to = local(at.x, at.y + player.getBbHeight() * 0.45, at.z, camera);
                    bolt(quads, crown, to, time, id * 341873L, arc++, 0.28, 0.75);
                }
                quads.glow(crown, BeamRenderer.ARC_GLOW, 0.42, 0.55);
            }
            buffers.endBatch(BeamPipeline.TYPE);
        }
    }

    private static void bolt(BeamQuads quads, Vec from, Vec to, double time, long seed, int index, double spread, double width) {
        double clock = time / 2.0 + index * 0.31;
        long strike = seed + (long) Math.floor(clock) * 31;
        double strength = 1.0 - 0.45 * (clock - Math.floor(clock));
        List<Vec> path = BeamMath.bolt(from, to, strike, 4, spread);
        quads.streak(path, BeamRenderer.ARC_GLOW, t -> 0.04 * width, 0.55 * strength, 0.006);
        quads.streak(path, BeamRenderer.ARC_CORE, t -> 0.011 * width, strength, 0.012);
    }

    private static Vec local(double x, double y, double z, Vec3 camera) {
        return new Vec(x - camera.x, y - camera.y, z - camera.z);
    }
}
