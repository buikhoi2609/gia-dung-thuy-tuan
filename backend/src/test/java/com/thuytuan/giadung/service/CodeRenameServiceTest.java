package com.thuytuan.giadung.service;

import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CodeRenameServiceTest {
    private static JdbcTemplate sql() {
        return mock(JdbcTemplate.class, withSettings().mockMaker(MockMakers.SUBCLASS));
    }

    private static List<Map<String, Object>> metadata(boolean snake) {
        String[][] tables = {
            {"SanPham", "MaSP,TenSP,MaDM,MaNCC,DonViTinh,GiaNhap,GiaBan,SoLuongTon,HinhAnh,TrangThai"},
            {"ChiTietDonHang", "MaSP"},
            {"KhoSo", "MaSP"},
            {"DanhMuc", "MaDM,TenDM,MoTa"},
            {"NhaCungCap", "MaNCC,TenNCC,SoDienThoai,Email,DiaChi,TrangThai"},
            {"KhachHang", "MaKH,HoTen,SoDienThoai,Email,DiaChi"},
            {"DonHang", "MaKH"}
        };
        List<Map<String, Object>> result = new ArrayList<>();
        for (String[] table : tables) {
            for (String col : table[1].split(",")) {
                result.add(Map.of("TABLE_SCHEMA", "dbo",
                    "TABLE_NAME", snake ? snake(table[0]) : table[0],
                    "COLUMN_NAME", snake ? snake(col) : col));
            }
        }
        return result;
    }

    private static String snake(String word) {
        return word.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
    }

    @Test
    @SuppressWarnings("unchecked")
    void reuseDeletedCodeOnHibernateSnakeCaseSchemaPreservesHistory() {
        JdbcTemplate jdbc = sql();
        when(jdbc.queryForList(anyString())).thenReturn(metadata(true));
        when(jdbc.query(eq("SELECT [trang_thai] FROM [dbo].[san_pham] WHERE [ma_sp] = ?"),
            any(RowMapper.class), eq("sp1"))).thenReturn(List.of("Đã xóa "));
        when(jdbc.queryForObject(startsWith("SELECT COUNT(*) FROM [dbo].[san_pham]"),
            eq(Integer.class), anyString())).thenReturn(0);
        when(jdbc.update(startsWith("INSERT INTO [dbo].[san_pham]"),
            any(Object[].class))).thenReturn(1);

        new CodeRenameService(jdbc).freeDeletedProductCode("sp1");

        verify(jdbc).update(startsWith("INSERT INTO [dbo].[san_pham]"),
            matches("DEL[A-F0-9]{16}"), eq("sp1"));
        verify(jdbc).update(eq("UPDATE [dbo].[chi_tiet_don_hang] SET [ma_sp] = ? WHERE [ma_sp] = ?"),
            matches("DEL[A-F0-9]{16}"), eq("sp1"));
        verify(jdbc).update(eq("UPDATE [dbo].[kho_so] SET [ma_sp] = ? WHERE [ma_sp] = ?"),
            matches("DEL[A-F0-9]{16}"), eq("sp1"));
        verify(jdbc).update(eq("DELETE FROM [dbo].[san_pham] WHERE [ma_sp] = ?"), eq("sp1"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void legacySqlServerNamesAreAlsoSupported() {
        JdbcTemplate jdbc = sql();
        when(jdbc.queryForList(anyString())).thenReturn(metadata(false));
        when(jdbc.query(eq("SELECT [TrangThai] FROM [dbo].[SanPham] WHERE [MaSP] = ?"),
            any(RowMapper.class), eq("SP1"))).thenReturn(List.of("Đã xóa"));
        when(jdbc.queryForObject(startsWith("SELECT COUNT(*) FROM [dbo].[SanPham]"),
            eq(Integer.class), anyString())).thenReturn(0);
        when(jdbc.update(startsWith("INSERT INTO [dbo].[SanPham]"),
            any(Object[].class))).thenReturn(1);

        new CodeRenameService(jdbc).freeDeletedProductCode("SP1");
        verify(jdbc).update(eq("UPDATE [dbo].[KhoSo] SET [MaSP] = ? WHERE [MaSP] = ?"),
            matches("DEL[A-F0-9]{16}"), eq("SP1"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void activeDuplicateIsRejectedWithoutDataMutation() {
        JdbcTemplate jdbc = sql();
        when(jdbc.queryForList(anyString())).thenReturn(metadata(true));
        when(jdbc.query(eq("SELECT [trang_thai] FROM [dbo].[san_pham] WHERE [ma_sp] = ?"),
            any(RowMapper.class), eq("sp1"))).thenReturn(List.of("Đang kinh doanh"));
        var error = assertThrows(ResponseStatusException.class,
            () -> new CodeRenameService(jdbc).freeDeletedProductCode("sp1"));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void unusedProductCodeDoesNotMutateData() {
        JdbcTemplate jdbc = sql();
        when(jdbc.queryForList(anyString())).thenReturn(metadata(true));
        when(jdbc.query(eq("SELECT [trang_thai] FROM [dbo].[san_pham] WHERE [ma_sp] = ?"),
            any(RowMapper.class), eq("NEW"))).thenReturn(List.of());
        new CodeRenameService(jdbc).freeDeletedProductCode("NEW");
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void missingSchemaReturnsMeaningfulErrorInsteadOfSql208() {
        JdbcTemplate jdbc = sql();
        when(jdbc.queryForList(anyString())).thenReturn(List.of());
        var error = assertThrows(ResponseStatusException.class,
            () -> new CodeRenameService(jdbc).freeDeletedProductCode("SP1"));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(error.getReason().contains("DATABASE_URL"));
    }

    @Test
    void renamingCategoryUpdatesProductForeignKeyWithResolvedSqlNames() {
        JdbcTemplate jdbc = sql();
        when(jdbc.queryForList(anyString())).thenReturn(metadata(true));
        when(jdbc.queryForObject(eq("SELECT COUNT(*) FROM [dbo].[danh_muc] WHERE [ma_dm] = ?"),
            eq(Integer.class), eq("DM99"))).thenReturn(0);
        when(jdbc.update(startsWith("INSERT INTO [dbo].[danh_muc]"),
            any(Object[].class))).thenReturn(1);
        assertEquals("DM99", new CodeRenameService(jdbc).renameCategory("DM01", "DM99"));
        verify(jdbc).update(eq("UPDATE [dbo].[san_pham] SET [ma_dm] = ? WHERE [ma_dm] = ?"),
            eq("DM99"), eq("DM01"));
    }

    @Test
    void deletingActiveProductReleasesCodeAndPreservesOrderAndWarehouseRecords() {
        JdbcTemplate jdbc = sql();
        when(jdbc.queryForList(anyString())).thenReturn(metadata(true));
        when(jdbc.update(eq("UPDATE [dbo].[san_pham] SET [trang_thai] = ? WHERE [ma_sp] = ?"),
            eq("Đã xóa"), eq("FD02"))).thenReturn(1);
        when(jdbc.queryForObject(startsWith("SELECT COUNT(*) FROM [dbo].[san_pham]"),
            eq(Integer.class), anyString())).thenReturn(0, 0, 0, 1);
        when(jdbc.update(startsWith("INSERT INTO [dbo].[san_pham]"), any(Object[].class)))
            .thenReturn(1);

        new CodeRenameService(jdbc).archiveAndReleaseProductCode("FD02");

        var order = inOrder(jdbc);
        order.verify(jdbc).update(eq("UPDATE [dbo].[san_pham] SET [trang_thai] = ? WHERE [ma_sp] = ?"),
            eq("Đã xóa"), eq("FD02"));
        order.verify(jdbc).update(startsWith("INSERT INTO [dbo].[san_pham]"),
            matches("DEL[A-F0-9]{16}"), eq("FD02"));
        order.verify(jdbc).update(eq("UPDATE [dbo].[chi_tiet_don_hang] SET [ma_sp] = ? WHERE [ma_sp] = ?"),
            matches("DEL[A-F0-9]{16}"), eq("FD02"));
        order.verify(jdbc).update(eq("UPDATE [dbo].[kho_so] SET [ma_sp] = ? WHERE [ma_sp] = ?"),
            matches("DEL[A-F0-9]{16}"), eq("FD02"));
        order.verify(jdbc).update(eq("DELETE FROM [dbo].[san_pham] WHERE [ma_sp] = ?"),
            eq("FD02"));
    }

    @Test
    void deletingPreviouslySoftDeletedProductAlsoReleasesCode() {
        JdbcTemplate jdbc = sql();
        when(jdbc.queryForList(anyString())).thenReturn(metadata(true));
        when(jdbc.update(eq("UPDATE [dbo].[san_pham] SET [trang_thai] = ? WHERE [ma_sp] = ?"),
            eq("Đã xóa"), eq("sp1"))).thenReturn(1);
        when(jdbc.queryForObject(startsWith("SELECT COUNT(*) FROM [dbo].[san_pham]"),
            eq(Integer.class), anyString())).thenReturn(0, 0, 0, 1);
        when(jdbc.update(startsWith("INSERT INTO [dbo].[san_pham]"), any(Object[].class)))
            .thenReturn(1);
        new CodeRenameService(jdbc).archiveAndReleaseProductCode("sp1");
        verify(jdbc).update(eq("DELETE FROM [dbo].[san_pham] WHERE [ma_sp] = ?"), eq("sp1"));
        // DELETE must not use the duplicate-code check reserved for CREATE.
        verify(jdbc, never()).query(eq("SELECT [trang_thai] FROM [dbo].[san_pham] WHERE [ma_sp] = ?"),
            any(RowMapper.class), eq("sp1"));
    }

    @Test
    void deletingAnUnknownCodeReturnsNotFoundAndDoesNotArchive() {
        JdbcTemplate jdbc = sql();
        when(jdbc.queryForList(anyString())).thenReturn(metadata(true));
        var error = assertThrows(ResponseStatusException.class,
            () -> new CodeRenameService(jdbc).archiveAndReleaseProductCode("unknown"));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(jdbc, never()).update(startsWith("INSERT INTO [dbo].[san_pham]"), any(Object[].class));
    }

    @Test
    void databaseNotUpdatedIsNotReportedAsSuccessfulDelete() {
        JdbcTemplate jdbc = sql();
        when(jdbc.queryForList(anyString())).thenReturn(metadata(true));
        when(jdbc.update(eq("UPDATE [dbo].[san_pham] SET [trang_thai] = ? WHERE [ma_sp] = ?"),
            eq("Đã xóa"), eq("FD02"))).thenReturn(1);
        when(jdbc.queryForObject(startsWith("SELECT COUNT(*) FROM [dbo].[san_pham]"),
            eq(Integer.class), anyString())).thenReturn(0, 0, 1, 0);
        when(jdbc.update(startsWith("INSERT INTO [dbo].[san_pham]"),
            any(Object[].class))).thenReturn(1);

        var error = assertThrows(ResponseStatusException.class,
            () -> new CodeRenameService(jdbc).archiveAndReleaseProductCode("FD02"));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(error.getReason().contains("SQL Server"));
    }

}
