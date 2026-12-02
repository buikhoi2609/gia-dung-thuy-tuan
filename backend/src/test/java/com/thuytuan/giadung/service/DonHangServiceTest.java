package com.thuytuan.giadung.service;

import com.thuytuan.giadung.dto.OrderItemDto;
import com.thuytuan.giadung.dto.OrderRequest;
import com.thuytuan.giadung.entity.DonHang;
import com.thuytuan.giadung.entity.KhachHang;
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
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DonHangServiceTest {
    private final DonHangRepository orders = mock(DonHangRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final SanPhamRepository products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final TaiKhoanRepository users = mock(TaiKhoanRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final KhoSoRepository ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final KhachHangRepository customers = mock(KhachHangRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final DonHangService service = new DonHangService(orders, products, users, customers, ledger);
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
    void missingEmployeeIsRejectedBeforeLookup() {
        var error = assertThrows(ResponseStatusException.class, () -> service.create(new OrderRequest()));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(users, orders);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void missingStatusCannotOverwriteOrder(String status) {
        var error = assertThrows(ResponseStatusException.class, () -> service.confirm("DH01", status));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(orders, ledger);
    }

    @Test
    void rejectsDuplicateProductBeforeWritingInventoryOrOrder() {
        OrderRequest request = request();
        request.trangThai = "Đã xác nhận";
        OrderItemDto duplicate = new OrderItemDto();
        duplicate.maSP = "sp01";
        duplicate.soLuong = 4;
        when(products.findById("sp01")).thenReturn(Optional.of(product));
        request.items = List.of(request.items.get(0), duplicate);

        var error = assertThrows(ResponseStatusException.class, () -> service.create(request));
        assertEquals(400, error.getStatusCode().value());
        assertTrue(error.getReason().contains("chỉ được xuất hiện một lần"));
        assertEquals(5, product.getSoLuongTon());
        verify(products, never()).save(any());
        verify(orders, never()).save(any());
        verifyNoInteractions(ledger);
    }

    @Test
    void rejectsZeroQuantityWithoutSavingOrder() {
        OrderRequest request = request();
        request.items.get(0).soLuong = 0;

        var error = assertThrows(ResponseStatusException.class, () -> service.create(request));
        assertEquals(400, error.getStatusCode().value());
        verify(orders, never()).save(any());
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

    @Test
    void savesNewCustomerAndLinksItToTheOrder() {
        OrderRequest request = request();
        request.khachHangMoi = newCustomer();
        when(customers.save(any(KhachHang.class))).thenAnswer(invocation -> invocation.getArgument(0));

        KhachHang customer = service.create(request).getKhachHang();

        assertTrue(customer.getMaKH().matches("KH[0-9a-f]{18}"));
        assertEquals("Khách mới", customer.getHoTen());
        assertEquals("0900000000", customer.getSoDienThoai());
        assertEquals("new@example.com", customer.getEmail());
        assertEquals("Hà Nội", customer.getDiaChi());
        verify(customers).save(customer);
    }

    @Test
    void rejectsCombiningNewAndExistingCustomers() {
        OrderRequest request = request();
        request.maKH = "KH001";
        request.khachHangMoi = newCustomer();

        assertThrows(ResponseStatusException.class, () -> service.create(request));

        verifyNoInteractions(customers);
        verify(orders, never()).save(any());
    }

    private OrderRequest.CustomerUpdate newCustomer() {
        var customer = new OrderRequest.CustomerUpdate();
        customer.hoTen = " Khách mới ";
        customer.soDienThoai = "0900000000";
        customer.email = "new@example.com";
        customer.diaChi = "Hà Nội";
        return customer;
    }
}
