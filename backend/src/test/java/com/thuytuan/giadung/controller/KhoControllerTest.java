package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.KhoSo;
import com.thuytuan.giadung.entity.SanPham;
import com.thuytuan.giadung.repository.KhoSoRepository;
import com.thuytuan.giadung.repository.SanPhamRepository;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KhoControllerTest {
    @Test
    void manualExportDeductsStockAndCreatesLedgerEntry() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var controller = new KhoController(products, ledger);
        var product = new SanPham();
        product.setMaSP("SP01");
        product.setSoLuongTon(10);
        when(products.findById("SP01")).thenReturn(Optional.of(product));
        var dto = new KhoController.XuatDto();
        dto.maSP = "SP01"; dto.soLuong = 3;
        assertEquals(7, controller.xuat(dto).get("tonMoi"));
        assertEquals(7, product.getSoLuongTon());
        verify(ledger).save(argThat(k -> "xuat".equals(k.getLoai()) && k.getSoLuong() == 3));
        dto.soLuong = 9;
        assertThrows(ResponseStatusException.class, () -> controller.xuat(dto));
        verify(ledger, times(1)).save(any(KhoSo.class));
    }

    @Test
    void changingImportedQuantityAdjustsStockWithoutLosingLedgerEntry() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var controller = new KhoController(products, ledger);
        var product = new SanPham();
        product.setMaSP("SP01");
        product.setSoLuongTon(12);
        var record = new KhoSo();
        record.setSanPham(product);
        record.setLoai("nhap");
        record.setSoLuong(5);
        when(ledger.findById(1)).thenReturn(Optional.of(record));
        var dto = new KhoController.SuaPhieuDto();
        dto.maSP = "SP01"; dto.loai = "nhap"; dto.soLuong = 8;
        assertEquals(15L, controller.suaPhieu(1, dto).get("tonMoi"));
        assertEquals(15, product.getSoLuongTon());
        verify(ledger).save(record);
        dto.loai = "xuat"; dto.soLuong = 100;
        assertThrows(ResponseStatusException.class, () -> controller.suaPhieu(1, dto));
        assertEquals(15, product.getSoLuongTon());
    }
}
