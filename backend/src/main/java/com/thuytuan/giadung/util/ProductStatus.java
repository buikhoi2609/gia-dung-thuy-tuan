package com.thuytuan.giadung.util;

import java.text.Normalizer;
import java.util.Locale;

public final class ProductStatus {
    private ProductStatus() {}

    public static boolean isDeleted(String status) {
        if (status == null) return false;
        String normalized = Normalizer.normalize(status, Normalizer.Form.NFC)
            .replace("\u200B", "").replace("\u200C", "").replace("\u200D", "").replace("\uFEFF", "")
            .trim().toLowerCase(Locale.ROOT);
        return "đã xóa".equals(normalized);
    }
}
