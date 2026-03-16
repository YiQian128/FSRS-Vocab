package com.zkx.fsrsvocab.modules.words.dto;

public enum WordListSort {

    SEQUENCE,
    RETENTION,
    DUE_AT;

    public static WordListSort fromNullable(String v) {
        if (v == null || v.isBlank()) {
            return SEQUENCE;
        }
        String x = v.trim().toUpperCase();
        for (WordListSort e : values()) {
            if (e.name().equals(x)) {
                return e;
            }
        }
        return SEQUENCE;
    }
}
