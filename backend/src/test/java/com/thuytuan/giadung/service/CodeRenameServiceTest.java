package com.thuytuan.giadung.service;

import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CodeRenameServiceTest {
    @Test
    @SuppressWarnings("unchecked")
    void reusesDeletedProductCodeButMovesAllHistoricalForeignKeys() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        when(jdbc.query(eq("SELECT [TrangThai] FROM [SanPham] WHERE [MaSP] = ?"),
            any(RowMapper.class), eq("sp1"))).thenReturn(List.of("Đã xóa "));
        when(jdbc.queryForObject(eq("SELECT COUNT(*) FROM [SanPham] WHERE [MaSP] = ?"),
            eq(Integer.class), anyString())).thenReturn(0);
        when(jdbc.update(startsWith("INSERT INTO [SanPham]"), any(Object[].class))).thenReturn(1);
        new CodeRenameService(jdbc).freeDeletedProductCode("sp1");

        verify(jdbc).update(startsWith("INSERT INTO [SanPham]"), argThat((Object[] args) -> args.length == 2
            && args[0] instanceof String && ((String) args[0]).matches("DEL[A-F0-9]{16}")
            && "sp1".equals(args[1])));
        verify(jdbc).update(eq("UPDATE [ChiTietDonHang] SET [MaSP] = ? WHERE [MaSP] = ?"),
            argThat((Object[] args) -> args.length == 2 && "sp1".equals(args[1])));
        verify(jdbc).update(eq("UPDATE [KhoSo] SET [MaSP] = ? WHERE [MaSP] = ?"),
            argThat((Object[] args) -> args.length == 2 && "sp1".equals(args[1])));
        verify(jdbc).update(eq("DELETE FROM [SanPham] WHERE [MaSP] = ?"),
            argThat((Object[] args) -> args.length == 1 && "sp1".equals(args[0])));
    }

    @Test
    @SuppressWarnings("unchecked")
    void rejectsActiveDuplicateWithoutTouchingAnyData() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        when(jdbc.query(eq("SELECT [TrangThai] FROM [SanPham] WHERE [MaSP] = ?"),
            any(RowMapper.class), eq("sp1"))).thenReturn(List.of("Đang kinh doanh"));
        var error = assertThrows(ResponseStatusException.class,
            () -> new CodeRenameService(jdbc).freeDeletedProductCode("sp1"));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void freshCodeDoesNotRequireArchiving() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        when(jdbc.query(eq("SELECT [TrangThai] FROM [SanPham] WHERE [MaSP] = ?"),
            any(RowMapper.class), eq("SPNEW"))).thenReturn(List.of());
        new CodeRenameService(jdbc).freeDeletedProductCode("SPNEW");
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }
}
