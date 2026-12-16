package com.wsyska.kmichalak.routegenerator.routing;

import java.util.Map;

public enum Surface {
    PAVED, UNPAVED, UNKNOWN;

    public static Surface of(Map<String, String> tags) {
        return SurfaceType.of(tags).group();
    }
}
