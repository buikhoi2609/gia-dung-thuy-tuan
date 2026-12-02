package com.thuytuan.giadung.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProductStatusTest {
    @Test
    void archivedItemsAreDetectedEvenWithSqlPaddingAndUnicodeNormalization() {
        assertTrue(ProductStatus.isDeleted("Đã xóa"));
        assertTrue(ProductStatus.isDeleted(" Đã xóa  "));
        assertTrue(ProductStatus.isDeleted("Đa\u0303 xo\u0301a"));
        assertFalse(ProductStatus.isDeleted("Đang kinh doanh"));
        assertFalse(ProductStatus.isDeleted(null));
    }
}
