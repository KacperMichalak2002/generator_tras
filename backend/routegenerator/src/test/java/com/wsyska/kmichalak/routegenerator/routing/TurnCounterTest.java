package com.wsyska.kmichalak.routegenerator.routing;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TurnCounterTest {

    private static final double LAT0 = 50.8;
    private static final double LON0 = 20.6;
    private static final double M_PER_DEG_LAT = 111_195;
    private static final double M_PER_DEG_LON = M_PER_DEG_LAT * Math.cos(Math.toRadians(LAT0));

    private final TurnCounter counter = TurnCounter.defaults();

    @Test
    void straightLineHasNoTurns() {
        Line line = new Line(0, 0).straight(0, 1000, 50);

        assertEquals(0, counter.count(line.lat(), line.lon()));
    }

    @Test
    void squareHasFourCorners() {
        Line line = new Line(500, 0)
                .straight(0, 500, 50)
                .straight(90, 1000, 50)
                .straight(180, 1000, 50)
                .straight(270, 1000, 50)
                .straight(0, 500, 50);

        assertEquals(4, counter.count(line.lat(), line.lon()));
    }

    @Test
    void tightArcDrawnWithManyPointsIsOneTurn() {
        Line line = new Line(0, 0)
                .straight(0, 150, 50)
                .arc(40, 90, 5)
                .straight(90, 150, 50);

        assertEquals(1, counter.count(line.lat(), line.lon()));
    }

    @Test
    void gentleArcIsNotATurn() {
        Line line = new Line(0, 0).arc(1000, 90, 2);

        assertEquals(0, counter.count(line.lat(), line.lon()));
    }

    @Test
    void zigzagCountsEveryChangeOfDirection() {
        Line line = new Line(0, 0);
        for (int i = 0; i < 6; i++) {
            line.straight(i % 2 == 0 ? 30 : -30, 200, 25);
        }

        assertEquals(5, counter.count(line.lat(), line.lon()));
    }

    @Test
    void smallWigglesAreNotTurns() {
        Line line = new Line(0, 0);
        for (int i = 0; i < 6; i++) {
            line.straight(i % 2 == 0 ? 10 : -10, 200, 25);
        }

        assertEquals(0, counter.count(line.lat(), line.lon()));
    }

    @Test
    void thresholdIsConfigurable() {
        Line line = new Line(0, 0);
        for (int i = 0; i < 6; i++) {
            line.straight(i % 2 == 0 ? 10 : -10, 200, 25);
        }
        TurnCounter sensitive = new TurnCounter(new TurnCounter.Options(15, 10, 30));

        assertEquals(5, sensitive.count(line.lat(), line.lon()));
    }

    @Test
    void tooShortLinesHaveNoTurns() {
        assertEquals(0, counter.count(new double[] {LAT0, LAT0 + 0.001}, new double[] {LON0, LON0}));
        assertThrows(IllegalArgumentException.class,
                () -> counter.count(new double[] {LAT0, LAT0, LAT0}, new double[] {LON0, LON0}));
    }

    static final class Line {
        private final List<double[]> points = new ArrayList<>();
        private double x;
        private double y;
        private double heading;

        Line(double x, double y) {
            this.x = x;
            this.y = y;
            points.add(new double[] {x, y});
        }

        Line straight(double headingDeg, double lengthM, double stepM) {
            heading = headingDeg;
            int steps = (int) Math.round(lengthM / stepM);
            double dx = Math.cos(Math.toRadians(headingDeg)) * lengthM / steps;
            double dy = Math.sin(Math.toRadians(headingDeg)) * lengthM / steps;
            for (int i = 0; i < steps; i++) {
                x += dx;
                y += dy;
                points.add(new double[] {x, y});
            }
            return this;
        }

        Line arc(double radiusM, double angleDeg, double stepDeg) {
            int steps = (int) Math.round(angleDeg / stepDeg);
            for (int i = 0; i < steps; i++) {
                double chord = 2 * radiusM * Math.sin(Math.toRadians(stepDeg / 2));
                double h = heading + stepDeg / 2;
                x += Math.cos(Math.toRadians(h)) * chord;
                y += Math.sin(Math.toRadians(h)) * chord;
                heading += stepDeg;
                points.add(new double[] {x, y});
            }
            return this;
        }

        double[] lat() {
            return points.stream().mapToDouble(p -> LAT0 + p[1] / M_PER_DEG_LAT).toArray();
        }

        double[] lon() {
            return points.stream().mapToDouble(p -> LON0 + p[0] / M_PER_DEG_LON).toArray();
        }
    }
}
