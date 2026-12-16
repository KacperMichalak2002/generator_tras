package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.GeoUtils;

public final class TurnCounter {

    public record Options(double thresholdDeg, double stepM, double armM) {

        public Options {
            if (!(thresholdDeg > 0 && thresholdDeg < 180)) {
                throw new IllegalArgumentException("Próg zakrętu musi być w przedziale (0, 180): " + thresholdDeg);
            }
            if (!(stepM > 0) || !(armM >= stepM)) {
                throw new IllegalArgumentException("Wymagane 0 < stepM <= armM");
            }
        }

        public static Options defaults() {
            return new Options(30, 10, 30);
        }
    }

    private final Options options;

    public TurnCounter(Options options) {
        this.options = options;
    }

    public static TurnCounter defaults() {
        return new TurnCounter(Options.defaults());
    }

    public Options options() {
        return options;
    }

    public int count(double[] lat, double[] lon) {
        if (lat.length != lon.length) {
            throw new IllegalArgumentException("Różna liczba szerokości i długości geograficznych");
        }
        if (lat.length < 3) {
            return 0;
        }
        double[][] xy = resample(lat, lon);
        double[] x = xy[0];
        double[] y = xy[1];
        int n = x.length;
        int arm = Math.max(1, (int) Math.round(options.armM() / options.stepM()));

        int turns = 0;
        int runSign = 0;
        for (int i = arm; i + arm < n; i++) {
            double in = Math.atan2(y[i] - y[i - arm], x[i] - x[i - arm]);
            double out = Math.atan2(y[i + arm] - y[i], x[i + arm] - x[i]);
            double delta = Math.toDegrees(normalize(out - in));
            int sign = Math.abs(delta) > options.thresholdDeg() ? (delta > 0 ? 1 : -1) : 0;
            if (sign != 0 && sign != runSign) {
                turns++;
            }
            runSign = sign;
        }
        return turns;
    }

    private double[][] resample(double[] lat, double[] lon) {
        double metersPerDegLat = Math.toRadians(GeoUtils.EARTH_RADIUS_M);
        double metersPerDegLon = metersPerDegLat * Math.cos(Math.toRadians(lat[0]));
        double step = options.stepM();

        double total = 0;
        for (int i = 1; i < lat.length; i++) {
            total += Math.hypot((lon[i] - lon[i - 1]) * metersPerDegLon, (lat[i] - lat[i - 1]) * metersPerDegLat);
        }
        int n = (int) (total / step) + 1;
        double[] x = new double[n];
        double[] y = new double[n];

        int k = 0;
        double nextAt = 0;
        double walked = 0;
        for (int i = 1; i < lat.length && k < n; i++) {
            double x0 = (lon[i - 1] - lon[0]) * metersPerDegLon;
            double y0 = (lat[i - 1] - lat[0]) * metersPerDegLat;
            double x1 = (lon[i] - lon[0]) * metersPerDegLon;
            double y1 = (lat[i] - lat[0]) * metersPerDegLat;
            double len = Math.hypot(x1 - x0, y1 - y0);
            while (k < n && nextAt <= walked + len) {
                double t = len == 0 ? 0 : (nextAt - walked) / len;
                x[k] = x0 + t * (x1 - x0);
                y[k] = y0 + t * (y1 - y0);
                k++;
                nextAt += step;
            }
            walked += len;
        }
        if (k < n) {
            double xe = (lon[lon.length - 1] - lon[0]) * metersPerDegLon;
            double ye = (lat[lat.length - 1] - lat[0]) * metersPerDegLat;
            for (; k < n; k++) {
                x[k] = xe;
                y[k] = ye;
            }
        }
        return new double[][] {x, y};
    }

    static double normalize(double radians) {
        double a = radians % (2 * Math.PI);
        if (a > Math.PI) {
            a -= 2 * Math.PI;
        } else if (a <= -Math.PI) {
            a += 2 * Math.PI;
        }
        return a;
    }
}
