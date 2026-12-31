package dev.wrench.core;

public enum Category {
    COMBAT("Combat"), VISUAL("Render"), MOVEMENT("Movement"), CLIENT("Client");

    public final String label;

    Category(String label) { this.label = label; }
}
