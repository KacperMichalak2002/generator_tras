package com.wsyska.kmichalak.routegenerator.dto;

import com.wsyska.kmichalak.routegenerator.entities.User;

public record UserDto(Long id, String name, String email) {

    public static UserDto from(User user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail());
    }
}
