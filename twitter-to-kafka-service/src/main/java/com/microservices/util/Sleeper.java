package com.microservices.util;

@FunctionalInterface
public interface Sleeper {
    void sleep(long millis) throws InterruptedException;
}