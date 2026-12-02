package com.thuytuan.giadung.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thuytuan.giadung.entity.DanhMuc;
import com.thuytuan.giadung.entity.NhaCungCap;
import com.thuytuan.giadung.entity.SanPham;
import com.thuytuan.giadung.repository.DanhMucRepository;
import com.thuytuan.giadung.repository.NhaCungCapRepository;
import com.thuytuan.giadung.repository.SanPhamRepository;
import com.thuytuan.giadung.repository.KhoSoRepository;
import com.thuytuan.giadung.service.CodeRenameService;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SanPhamSupplierTest {
    @Test
    void preservesSupplierWhenOmittedAndClearsOnlyWhenRequested() throws Exception {
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var categories = mock(DanhMucRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var suppliers = mock(NhaCungCapRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var renamer = mock(CodeRenameService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        when(renamer.renameProduct("SP01", "SP01")).thenReturn("SP01");
        var controller = new SanPhamController(products, categories, suppliers, renamer, mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY)));

        var supplier = new NhaCungCap();
        supplier.setMaNCC("NCC01");
        var product = new SanPham();
        product.setMaSP("SP01");
        when(products.findById("SP01")).thenReturn(Optional.of(product));
        when(products.save(product)).thenReturn(product);
        when(categories.findById("DM01")).thenReturn(Optional.of(new DanhMuc()));
        when(suppliers.findById("NCC01")).thenReturn(Optional.of(supplier));

        var request = new SanPhamController.SanPhamDto();
        request.maSP = "SP01";
        request.maDM = "DM01";
        request.tenSP = "Sản phẩm thử";
        request.maNCC = " NCC01 ";
        assertEquals("NCC01", controller.update("SP01", request).getMaNCC());

        request.maNCC = null;
        var json = new ObjectMapper().valueToTree(controller.update("SP01", request));
        assertEquals("NCC01", json.get("maNCC").asText());
        assertFalse(json.has("nhaCungCap"));

        request.maNCC = "INVALID";
        assertThrows(ResponseStatusException.class, () -> controller.update("SP01", request));
        assertEquals("NCC01", product.getMaNCC());

        request.maNCC = "";
        assertNull(controller.update("SP01", request).getMaNCC());
    }
}
