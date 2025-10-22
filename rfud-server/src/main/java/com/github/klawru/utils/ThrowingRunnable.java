package com.github.klawru.utils;

@FunctionalInterface
public interface ThrowingRunnable {
    void run() throws Exception;
}
