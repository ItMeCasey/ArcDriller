package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.Upgrades;
import com.itmecasey.arcdriller.beam.BeamMath;
import com.itmecasey.arcdriller.beam.Vec;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.DrillMining;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Draws every active drill's beam: a red plasma stream flowing back to the drill, cyan arcs jumping forward to the block,
 * glows where they strike, and the harvested items riding the stream home. A wide or tall cut adds arcs that dance over
 * its face, and the whole beam grows with the drill's tiers.
 */
public final class BeamRenderer {
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final int SEGMENTS = 40;
    private static final double WAVES = 0.42;
    private static final double AMPLITUDE = 0.16;
    private static final double SPEED = 0.55;

    private static final int PLASMA_HALO = 0x7A1FB8;
    private static final int PLASMA = 0xFF2E5C;
    private static final int PLASMA_CORE = 0xFFC9C0;
    static final int ARC_GLOW = 0x16B8E8;
    static final int ARC_CORE = 0xD8FFFF;
    /** More bolts than this turn into a solid sheet. */
    private static final int MAX_SIDE_BOLTS = 14;

    /** An addon's beam, drawn each frame with the drill's. */
    @FunctionalInterface
    public interface Layer {
        void submit(PoseStack poseStack, SubmitNodeCollector collector, Vec3 camera, float partialTick);
    }

    /** What an addon adds, once, while it starts on the client. */
    public static final List<Layer> LAYERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Set where the drill's beam and returning items are drawn by Arc Effects instead. Addon layers are drawn either way. */
    public static boolean external;
    /** Takes a harvest's returning items while {@link #external} is set. */
    public static java.util.function.Consumer<com.itmecasey.arcdriller.net.HarvestPayload> externalItems = payload -> {
    };

    private BeamRenderer() {
    }

    public static void submit(PoseStack poseStack, SubmitNodeCollector collector, Vec3 camera, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        for (Layer layer : LAYERS) {
            layer.submit(poseStack, collector, camera, partialTick);
        }
        double time = minecraft.level.getGameTime() + partialTick;
        if (external) {
            return;
        }
        for (Player player : minecraft.level.players()) {
            BlockHitResult block = target(player, partialTick);
            if (block == null) {
                continue;
            }
            Vec from = local(muzzle(player, partialTick), camera);
            // stop just short of the face, so the ends are not cut off by the block
            Vec3 face = Vec3.atLowerCornerOf(block.getDirection().getUnitVec3i());
            Vec to = local(block.getLocation().add(face.scale(0.03)), camera);
            long seed = player.getId() * 341873L;
            Upgrades upgrades = ArcDrillItem.upgrades(player.getUseItem());
            List<Vec> sides = faceOfCut(player, upgrades, block, camera);
            double power = upgrades.power();
            double spread = 1.0 + 0.14 * (Math.max(upgrades.width(), upgrades.height()) - 1);
            collector.submitCustomGeometry(poseStack, BeamPipeline.TYPE, (pose, buffer) -> {
                BeamQuads quads = new BeamQuads(pose, buffer);
                beam(quads, from, to, time, seed, spread, power);
                sideArcs(quads, from, sides, time, seed, power);
            });
        }
        items(poseStack, collector, camera, partialTick, time);
    }

    /** The block a player's running drill is aimed at, or null when there is no beam. */
    static BlockHitResult target(Player player, float partialTick) {
        if (!player.isUsingItem() || !player.getUseItem().is(ModContent.DRILL)
                || (!player.getAbilities().instabuild && ArcDrillItem.energy(player.getUseItem())
                < ArcDrillItem.upgrades(player.getUseItem()).energyPerBlock())) {
            return null;
        }
        HitResult hit = player.pick(ArcDrillItem.upgrades(player.getUseItem()).range(), partialTick, false);
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block : null;
    }

