package com.thuytuan.giadung.service;

import com.thuytuan.giadung.dto.OrderItemDto;
import com.thuytuan.giadung.dto.OrderRequest;
import com.thuytuan.giadung.entity.DonHang;
import com.thuytuan.giadung.entity.SanPham;
import com.thuytuan.giadung.entity.TaiKhoan;
import com.thuytuan.giadung.repository.DonHangRepository;
import com.thuytuan.giadung.repository.KhachHangRepository;
import com.thuytuan.giadung.repository.KhoSoRepository;
import com.thuytuan.giadung.repository.SanPhamRepository;
import com.thuytuan.giadung.repository.TaiKhoanRepository;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DonHangServiceTest {
    private final DonHangRepository orders = mock(DonHangRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final SanPhamRepository products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final TaiKhoanRepository users = mock(TaiKhoanRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final KhoSoRepository ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final DonHangService service = new DonHangService(
        orders, products, users, mock(KhachHangRepository.class, withSettings().mockMaker(MockMakers.PROXY)), ledger);
    private final SanPham product = new SanPham();

    private OrderRequest request() {
        product.setMaSP("SP01");
        product.setSoLuongTon(5);
        when(products.findById("SP01")).thenReturn(Optional.of(product));
        when(users.findById("NV01")).thenReturn(Optional.of(new TaiKhoan()));
        when(orders.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        OrderItemDto item = new OrderItemDto();
        item.maSP = "SP01";
        item.soLuong = 2;
        OrderRequest request = new OrderRequest();
        request.maNV = "NV01";
        request.items = List.of(item);
        return request;
    }

    @Test
    void newOrderDeductsOnlyOnceWhenConfirmedAndRestoresWhenCancelled() {
        DonHang order = service.create(request());
        assertEquals("Mới", order.getTrangThai());
        assertEquals(5, product.getSoLuongTon());
        assertFalse(order.getDaTruKho());

        when(orders.findById(order.getMaDH())).thenReturn(Optional.of(order));
        service.confirm(order.getMaDH(), "Đã xác nhận");
        service.confirm(order.getMaDH(), "Hoàn tất");
        assertEquals(3, product.getSoLuongTon());
        verify(ledger).save(any());

        service.confirm(order.getMaDH(), "Đã hủy");
        assertEquals(5, product.getSoLuongTon());
        assertFalse(order.getDaTruKho());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"Đã hủy", "Chờ xử lý"})
    void creatingAnOrderWithoutAStockDeductingStatusKeepsInventory(String status) {
        OrderRequest request = request();
        request.trangThai = status;

        DonHang order = service.create(request);

        assertEquals(status == null ? "Mới" : status, order.getTrangThai());
        assertEquals(5, product.getSoLuongTon());
        assertFalse(order.getDaTruKho());
        verifyNoInteractions(ledger);
    }
}
