package com.wsyska.kmichalak.routegenerator.services.impl;

import com.wsyska.kmichalak.routegenerator.dto.UserDto;
import com.wsyska.kmichalak.routegenerator.exceptions.ApiException;
import com.wsyska.kmichalak.routegenerator.repositories.UserRepository;
import com.wsyska.kmichalak.routegenerator.services.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository users;

    public UserServiceImpl(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto get(long userId) {
        return users.findById(userId)
                .map(UserDto::from)
                .orElseThrow(UserServiceImpl::accountGone);
    }

    @Override
    @Transactional
    public void delete(long userId) {
        users.deleteById(userId);
    }

    private static ApiException accountGone() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND", "Konto nie istnieje, zaloguj się ponownie");
    }
}
