package com.voidclient.core;

import java.util.EnumMap;
import java.util.Map;

/** Holds the on-screen layout state (position + scroll) of each category column. */
public final class CategoryManager {
    public static final class Column {
        public int x, y;
        public float scroll;
        public boolean placed;
    }

    private static final Map<Category, Column> COLUMNS = new EnumMap<>(Category.class);

    static {
        for (Category c : Category.values()) COLUMNS.put(c, new Column());
    }

    private CategoryManager() {}

    public static Column column(Category c) { return COLUMNS.get(c); }

    public static Category[] all() { return Category.values(); }
}
