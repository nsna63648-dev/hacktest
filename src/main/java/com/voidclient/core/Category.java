package com.voidclient.core;

public enum Category {
    COMBAT("COMBAT"), MISC("MISC"), DONUT("DONUT"), ENHANCING("ENHANCING"),
    RENDER("RENDER"), CLIENT("CLIENT"), SEARCH("SEARCH");

    public final String label;

    Category(String label) { this.label = label; }
}
