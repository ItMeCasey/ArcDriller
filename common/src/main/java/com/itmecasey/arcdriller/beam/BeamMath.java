package com.itmecasey.arcdriller.beam;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The shapes of the beam. Every path runs from the drill ({@code from}, t = 0) to the block ({@code to}, t = 1). */
public final class BeamMath {
    private BeamMath() {
    }

    /** Two unit vectors at right angles to the beam and to each other. */
    public static Vec[] frame(Vec from, Vec to) {
        Vec axis = to.sub(from).normalize();
        Vec helper = Math.abs(axis.y()) > 0.95 ? new Vec(1, 0, 0) : new Vec(0, 1, 0);
        Vec side = axis.cross(helper).normalize();
        return new Vec[] {side, side.cross(axis).normalize()};
    }

    /** 0 at both ends, 1 along most of the middle: keeps waves and arcs attached to the drill and the block. */
    public static double envelope(double t) {
        double edge = Math.min(t, 1.0 - t) / 0.2;
        if (edge >= 1.0) {
            return 1.0;
        }
        return edge <= 0.0 ? 0.0 : edge * edge * (3.0 - 2.0 * edge);
    }

    /**
     * A point on a wave of the plasma stream. The crests travel toward the drill as {@code time} grows, which reads as the
     * block's matter being pulled back.
     *
     * @param waves     crests per block of length
     * @param amplitude how far the stream swings, in blocks
     */
    public static Vec wave(Vec from, Vec to, double t, double time, double waves, double amplitude, double speed, double phase) {
        Vec[] frame = frame(from, to);
        double angle = t * to.sub(from).length() * waves * Math.PI * 2.0 + time * speed + phase;
        double reach = amplitude * envelope(t);
        return from.lerp(to, t)
                .add(frame[0].scale(Math.sin(angle) * reach))
                .add(frame[1].scale(Math.sin(angle * 0.63 + 1.7) * reach * 0.6));
    }

    /**
     * A jagged lightning path made by midpoint displacement: {@code 2^generations + 1} points, the ends exactly on
     * {@code from} and {@code to}. The same seed gives the same bolt.
     */
    public static List<Vec> bolt(Vec from, Vec to, long seed, int generations, double spread) {
        Random random = new Random(seed);
        Vec[] frame = frame(from, to);
        List<Vec> points = new ArrayList<>(List.of(from, to));
        double offset = spread;
        for (int g = 0; g < generations; g++) {
            List<Vec> next = new ArrayList<>(points.size() * 2);
            for (int i = 0; i < points.size() - 1; i++) {
                Vec a = points.get(i);
                Vec b = points.get(i + 1);
                next.add(a);
                next.add(a.lerp(b, 0.5)
                        .add(frame[0].scale((random.nextDouble() * 2.0 - 1.0) * offset))
                        .add(frame[1].scale((random.nextDouble() * 2.0 - 1.0) * offset)));
            }
            next.add(points.getLast());
            points = next;
            offset *= 0.62;
        }
        return points;
    }

    /**
     * Side branches of a bolt: each leaves a point of {@code main}, heads roughly on toward the block and off to one side,
     * and ends in the air.
     */
    public static List<List<Vec>> forks(List<Vec> main, long seed, int count, double reach) {
        Random random = new Random(seed * 31 + 7);
        Vec axis = main.getLast().sub(main.getFirst()).normalize();
        Vec[] frame = frame(main.getFirst(), main.getLast());
        List<List<Vec>> forks = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Vec start = main.get(2 + random.nextInt(main.size() - 4));
            double angle = random.nextDouble() * Math.PI * 2.0;
            double length = reach * (0.5 + random.nextDouble() * 0.5);
            Vec end = start.add(axis.scale(length * 0.8))
                    .add(frame[0].scale(Math.cos(angle) * length * 0.6))
                    .add(frame[1].scale(Math.sin(angle) * length * 0.6));
            forks.add(bolt(start, end, seed + i * 7919L, 3, length * 0.22));
        }
        return forks;
    }
}
