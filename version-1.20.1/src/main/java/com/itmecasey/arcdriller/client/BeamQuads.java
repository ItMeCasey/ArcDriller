package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.beam.Vec;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/**
 * Additive, soft-edged quads that always face the camera. All points are relative to the camera, so the camera is at the
 * origin. Colors are 0xRRGGBB; brightness fades to nothing at the edges.
 */
public final class BeamQuads {
    private final PoseStack.Pose pose;
    private final VertexConsumer buffer;

    public BeamQuads(PoseStack.Pose pose, VertexConsumer buffer) {
        this.pose = pose;
        this.buffer = buffer;
    }

    /**
     * A glowing ribbon along a path.
     *
     * @param width  half width in blocks at t (0 to 1 along the path)
     * @param alpha  brightness at t
     * @param toward how far to pull the ribbon toward the camera, so a thin core sorts in front of its own halo
     */
    public void ribbon(List<Vec> points, int rgb, DoubleUnaryOperator width, DoubleUnaryOperator alpha, double toward) {
        int count = points.size();
        Vec[] center = new Vec[count];
        Vec[] side = new Vec[count];
        for (int i = 0; i < count; i++) {
            Vec point = points.get(i);
            Vec along = points.get(Math.min(i + 1, count - 1)).sub(points.get(Math.max(i - 1, 0)));
            center[i] = point.sub(point.normalize().scale(toward));
            side[i] = along.cross(point).normalize();
        }
        for (int i = 0; i < count - 1; i++) {
            double t0 = i / (double) (count - 1);
            double t1 = (i + 1) / (double) (count - 1);
            Vec s0 = side[i].scale(width.applyAsDouble(t0));
            Vec s1 = side[i + 1].scale(width.applyAsDouble(t1));
            int a0 = channel(alpha.applyAsDouble(t0));
            int a1 = channel(alpha.applyAsDouble(t1));
            quad(center[i].sub(s0), rgb, 0, center[i], rgb, a0, center[i + 1], rgb, a1, center[i + 1].sub(s1), rgb, 0);
            quad(center[i], rgb, a0, center[i].add(s0), rgb, 0, center[i + 1].add(s1), rgb, 0, center[i + 1], rgb, a1);
        }
    }

    /**
     * A jagged bolt, drawn segment by segment so sharp corners neither pinch nor tear. Segments overlap a little, which
     * leaves a bright knot at each kink.
     */
    public void streak(List<Vec> points, int rgb, DoubleUnaryOperator width, double alpha, double toward) {
        int count = points.size();
        int bright = channel(alpha);
        for (int i = 0; i < count - 1; i++) {
            Vec a = points.get(i);
            Vec b = points.get(i + 1);
            a = a.sub(a.normalize().scale(toward));
            b = b.sub(b.normalize().scale(toward));
            double w0 = width.applyAsDouble(i / (double) (count - 1));
            double w1 = width.applyAsDouble((i + 1) / (double) (count - 1));
            Vec along = b.sub(a).normalize();
            Vec side = along.cross(a.lerp(b, 0.5)).normalize();
            a = a.sub(along.scale(w0 * 0.35));
            b = b.add(along.scale(w1 * 0.35));
            Vec s0 = side.scale(w0);
            Vec s1 = side.scale(w1);
            quad(a.sub(s0), rgb, 0, a, rgb, bright, b, rgb, bright, b.sub(s1), rgb, 0);
            quad(a, rgb, bright, a.add(s0), rgb, 0, b.add(s1), rgb, 0, b, rgb, bright);
        }
    }

    /** A soft round glow. */
    public void glow(Vec at, int rgb, double radius, double alpha) {
        Vec toCamera = at.scale(-1).normalize();
        Vec helper = Math.abs(toCamera.y()) > 0.95 ? new Vec(1, 0, 0) : new Vec(0, 1, 0);
        Vec right = toCamera.cross(helper).normalize().scale(radius);
        Vec up = right.cross(toCamera);
        Vec middle = at.add(toCamera.scale(0.02));
        int bright = channel(alpha);
        int slices = 16;
        for (int i = 0; i < slices; i += 2) {
            Vec a = rim(middle, right, up, i, slices);
            Vec b = rim(middle, right, up, i + 1, slices);
            Vec c = rim(middle, right, up, i + 2, slices);
            quad(middle, rgb, bright, a, rgb, 0, b, rgb, 0, c, rgb, 0);
        }
    }

    private static Vec rim(Vec middle, Vec right, Vec up, int i, int slices) {
        double angle = i * Math.PI * 2.0 / slices;
        return middle.add(right.scale(Math.cos(angle))).add(up.scale(Math.sin(angle)));
    }

    private static int channel(double value) {
        return (int) Math.round(com.itmecasey.arcdriller.Java17.clamp(value, 0.0, 1.0) * 255.0);
    }

    /** Both windings, since the pipeline culls back faces and only one of the two is ever drawn. */
    private void quad(Vec a, int ca, int aa, Vec b, int cb, int ab, Vec c, int cc, int ac, Vec d, int cd, int ad) {
        vertex(a, ca, aa);
        vertex(b, cb, ab);
        vertex(c, cc, ac);
        vertex(d, cd, ad);
        vertex(d, cd, ad);
        vertex(c, cc, ac);
        vertex(b, cb, ab);
        vertex(a, ca, aa);
    }

    private void vertex(Vec v, int rgb, int alpha) {
        buffer.vertex(pose.pose(), (float) v.x(), (float) v.y(), (float) v.z())
                .color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alpha).endVertex();
    }
}
