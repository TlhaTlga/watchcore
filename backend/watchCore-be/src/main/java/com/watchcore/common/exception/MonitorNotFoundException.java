package com.watchcore.common.exception;

public class MonitorNotFoundException extends RuntimeException {

    public MonitorNotFoundException() {
        super("Monitor bulunamadı.");
    }

    public MonitorNotFoundException(String message) {
        super(message);
    }
}