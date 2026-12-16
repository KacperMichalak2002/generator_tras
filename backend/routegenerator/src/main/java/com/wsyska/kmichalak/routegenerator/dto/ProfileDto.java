package com.wsyska.kmichalak.routegenerator.dto;

import com.wsyska.kmichalak.routegenerator.profile.Profile;

public record ProfileDto(String id, String name, String vehicle, double minKm, double maxKm, double speedKmh) {

    public static ProfileDto from(Profile profile) {
        return new ProfileDto(profile.id(), profile.name(), profile.vehicle(), profile.minKm(), profile.maxKm(),
                profile.speedKmh());
    }
}
