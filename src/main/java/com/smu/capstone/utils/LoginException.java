package com.smu.capstone.utils;

/**
 * 로그인 과정에서 발생하는 예외를 위한 커스텀 Exception
 * Python의 LoginError 클래스와 동일한 역할
 */
public class LoginException extends Exception {

    public LoginException(String message) {
        super(message);
    }

    public LoginException(String message, Throwable cause) {
        super(message, cause);
    }
}