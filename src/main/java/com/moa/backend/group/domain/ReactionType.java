package com.moa.backend.group.domain;

import java.util.Locale;

public enum ReactionType {
    LIKE,
    CHEER,
    HUG;

    public static ReactionType fromCode(String code) {
        if (code == null) {
            throw new IllegalArgumentException("공감 종류를 선택해 주세요.");
        }
        try {
            return valueOf(code.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("지원하지 않는 공감 종류입니다.");
        }
    }
}
