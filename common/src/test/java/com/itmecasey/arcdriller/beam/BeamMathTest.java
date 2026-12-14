package com.itmecasey.arcdriller.beam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class BeamMathTest {
    private static final Vec FROM = new Vec(1, 2, 3);
    private static final Vec TO = new Vec(6, 2, 3);

    @Test
    void wavesAndBoltsStayAttachedAtBothEnds() {
        for (double t : new double[] {0.0, 1.0}) {
            Vec point = BeamMath.wave(FROM, TO, t, 7.3, 0.5, 0.3, 0.4, 1.0);
            assertEquals(0.0, point.sub(FROM.lerp(TO, t)).length(), 1.0e-9);
        }
        List<Vec> bolt = BeamMath.bolt(FROM, TO, 42L, 4, 0.3);
        assertEquals(17, bolt.size());
        assertEquals(FROM, bolt.getFirst());
        assertEquals(TO, bolt.getLast());
        assertEquals(bolt, BeamMath.bolt(FROM, TO, 42L, 4, 0.3));
    }

    @Test
    void forksLeaveFromTheMainBolt() {
        List<Vec> main = BeamMath.bolt(FROM, TO, 7L, 5, 0.3);
        List<List<Vec>> forks = BeamMath.forks(main, 7L, 4, 0.8);
        assertEquals(4, forks.size());
        for (List<Vec> fork : forks) {
            assertTrue(main.contains(fork.getFirst()));
            assertTrue(fork.getLast().sub(fork.getFirst()).length() <= 0.8 * 1.2);
        }
    }

    @Test
    void wavesTravelTowardTheDrill() {
        double waves = 0.5;
        double speed = 0.4;
        double dt = 0.25;
        // the same swing is found closer to the drill a moment later
        double shift = speed * dt / (TO.sub(FROM).length() * waves * Math.PI * 2.0);
        double before = BeamMath.wave(FROM, TO, 0.5, 0.0, waves, 0.3, speed, 0.0).z();
        double after = BeamMath.wave(FROM, TO, 0.5 - shift, dt, waves, 0.3, speed, 0.0).z();
        assertEquals(before, after, 1.0e-9);
    }

    @Test
    void frameIsSquareEvenStraightDown() {
        Vec[] frame = BeamMath.frame(FROM, new Vec(1, -4, 3));
        assertEquals(1.0, frame[0].length(), 1.0e-9);
        assertEquals(1.0, frame[1].length(), 1.0e-9);
        assertTrue(Math.abs(frame[0].y()) < 1.0e-9 && Math.abs(frame[1].y()) < 1.0e-9);
    }
}
