package com.app.document.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum BlockType {
    PARAGRAPH("paragraph"),
    HEADING("heading"),
    LIST("list"),
    BULLET_LIST("bulletList"),
    ORDERED_LIST("orderedList"),
    QUOTE("quote"),
    DIVIDER("divider"),
    IMAGE("image"),
    PAGE_BREAK("pageBreak"),
    EQUATION("equation"),
    TABLE("table"),
    CODE("code");

    private final String value;

    BlockType(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static BlockType fromValue(String value) {
        if (value == null) return PARAGRAPH;
        for (BlockType bt : values()) {
            if (bt.value.equalsIgnoreCase(value)) {
                return bt;
            }
        }
        return PARAGRAPH;
    }
}
