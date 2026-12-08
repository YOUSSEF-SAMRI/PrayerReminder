package com.tawkit.core;

@FunctionalInterface
public interface ConfigListener {
    void onChange(String key, String newValue);
}