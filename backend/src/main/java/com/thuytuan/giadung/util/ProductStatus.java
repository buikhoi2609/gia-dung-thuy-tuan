package com.thuytuan.giadung.util;

import java.text.Normalizer;
import java.util.Locale;

public final class ProductStatus {
    private ProductStatus() {}

    /** Internal codes are assigned when products are archived on deletion. */
    public static boolean isArchivedCode(String code) {
        return code != null && code.trim().matches("(?i)DEL[0-9A-F]{16}");
    }

    public static boolean isVisible(String code, String status) {
        return !isArchivedCode(code) && !isDeleted(status);
    }

    public static boolean isDeleted(String status) {
        if (status == null) return false;
        String normalized = Normalizer.normalize(status, Normalizer.Form.NFC)
            .replace("\u200B", "").replace("\u200C", "").replace("\u200D", "").replace("\uFEFF", "")
            .trim().toLowerCase(Locale.ROOT);
        return "đã xóa".equals(normalized);
    }
}