    /** The face of every block beside the targeted one that this cut will take, relative to the camera. */
    private static List<Vec> faceOfCut(Player player, Upgrades upgrades, BlockHitResult hit, Vec3 camera) {
        List<Vec> points = new ArrayList<>();
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i());
        for (Upgrades.Offset offset : upgrades.cut()) {
            if (offset.forward() != 0 || offset.right() == 0 && offset.up() == 0) {
                continue;
            }
            BlockPos at = DrillMining.place(hit.getBlockPos(), hit.getDirection(), player.getDirection(), offset);
            if (!player.level().getBlockState(at).isAir()) {
                points.add(local(Vec3.atCenterOf(at).add(normal.scale(0.53)), camera));
            }
        }
        return points;
    }

    /** One thinner bolt for each block beside the target, or for a patch of them when there are too many. */
    private static void sideArcs(BeamQuads quads, Vec from, List<Vec> face, double time, long seed, double power) {
        int bolts = Math.min(face.size(), MAX_SIDE_BOLTS);
        for (int i = 0; i < bolts; i++) {
            double clock = time / (1.6 + (i % 3) * 0.4) + i * 0.29;
            long strike = seed + (long) Math.floor(clock) * 31 + i * 7919L;
            double strength = 1.0 - 0.45 * (clock - Math.floor(clock));
            // each bolt keeps to its own stretch of the list, so they stay spread over the face
            int first = i * face.size() / bolts;
            int count = (i + 1) * face.size() / bolts - first;
            Random random = new Random(strike);
            Vec end = face.get(first + random.nextInt(count));
            double size = Math.min(1.0, end.sub(from).length() / 3.0);
            List<Vec> bolt = BeamMath.bolt(from, end, strike, 5, 0.22 * size);
            streak(quads, bolt, t -> taper(t) * (0.7 + 0.5 * power), strength * 0.85);
            quads.glow(end, ARC_GLOW, 0.2 + 0.1 * power, 0.7 * strength);
            quads.glow(end, ARC_CORE, 0.06, 0.95 * strength);
        }
    }

    private static void beam(BeamQuads quads, Vec from, Vec to, double time, long seed, double spread, double power) {
        // thin where it leaves the drill, so it does not swallow the first person view
        double flicker = 0.92 + 0.08 * Math.sin(time * 2.3);
        List<Vec> stream = stream(from, to, time, 0.0);
        List<Vec> second = stream(from, to, time, 2.4);
        quads.ribbon(stream, PLASMA_HALO, t -> 0.36 * taper(t) * flicker * (1.0 + (spread - 1.0) * t), t -> 0.6 * pulse(t, time), 0.0);
        quads.ribbon(stream, PLASMA, t -> 0.13 * taper(t) * flicker * (1.0 + (spread - 1.0) * t), t -> 0.9 * pulse(t, time), 0.004);
        quads.ribbon(stream, PLASMA_CORE, t -> 0.045 * taper(t) * (1.0 + (spread - 1.0) * t), t -> pulse(t, time), 0.008);
        quads.ribbon(second, PLASMA, t -> 0.08 * taper(t) * (1.0 + (spread - 1.0) * t), t -> 0.6 * pulse(t, time + 5), 0.002);

        arcs(quads, from, to, time, seed, power);
        quads.glow(to, PLASMA_HALO, 0.55 * flicker * spread, 0.7);
        quads.glow(to, ARC_GLOW, 0.3 * flicker * (1.0 + 0.8 * power), 0.75);
        quads.glow(to, ARC_CORE, 0.11, 0.95);
        quads.glow(from, ARC_GLOW, 0.07, 0.8);
    }

    /**
     * Two main bolts and a faint third, each jumping to a new shape on its own clock, brightest at the instant it strikes,
     * with short forks spitting off the sides.
     */
    private static void arcs(BeamQuads quads, Vec from, Vec to, double time, long seed, double power) {
        // short beams get smaller zigzags, or they turn into a knot
        double size = Math.min(1.0, to.sub(from).length() / 3.0);
        for (int arc = 0; arc < 3; arc++) {
            double period = 1.5 + arc * 0.45;
            double clock = time / period + arc * 0.37;
            long strike = seed + (long) Math.floor(clock) * 31 + arc * 977L;
            double strength = (1.0 - 0.45 * (clock - Math.floor(clock))) * (arc == 2 ? 0.55 : 1.0);
            double weight = (arc == 2 ? 0.6 : 1.0) * (1.0 + 0.8 * power);
            List<Vec> bolt = BeamMath.bolt(from, to, strike, 5, (0.26 + 0.07 * arc) * size);
            streak(quads, bolt, t -> taper(t) * weight, strength);
            Random random = new Random(strike);
            for (List<Vec> fork : BeamMath.forks(bolt, strike, arc == 2 ? 1 : 3, 0.75 * size)) {
                // forks thin to a point and fade
                streak(quads, fork, t -> (1.0 - 0.85 * t) * 0.65 * weight, strength * 0.8);
            }
            if (arc < 2) {
                Vec knot = bolt.get(6 + random.nextInt(bolt.size() - 12));
                quads.glow(knot, ARC_GLOW, 0.14, 0.7 * strength);
                quads.glow(knot, ARC_CORE, 0.045, 0.95 * strength);
            }
        }
    }

    private static void streak(BeamQuads quads, List<Vec> path, DoubleUnaryOperator width, double strength) {
        quads.streak(path, ARC_GLOW, t -> 0.05 * width.applyAsDouble(t), 0.55 * strength, 0.006);
        quads.streak(path, ARC_CORE, t -> 0.012 * width.applyAsDouble(t), strength, 0.012);
    }

    private static List<Vec> stream(Vec from, Vec to, double time, double phase) {
        List<Vec> points = new ArrayList<>(SEGMENTS + 1);
        for (int i = 0; i <= SEGMENTS; i++) {
            points.add(BeamMath.wave(from, to, i / (double) SEGMENTS, time, WAVES, AMPLITUDE, SPEED, phase));
        }
        return points;
    }

    private static double taper(double t) {
        return Math.min(1.0, 0.2 + t * 2.2);
    }

    /** Bright bands that run back toward the drill. */
    private static double pulse(double t, double time) {
        return 0.8 + 0.2 * Math.sin(t * 22.0 + time * 0.9);
    }

    private static void items(PoseStack poseStack, SubmitNodeCollector collector, Vec3 camera, float partialTick, double time) {
        Minecraft minecraft = Minecraft.getInstance();
        for (ReturningItems.Flight flight : ReturningItems.active(time)) {
            if (!(minecraft.level.getEntity(flight.playerId()) instanceof Player player)) {
                continue;
            }
            double progress = Math.clamp((time - flight.start()) / ReturningItems.TICKS, 0.0, 1.0);
            Vec from = local(muzzle(player, partialTick), camera);
            Vec to = local(Vec3.atCenterOf(flight.pos()), camera);
            // accelerate into the drill; the path runs from the drill to the block, so travel it backward
            Vec at = BeamMath.wave(from, to, 1.0 - progress * progress, time, WAVES, AMPLITUDE, SPEED, 0.0);
            float scale = (float) (1.9 - 1.3 * progress);
            ItemStackRenderState state = new ItemStackRenderState();
            minecraft.getItemModelResolver().updateForTopItem(state, flight.stack(), ItemDisplayContext.GROUND, minecraft.level, null, 0);
            poseStack.pushPose();
            poseStack.translate(at.x(), at.y(), at.z());
            poseStack.scale(scale, scale, scale);
            poseStack.mulPose(Axis.YP.rotationDegrees((float) (time * 25.0 % 360.0)));
            poseStack.translate(0.0F, -0.1F, 0.0F);
            state.submit(poseStack, collector, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    /** Where the drill's emitter is in the world. The held item is drawn separately, so this is matched by eye. */
    public static Vec3 muzzle(Player player, float partialTick) {
        return muzzle(player, player.getUsedItemHand(), partialTick);
    }

    /** The same for the item in a given hand, which a shot that is not held down needs. */
    public static Vec3 muzzle(Player player, InteractionHand hand, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean firstPerson = player == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        double sign = arm == HumanoidArm.RIGHT ? 1.0 : -1.0;
        Vec3 look = player.getViewVector(partialTick);
        float yaw = player.getViewYRot(partialTick) * ((float) Math.PI / 180.0F);
        Vec3 right = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
        Vec3 up = right.cross(look);
        Vec3 eye = player.getEyePosition(partialTick);
        if (!firstPerson) {
            return eye.add(look.scale(1.05)).add(right.scale(0.14 * sign)).add(up.scale(-0.3));
        }
        // the hand is always drawn at 70 degrees, so shift the point sideways to line up under any field of view
        double spread = Math.tan(Math.toRadians(minecraft.options.fov().get() / 2.0)) / Math.tan(Math.toRadians(35.0));
        return eye.add(look.scale(0.995)).add(right.scale(0.56 * sign * spread)).add(up.scale(-0.395 * spread));
    }

    public static Vec local(Vec3 world, Vec3 camera) {
        return new Vec(world.x - camera.x, world.y - camera.y, world.z - camera.z);
    }
}
