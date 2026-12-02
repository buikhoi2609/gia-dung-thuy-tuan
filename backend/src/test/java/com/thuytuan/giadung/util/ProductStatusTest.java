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
    @Test
    void internallyArchivedIdsNeverAppearInActiveLists() {
        assertTrue(ProductStatus.isArchivedCode("DEL334277CA539D46B6"));
        assertTrue(ProductStatus.isArchivedCode("DELE7740FF28A0641E1"));
        assertTrue(ProductStatus.isArchivedCode("DELEB941AE902684ED8"));
        assertFalse(ProductStatus.isVisible("DEL334277CA539D46B6", "Đang kinh doanh"));
        assertFalse(ProductStatus.isVisible("SP369", "Đã xóa"));
        assertTrue(ProductStatus.isVisible("FD02", "Đang kinh doanh"));
        assertFalse(ProductStatus.isArchivedCode("DELIVERY1"));
    }

}
