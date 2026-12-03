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
    @Test
    void deletingImportedReceiptReversesStockAndRejectsNegativeStock() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var controller = new KhoController(products, ledger);
        var product = new SanPham();
        product.setMaSP("SP01");
        product.setSoLuongTon(9);
        var receipt = new KhoSo();
        receipt.setSanPham(product);
        receipt.setLoai("nhap");
        receipt.setSoLuong(4);
        when(ledger.findById(10)).thenReturn(Optional.of(receipt));
        assertEquals(5L, controller.xoaPhieu(10).get("tonMoi"));
        assertEquals(5, product.getSoLuongTon());
        verify(ledger).flush();
        verify(ledger).delete(receipt);

        product.setSoLuongTon(2);
        assertThrows(ResponseStatusException.class, () -> controller.xoaPhieu(10));
        verify(ledger, times(1)).delete(receipt);
        assertEquals(2, product.getSoLuongTon());
    }

    @Test
    void deletingExportsRestoresStockButDeletingSalesHistoryDoesNot() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var controller = new KhoController(products, ledger);
        var product = new SanPham();
        product.setMaSP("SP02");
        product.setSoLuongTon(7);
        var record = new KhoSo();
        record.setSanPham(product);
        record.setLoai("xuat");
        record.setSoLuong(3);
        when(ledger.findById(20)).thenReturn(Optional.of(record));
        assertEquals(10L, controller.xoaPhieu(20).get("tonMoi"));
        assertEquals(10, product.getSoLuongTon());
        verify(ledger).flush();

        record.setLoai("ban");
        assertEquals(10L, controller.xoaPhieu(20).get("tonMoi"));
        assertEquals(10, product.getSoLuongTon());
        verify(ledger, times(2)).delete(record);
    }

    @Test
    void stockAdjustmentIncreasesStockAndWritesImportEntry() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var controller = new KhoController(products, ledger);
        var product = new SanPham();
        product.setMaSP("FD02");
        product.setSoLuongTon(5);
        when(products.findById("FD02")).thenReturn(Optional.of(product));

        var request = new KhoController.DieuChinhTonDto();
        request.maSP = "FD02"; request.tonCu = 5; request.tonMoi = 9;
        request.ghiChu = "Kiểm kê bổ sung";
        assertEquals(9, controller.dieuChinhTon(request).get("tonMoi"));
        assertEquals(9, product.getSoLuongTon());
        verify(ledger).save(argThat(k -> "nhap".equals(k.getLoai())
            && k.getSoLuong() == 4 && k.getGhiChu().contains("Kiểm kê bổ sung")));
    }

    @Test
    void stockAdjustmentDecreasesStockAndWritesExportEntry() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var controller = new KhoController(products, ledger);
        var product = new SanPham();
        product.setMaSP("FD02");
        product.setSoLuongTon(5);
        when(products.findById("FD02")).thenReturn(Optional.of(product));

        var request = new KhoController.DieuChinhTonDto();
        request.maSP = "FD02"; request.tonCu = 5; request.tonMoi = 2;
        assertEquals(2, controller.dieuChinhTon(request).get("tonMoi"));
        verify(ledger).save(argThat(k -> "xuat".equals(k.getLoai()) && k.getSoLuong() == 3));
    }

    @Test
    void invalidOrOutdatedAdjustmentCannotWriteStock() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var controller = new KhoController(products, ledger);
        var product = new SanPham();
        product.setMaSP("FD02");
        product.setSoLuongTon(5);
        when(products.findById("FD02")).thenReturn(Optional.of(product));

        var request = new KhoController.DieuChinhTonDto();
        request.maSP = "FD02"; request.tonCu = 5; request.tonMoi = -1;
        assertThrows(ResponseStatusException.class, () -> controller.dieuChinhTon(request));
        request.tonMoi = 4; request.tonCu = 6;
        assertThrows(ResponseStatusException.class, () -> controller.dieuChinhTon(request));
        request.tonCu = 5; request.tonMoi = 5;
        assertEquals(5, controller.dieuChinhTon(request).get("tonMoi"));
        verify(ledger, never()).save(any(KhoSo.class));
        assertEquals(5, product.getSoLuongTon());
    }

    @Test
    void activeSavedProductsAndWarehouseTransactionsAppearInBothLists() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var first = new SanPham(); first.setMaSP("SP001"); first.setTenSP("Nồi cơm điện");
        first.setSoLuongTon(7); first.setTrangThai("Đang kinh doanh");
        var second = new SanPham(); second.setMaSP("SP003"); second.setTenSP("Quạt điện");
        second.setSoLuongTon(3); second.setTrangThai("Đang kinh doanh");
        when(products.findAll()).thenReturn(java.util.List.of(first, second));
        var receipt = new KhoSo();
        org.springframework.test.util.ReflectionTestUtils.setField(receipt, "id", 41);
        receipt.setSanPham(first); receipt.setLoai("nhap"); receipt.setSoLuong(7);
        receipt.setNgay(java.time.LocalDate.of(2026, 12, 3));
        when(ledger.findAllByOrderByIdDesc()).thenReturn(java.util.List.of(receipt));

        var controller = new KhoController(products, ledger);
        assertEquals(java.util.List.of("SP001", "SP003"), controller.tonKho().stream()
            .map(row -> row.get("maSP")).toList());
        assertEquals("SP001", controller.so().get(0).get("maSP"));
        assertEquals("nhap", controller.so().get(0).get("loai"));
    }

    @Test
    void archivedProductLedgerRemainsVisibleAndCannotBeModified() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var product = new SanPham();
        product.setMaSP("DELABCDEF1234567890");
        product.setTenSP("Sản phẩm lịch sử");
        product.setTrangThai("Đã xóa");
        product.setSoLuongTon(0);
        var receipt = new KhoSo();
        org.springframework.test.util.ReflectionTestUtils.setField(receipt, "id", 57);
        receipt.setSanPham(product);
        receipt.setLoai("nhap");
        receipt.setSoLuong(12);
        receipt.setNgay(java.time.LocalDate.of(2026, 12, 3));
        when(ledger.findAllByOrderByIdDesc()).thenReturn(java.util.List.of(receipt));
        when(ledger.findById(57)).thenReturn(Optional.of(receipt));

        var controller = new KhoController(products, ledger);
        assertEquals(java.util.List.of(), controller.tonKho());
        var history = controller.so();
        assertEquals(1, history.size());
        assertEquals(true, history.get(0).get("daLuuTru"));
        assertEquals(12, history.get(0).get("soLuong"));
        assertEquals("nhap", history.get(0).get("loai"));

        var change = new KhoController.SuaPhieuDto();
        change.loai = "nhap"; change.soLuong = 13;
        assertThrows(ResponseStatusException.class, () -> controller.suaPhieu(57, change));
        assertThrows(ResponseStatusException.class, () -> controller.xoaPhieu(57));
        verify(ledger, never()).delete(any(KhoSo.class));
        verify(ledger, never()).save(any(KhoSo.class));
    }

}
