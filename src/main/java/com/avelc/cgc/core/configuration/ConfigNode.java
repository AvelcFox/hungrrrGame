package com.avelc.cgc.core.configuration;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ConfigNode {
    private final Map<String, Object> values = new ConcurrentHashMap<>();

    public ConfigNode() {}

    public ConfigNode(Map<String, Object> initial) {
        if (initial != null) {
            this.values.putAll(initial);
        }
    }

    public void set(String path, Object value) {
        if (path == null) return;
        if (value == null) {
            values.remove(path);
        } else {
            values.put(path, value);
        }
    }

    public Object get(String path) {
        return values.get(path);
    }

    public String getString(String path, String def) {
        Object val = values.get(path);
        return val != null ? val.toString() : def;
    }

    public int getInt(String path, int def) {
        Object val = values.get(path);
        if (val instanceof Number num) {
            return num.intValue();
        }
        if (val instanceof String s) {
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException ignored) {}
        }
        return def;
    }

    public double getDouble(String path, double def) {
        Object val = values.get(path);
        if (val instanceof Number num) {
            return num.doubleValue();
        }
        if (val instanceof String s) {
            try {
                return Double.parseDouble(s);
            } catch (NumberFormatException ignored) {}
        }
        return def;
    }

    public boolean getBoolean(String path, boolean def) {
        Object val = values.get(path);
        if (val instanceof Boolean b) {
            return b;
        }
        if (val instanceof String s) {
            return Boolean.parseBoolean(s);
        }
        return def;
    }

    public boolean has(String path) {
        return values.containsKey(path);
    }

    public Map<String, Object> asMap() {
        return new ConcurrentHashMap<>(values);
    }
}
