package com.avelc.cgc.shared.models;

import java.io.Serializable;

public enum GameColor implements Serializable {
    WHITE("#FFFFFF", "white"),
    BLACK("#000000", "black"),
    RED("#FF0000", "red"),
    GREEN("#00AA00", "green"),
    BLUE("#0000FF", "blue"),
    YELLOW("#FFFF00", "yellow"),
    AQUA("#00FFFF", "aqua"),
    GOLD("#FFAA00", "gold"),
    GRAY("#808080", "gray"),
    DARK_RED("#AA0000", "dark_red"),
    DARK_GREEN("#008000", "dark_green"),
    DARK_BLUE("#000080", "dark_blue"),
    LIGHT_PURPLE("#FF55FF", "light_purple"),
    DARK_PURPLE("#AA00AA", "dark_purple");

    private final String hex;
    private final String code;

    GameColor(String hex, String code) {
        this.hex = hex;
        this.code = code;
    }

    public String getHex() {
        return hex;
    }

    public String getCode() {
        return code;
    }

    public static GameColor fromName(String name) {
        if (name == null) return WHITE;
        for (GameColor c : values()) {
            if (c.name().equalsIgnoreCase(name) || c.code.equalsIgnoreCase(name)) {
                return c;
            }
        }
        return WHITE;
    }
}
