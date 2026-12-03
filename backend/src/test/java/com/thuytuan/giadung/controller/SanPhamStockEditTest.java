package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.KhoSo;
import com.thuytuan.giadung.entity.DanhMuc;
import com.thuytuan.giadung.entity.SanPham;
import com.thuytuan.giadung.repository.DanhMucRepository;
import com.thuytuan.giadung.repository.NhaCungCapRepository;
import com.thuytuan.giadung.repository.SanPhamRepository;
import com.thuytuan.giadung.repository.KhoSoRepository;
import com.thuytuan.giadung.service.CodeRenameService;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SanPhamStockEditTest {
    private static SanPhamController controller(SanPhamRepository p, KhoSoRepository l, CodeRenameService renamer) {
        return new SanPhamController(p,
            mock(DanhMucRepository.class, withSettings().mockMaker(MockMakers.PROXY)),
            mock(NhaCungCapRepository.class, withSettings().mockMaker(MockMakers.PROXY)),
            renamer, l);
    }

    @Test
    void changingStockAndCodeUpdatesHistoryAndKeepsStockAudit() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var renamer = mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var old = new SanPham(); old.setMaSP("FD02"); old.setSoLuongTon(5);
        var changed = new SanPham(); changed.setMaSP("SP000099"); changed.setSoLuongTon(5);
        when(products.findById("FD02")).thenReturn(Optional.of(old));
        when(products.findById("SP000099")).thenReturn(Optional.of(changed));
        when(renamer.renameProduct("FD02", "SP000099")).thenReturn("SP000099");

        var dto = new SanPhamController.StockEditDto();
        dto.maMoi = " SP000099 "; dto.tonCu = 5; dto.tonMoi = 8; dto.ghiChu = "Kiểm kê";
        var result = controller(products, ledger, renamer).updateStockAndCode("FD02", dto);
        assertEquals("SP000099", result.get("maSP"));
        assertEquals(8, result.get("tonMoi"));
        assertEquals(8, changed.getSoLuongTon());
        verify(renamer).renameProduct("FD02", "SP000099");
        verify(ledger).save(argThat(record ->
            "SP000099".equals(record.getSanPham().getMaSP())
            && "nhap".equals(record.getLoai())
            && record.getSoLuong() == 3
            && record.getGhiChu().contains("Kiểm kê")));
    }

    @Test
    void renameOnlyDoesNotCreateFalseStockMovement() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var renamer = mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var old = new SanPham(); old.setMaSP("SP369"); old.setSoLuongTon(12);
        var changed = new SanPham(); changed.setMaSP("SP000999"); changed.setSoLuongTon(12);
        when(products.findById("SP369")).thenReturn(Optional.of(old));
        when(products.findById("SP000999")).thenReturn(Optional.of(changed));
        when(renamer.renameProduct("SP369", "SP000999")).thenReturn("SP000999");

        var dto = new SanPhamController.StockEditDto();
        dto.maMoi = "SP000999"; dto.tonCu = 12; dto.tonMoi = 12;
        assertEquals("SP000999", controller(products, ledger, renamer)
            .updateStockAndCode("SP369", dto).get("maSP"));
        verify(ledger, never()).save(any(KhoSo.class));
        verify(products, never()).save(any(SanPham.class));
    }

    @Test
    void rejectedStockOrDuplicateCodeDoesNotCreateLedgerEntry() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var renamer = mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var product = new SanPham(); product.setMaSP("FD02"); product.setSoLuongTon(5);
        when(products.findById("FD02")).thenReturn(Optional.of(product));
        var dto = new SanPhamController.StockEditDto();
        dto.maMoi = "SP000003"; dto.tonCu = 6; dto.tonMoi = 4;
        assertThrows(ResponseStatusException.class,
            () -> controller(products, ledger, renamer).updateStockAndCode("FD02", dto));
        verifyNoInteractions(renamer);

        dto.tonCu = 5;
        when(renamer.renameProduct("FD02", "SP000003")).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, "Mã mới đã tồn tại"));
        assertEquals(HttpStatus.CONFLICT,
            assertThrows(ResponseStatusException.class,
                () -> controller(products, ledger, renamer).updateStockAndCode("FD02", dto)).getStatusCode());
        verify(ledger, never()).save(any(KhoSo.class));
    }

    @Test
    void deletedProductsDisappearFromListAndCanStillBeRetrievedForHistory() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var renamer = mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var first = new SanPham(); first.setMaSP("FD02"); first.setTrangThai("Đã xóa");
        var second = new SanPham(); second.setMaSP("SP369"); second.setTrangThai(" Đã xóa  ");
        var visible = new SanPham(); visible.setMaSP("SP900"); visible.setTrangThai("Đang kinh doanh");
        when(products.findAll()).thenReturn(List.of(first, second, visible));
        when(products.findById("FD02")).thenReturn(Optional.of(first));
        var api = controller(products, ledger, renamer);
        assertEquals(List.of(visible), api.all(null, null, null));
        assertEquals(first, api.one("FD02"));
    }
    @Test
    void creatingProductWithPreviouslyDeletedCodeReleasesOldCodeAndSavesNewProduct() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var renamer = mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var categories = mock(DanhMucRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var suppliers = mock(NhaCungCapRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var category = new DanhMuc();
        when(categories.findById("DM01")).thenReturn(Optional.of(category));
        when(products.save(any(SanPham.class))).thenAnswer(inv -> inv.getArgument(0));
        var api = new SanPhamController(products, categories, suppliers, renamer, ledger);

        var dto = new SanPhamController.SanPhamDto();
        dto.maSP = " SP000001 "; dto.maDM = "DM01"; dto.tenSP = "Máy giặt mới";
        var created = api.create(dto);
        assertEquals("SP000001", created.getMaSP());
        assertEquals("Máy giặt mới", created.getTenSP());
        verify(renamer).freeDeletedProductCode("SP000001");
        verify(products).save(argThat(p -> "SP000001".equals(p.getMaSP())
            && "Máy giặt mới".equals(p.getTenSP())));
    }

    @Test
    void createWithInvalidCodeDoesNotMoveHistoricalRows() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var renamer = mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var categories = mock(DanhMucRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        when(categories.findById("DM01")).thenReturn(Optional.of(new DanhMuc()));
        var api = new SanPhamController(products, categories,
            mock(NhaCungCapRepository.class, withSettings().mockMaker(MockMakers.PROXY)), renamer, ledger);
        var dto = new SanPhamController.SanPhamDto();
        dto.maSP = "INVALID"; dto.maDM = "DM01"; dto.tenSP = "Test";
        assertThrows(ResponseStatusException.class, () -> api.create(dto));
        verifyNoInteractions(renamer);
        verify(products, never()).save(any(SanPham.class));
    }

    @Test
    void automaticallyGeneratedProductIdMatchesSixDigits() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var renamer = mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var categories = mock(DanhMucRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        when(categories.findById("DM01")).thenReturn(Optional.of(new DanhMuc()));
        when(products.save(any(SanPham.class))).thenAnswer(inv -> inv.getArgument(0));
        var api = new SanPhamController(products, categories,
            mock(NhaCungCapRepository.class, withSettings().mockMaker(MockMakers.PROXY)), renamer, ledger);
        var dto = new SanPhamController.SanPhamDto();
        dto.maSP = ""; dto.maDM = "DM01"; dto.tenSP = "Sản phẩm mới";
        var result = api.create(dto);
        assertTrue(result.getMaSP().matches("SP[0-9]{6}"));
        verify(products).existsById(result.getMaSP());
        verify(products).save(any(SanPham.class));
    }

    @Test
    void rejectsProductCodeWithWrongFormatBeforeSavingToSql() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var renamer = mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var categories = mock(DanhMucRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        when(categories.findById("DM01")).thenReturn(Optional.of(new DanhMuc()));
        var api = new SanPhamController(products, categories,
            mock(NhaCungCapRepository.class, withSettings().mockMaker(MockMakers.PROXY)), renamer, ledger);
        var dto = new SanPhamController.SanPhamDto();
        dto.maSP = "SP123"; dto.maDM = "DM01"; dto.tenSP = "Không hợp lệ";
        assertEquals(HttpStatus.BAD_REQUEST,
            assertThrows(ResponseStatusException.class, () -> api.create(dto)).getStatusCode());
        verify(products, never()).save(any(SanPham.class));
        verifyNoInteractions(renamer);
    }

    @Test
    void editingLegacyProductKeepsExistingCodeWithoutDataMigration() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var renamer = mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var categories = mock(DanhMucRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var old = new SanPham(); old.setMaSP("SP02");
        when(products.findById("SP02")).thenReturn(Optional.of(old));
        when(categories.findById("DM01")).thenReturn(Optional.of(new DanhMuc()));
        when(renamer.renameProduct("SP02", "SP02")).thenReturn("SP02");
        when(products.save(any(SanPham.class))).thenAnswer(inv -> inv.getArgument(0));
        var api = new SanPhamController(products, categories,
            mock(NhaCungCapRepository.class, withSettings().mockMaker(MockMakers.PROXY)), renamer, ledger);
        var dto = new SanPhamController.SanPhamDto();
        dto.maSP = "SP02"; dto.maDM = "DM01"; dto.tenSP = "Giữ mã cũ";
        assertEquals("SP02", api.update("SP02", dto).getMaSP());
        verify(renamer).renameProduct("SP02", "SP02");
    }

    @Test
    void deletingProductDelegatesToCodeReleasingArchiveOperation() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var renamer = mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        when(renamer.deleteProductInDatabase("sp1")).thenReturn("deleted");
        assertEquals("deleted", controller(products, ledger, renamer).delete("sp1").get("mode"));
        verify(renamer).deleteProductInDatabase("sp1");
        verify(products, never()).save(any(SanPham.class));
    }

    @Test
    void archivedProductCodesAreExcludedFromCatalogEvenIfStateIsIncorrect() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var archive = new SanPham(); archive.setMaSP("DEL334277CA539D46B6");
        archive.setTrangThai("Đang kinh doanh");
        var active = new SanPham(); active.setMaSP("ABC123");
        active.setTrangThai("Đang kinh doanh");
        when(products.findAll()).thenReturn(List.of(archive, active));
        assertEquals(List.of(active), controller(products,
            mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY)),
            mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS))).all(null, null, null));
    }

    @Test
    void storedActiveProductsWithPreviouslyRetiredCodesAppearInCatalog() {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var first = new SanPham(); first.setMaSP("SP001"); first.setTrangThai("Đang kinh doanh");
        var second = new SanPham(); second.setMaSP("SP003"); second.setTrangThai("Đang kinh doanh");
        when(products.findAll()).thenReturn(List.of(first, second));
        var api = controller(products,
            mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY)),
            mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS)));
        assertEquals(List.of(first, second), api.all(null, null, null));
    }

}
