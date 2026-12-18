package com.atlantixpyce.spacebook.common;

public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) { super(message); }
}