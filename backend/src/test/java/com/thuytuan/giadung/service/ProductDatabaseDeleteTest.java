package com.thuytuan.giadung.service;

import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProductDatabaseDeleteTest {
    private static JdbcTemplate mockDatabase() {
        var jdbc = mock(JdbcTemplate.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var names = new String[][] {
            {"SanPham", "MaSP,TrangThai,TenSP,MaDM,MaNCC,DonViTinh,GiaNhap,GiaBan,SoLuongTon,HinhAnh"},
            {"ChiTietDonHang", "MaSP,MaDH"},
            {"DonHang", "MaDH,TrangThai"},
            {"KhoSo", "MaSP"}
        };
        var metadata = new java.util.ArrayList<Map<String, Object>>();
        for (var table : names) {
            for (var column : table[1].split(",")) {
                metadata.add(Map.of("TABLE_SCHEMA", "dbo",
                    "TABLE_NAME", table[0], "COLUMN_NAME", column));
            }
        }
        when(jdbc.queryForList(anyString())).thenReturn(metadata);
        return jdbc;
    }

    @Test
    void unreferencedProductIsPhysicallyDeletedAndCodeIsReusable() {
        var db = mockDatabase();
        when(db.queryForObject(contains(" JOIN [dbo].[DonHang] AS d "), eq(Integer.class),
            anyString(), eq("Hoàn tất"))).thenReturn(0);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(1, 0);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[ChiTietDonHang] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(0);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[KhoSo] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(0);
        when(db.queryForObject(eq("SELECT [SoLuongTon] FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(0);
        when(db.update(eq("DELETE FROM [dbo].[SanPham] WHERE [MaSP] = ?"), eq("SP1"))).thenReturn(1);

        assertEquals("deleted", new CodeRenameService(db).deleteProductInDatabase("SP1"));
        verify(db).update(eq("DELETE FROM [dbo].[SanPham] WHERE [MaSP] = ?"), eq("SP1"));
        verify(db, never()).update(startsWith("INSERT INTO [dbo].[SanPham]"), any(Object[].class));
    }

    @Test
    void noOrdersWithStockHistoryArchivesProductAndPreservesLedger() {
        var db = mockDatabase();
        when(db.queryForObject(contains(" JOIN [dbo].[DonHang] AS d "), eq(Integer.class),
            eq("SP1"), eq("Hoàn tất"))).thenReturn(0);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(1, 0);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), matches("DEL[A-F0-9]{16}"))).thenReturn(0, 0, 1);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[ChiTietDonHang] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(0);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[KhoSo] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(2);
        when(db.queryForObject(eq("SELECT [SoLuongTon] FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(7);
        when(db.update(eq("UPDATE [dbo].[SanPham] SET [TrangThai] = ? WHERE [MaSP] = ?"),
            eq("Đã xóa"), eq("SP1"))).thenReturn(1);
        when(db.update(startsWith("INSERT INTO [dbo].[SanPham]"), any(Object[].class))).thenReturn(1);

        assertEquals("archived", new CodeRenameService(db).deleteProductInDatabase("SP1"));
        verify(db).update(eq("UPDATE [dbo].[KhoSo] SET [MaSP] = ? WHERE [MaSP] = ?"),
            matches("DEL[A-F0-9]{16}"), eq("SP1"));
        verify(db).update(eq("UPDATE [dbo].[ChiTietDonHang] SET [MaSP] = ? WHERE [MaSP] = ?"),
            matches("DEL[A-F0-9]{16}"), eq("SP1"));
        verify(db).update(startsWith("INSERT INTO [dbo].[SanPham]"), any(Object[].class));
    }

    @Test
    void noOrdersWithPositiveStockStillArchivesEvenWithoutLedger() {
        var db = mockDatabase();
        when(db.queryForObject(contains(" JOIN [dbo].[DonHang] AS d "), eq(Integer.class),
            eq("SP1"), eq("Hoàn tất"))).thenReturn(0);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(1, 0);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), matches("DEL[A-F0-9]{16}"))).thenReturn(0, 0, 1);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[ChiTietDonHang] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(0);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[KhoSo] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(0);
        when(db.queryForObject(eq("SELECT [SoLuongTon] FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(7);
        when(db.update(eq("UPDATE [dbo].[SanPham] SET [TrangThai] = ? WHERE [MaSP] = ?"),
            eq("Đã xóa"), eq("SP1"))).thenReturn(1);
        when(db.update(startsWith("INSERT INTO [dbo].[SanPham]"), any(Object[].class))).thenReturn(1);

        assertEquals("archived", new CodeRenameService(db).deleteProductInDatabase("SP1"));
        verify(db).update(startsWith("INSERT INTO [dbo].[SanPham]"), any(Object[].class));
    }

    @Test
    void unfinishedOrderBlocksProductDeleteWithoutChangingDatabase() {
        var db = mockDatabase();
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(1);
        when(db.queryForObject(contains(" JOIN [dbo].[DonHang] AS d "), eq(Integer.class),
            eq("SP1"), eq("Hoàn tất"))).thenReturn(1);

        var error = assertThrows(ResponseStatusException.class,
            () -> new CodeRenameService(db).deleteProductInDatabase("SP1"));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(error.getReason().contains("chưa hoàn tất"));
        verify(db, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void missingProductIsNotReportedAsDeleted() {
        var db = mockDatabase();
        when(db.queryForObject(contains(" JOIN [dbo].[DonHang] AS d "), eq(Integer.class),
            anyString(), eq("Hoàn tất"))).thenReturn(0);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("MISSING"))).thenReturn(0);
        var error = assertThrows(ResponseStatusException.class,
            () -> new CodeRenameService(db).deleteProductInDatabase("MISSING"));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(db, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void unconfirmedDatabaseDeleteCannotReturnSuccess() {
        var db = mockDatabase();
        when(db.queryForObject(contains(" JOIN [dbo].[DonHang] AS d "), eq(Integer.class),
            anyString(), eq("Hoàn tất"))).thenReturn(0);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(1);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[ChiTietDonHang] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(0);
        when(db.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[KhoSo] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(0);
        when(db.queryForObject(eq("SELECT [SoLuongTon] FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), eq("SP1"))).thenReturn(0);
        when(db.update(eq("DELETE FROM [dbo].[SanPham] WHERE [MaSP] = ?"), eq("SP1"))).thenReturn(0);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
            () -> new CodeRenameService(db).deleteProductInDatabase("SP1")).getStatusCode());
    }
}
