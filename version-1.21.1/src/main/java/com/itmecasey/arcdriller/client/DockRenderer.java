package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.beam.BeamMath;
import com.itmecasey.arcdriller.beam.Vec;
import com.itmecasey.arcdriller.block.ChargingStationBlock;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.item.ArcTool;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Lays the docked drill in the cradle and, while it charges, jumps arcs from the copper coils into it. */
public final class DockRenderer implements BlockEntityRenderer<ChargingStationBlockEntity> {
    private final ItemStack drill = new ItemStack(ModContent.DRILL);

    @Override
    public void render(ChargingStationBlockEntity station, float partialTicks, PoseStack poseStack, MultiBufferSource buffers,
            int light, int overlay) {
        BlockState block = station.getBlockState();
        if (!block.getValue(ChargingStationBlock.DOCKED)) {
            return;
        }
        Direction facing = block.getValue(ChargingStationBlock.FACING);
        float turn = 180.0F - facing.toYRot();
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(turn));
        // emitter to the front, rear resting higher against the back stop
        poseStack.translate(0.0F, 9.2F / 16.0F, -1.0F / 16.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-14.0F));
        // the drill is drawn as the plain drill; another tool, such as the rifle, is drawn as it is, with its chips
        ItemStack docked = station.drill();
        ItemStack shown = docked.getItem() instanceof ArcTool && !docked.is(ModContent.DRILL) ? docked : drill;
        float scale = shown.getItem() instanceof ArcTool tool ? tool.dockScale() : 0.85F;
        float shift = shown.getItem() instanceof ArcTool tool ? tool.dockShift() : 0.0F;
        poseStack.scale(scale, scale, scale);
        poseStack.translate(0.0F, 0.0F, -shift / 16.0F);
        Minecraft.getInstance().getItemRenderer().renderStatic(shown, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY,
                poseStack, buffers, station.getLevel(), 0);
        poseStack.popPose();

        if (block.getValue(ChargingStationBlock.CHARGING)) {
            BlockPos pos = station.getBlockPos();
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 corner = new Vec3(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            poseStack.pushPose();
            poseStack.translate(-corner.x, -corner.y, -corner.z);
            double time = station.getLevel().getGameTime() + partialTicks;
            arcs(new BeamQuads(poseStack.last(), buffers.getBuffer(BeamPipeline.TYPE)), corner, turn, time, pos.asLong());
            poseStack.popPose();
        }
    }

    private static void arcs(BeamQuads quads, Vec3 corner, float turn, double time, long seed) {
        for (int arc = 0; arc < 3; arc++) {
            double clock = time / (2.0 + arc * 0.6) + arc * 0.4;
            long strike = seed + (long) Math.floor(clock) * 31 + arc * 977L;
            double strength = 1.0 - 0.5 * (clock - Math.floor(clock));
            Random random = new Random(strike * 0x5DEECE66DL);
            double side = random.nextBoolean() ? 1.0 : -1.0;
            double[] ribs = {2.6, 4.9, 7.4, 9.6, 12.0};
            int rib = random.nextInt(ribs.length);
            double height = rib < 2 ? 8.7 : rib < 4 ? 10.7 : 13.0;
            Vec from = point(corner, turn, 8.0 + side * 5.0, height, ribs[rib]);
            double z = 3.5 + random.nextDouble() * 8.0;
            Vec to = point(corner, turn, 8.0 + side * 2.2, 8.5 + z * 0.2, z);
            List<Vec> bolt = BeamMath.bolt(from, to, strike, 4, 0.07);
            quads.streak(bolt, BeamRenderer.ARC_GLOW, t -> 0.028, 0.6 * strength, 0.004);
            quads.streak(bolt, BeamRenderer.ARC_CORE, t -> 0.006, strength, 0.008);
            quads.glow(from, BeamRenderer.ARC_GLOW, 0.06, 0.7 * strength);
            quads.glow(to, BeamRenderer.ARC_CORE, 0.035, 0.9 * strength);
        }
    }

    /** A point given in the model's sixteenths, as seen with the front to the north, relative to the camera. */
    private static Vec point(Vec3 corner, float turn, double x, double y, double z) {
        Vec3 local = new Vec3(x / 16.0 - 0.5, y / 16.0, z / 16.0 - 0.5).yRot((float) Math.toRadians(turn));
        return new Vec(corner.x + 0.5 + local.x, corner.y + local.y, corner.z + 0.5 + local.z);
    }
}
