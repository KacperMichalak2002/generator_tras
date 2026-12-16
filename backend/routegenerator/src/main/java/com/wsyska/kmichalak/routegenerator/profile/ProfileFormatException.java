package com.wsyska.kmichalak.routegenerator.profile;

public class ProfileFormatException extends RuntimeException {

    public ProfileFormatException(String message) {
        super(message);
    }

    public ProfileFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
