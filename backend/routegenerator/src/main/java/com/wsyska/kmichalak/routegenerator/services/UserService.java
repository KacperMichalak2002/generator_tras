package com.wsyska.kmichalak.routegenerator.services;

import com.wsyska.kmichalak.routegenerator.dto.UserDto;

public interface UserService {

    UserDto get(long userId);

    void delete(long userId);
}
