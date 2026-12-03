package com.thuytuan.giadung.service;

import com.thuytuan.giadung.dto.OrderItemDto;
import com.thuytuan.giadung.dto.OrderRequest;
import com.thuytuan.giadung.entity.DonHang;
import com.thuytuan.giadung.entity.DoanhThuLuuTru;
import com.thuytuan.giadung.entity.ChiTietDonHang;
import com.thuytuan.giadung.entity.KhachHang;
import com.thuytuan.giadung.entity.SanPham;
import com.thuytuan.giadung.entity.TaiKhoan;
import com.thuytuan.giadung.repository.DonHangRepository;
import com.thuytuan.giadung.repository.DoanhThuLuuTruRepository;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DonHangServiceTest {
    private final DonHangRepository orders = mock(DonHangRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final SanPhamRepository products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final TaiKhoanRepository users = mock(TaiKhoanRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final KhoSoRepository ledger = mock(KhoSoRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final KhachHangRepository customers = mock(KhachHangRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final DoanhThuLuuTruRepository archivedRevenue = mock(DoanhThuLuuTruRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final CustomerCodeService customerCodes = mock(CustomerCodeService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
    private final DonHangService service = new DonHangService(orders, products, users, customers, ledger, archivedRevenue, customerCodes);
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
    void cannotCreateNewOrderWhenProductHasZeroStock() {
        OrderRequest orderRequest = request();
        product.setSoLuongTon(0);
        var error = assertThrows(ResponseStatusException.class, () -> service.create(orderRequest));
        assertEquals(400, error.getStatusCode().value());
        assertTrue(error.getReason().contains("hết hàng"));
        verify(orders, never()).save(any());
        verifyNoInteractions(ledger, customers);
    }

    @Test
    void cannotCreateNewOrderWhenRequestedQuantityExceedsAvailableStock() {
        OrderRequest orderRequest = request();
        product.setSoLuongTon(1);
        var error = assertThrows(ResponseStatusException.class, () -> service.create(orderRequest));
        assertEquals(400, error.getStatusCode().value());
        assertTrue(error.getReason().contains("Không đủ tồn kho"));
        verify(orders, never()).save(any());
        verifyNoInteractions(ledger, customers);
    }

    @Test
    void canCreateNewOrderWhenAtLeastOneItemIsInStockAndQuantityFits() {
        OrderRequest orderRequest = request();
        orderRequest.items.get(0).soLuong = 1;
        product.setSoLuongTon(1);
        DonHang order = service.create(orderRequest);
        assertEquals("Mới", order.getTrangThai());
        assertEquals(1, product.getSoLuongTon());
        verify(orders).save(any(DonHang.class));
        verifyNoInteractions(ledger);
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
        when(customerCodes.nextCode()).thenReturn("KH482719");
        when(customers.save(any(KhachHang.class))).thenAnswer(invocation -> invocation.getArgument(0));

        KhachHang customer = service.create(request).getKhachHang();

        assertEquals("KH482719", customer.getMaKH());
        assertTrue(customer.getMaKH().matches("KH[0-9]{6}"));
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
    @Test
    void deletingCompletedOrderRemovesOrderButKeepsRevenueAndDeductedStock() {
        DonHang order = new DonHang();
        order.setMaDH("DH100");
        order.setTrangThai("Hoàn tất");
        order.setDaTruKho(true);
        order.setNgayDatHang(LocalDate.of(2026, 12, 3));
        order.setTongTien(BigDecimal.valueOf(15000));
        product.setMaSP("FD02");
        product.setSoLuongTon(4);
        var line = new ChiTietDonHang();
        line.setSanPham(product);
        line.setSoLuong(2);
        order.getChiTiet().add(line);
        when(orders.findById("DH100")).thenReturn(Optional.of(order));
        when(archivedRevenue.saveAndFlush(any(DoanhThuLuuTru.class)))
            .thenAnswer(call -> call.getArgument(0));

        service.delete("DH100");

        verify(archivedRevenue).saveAndFlush(argThat(saved ->
            "DH100".equals(saved.getMaDH())
            && saved.getNgayDatHang().equals(LocalDate.of(2026, 12, 3))
            && saved.getTongTien().compareTo(BigDecimal.valueOf(15000)) == 0));
        verify(orders).delete(order);
        assertTrue(order.getChiTiet().isEmpty());
        verify(orders, times(2)).flush();
        verify(products, never()).save(any(SanPham.class));
        assertEquals(4, product.getSoLuongTon());
    }

    @Test
    void deletingUnfinishedConfirmedOrderRestoresStockButDoesNotSaveRevenue() {
        DonHang order = new DonHang();
        order.setMaDH("DH200");
        order.setTrangThai("Đã xác nhận");
        order.setDaTruKho(true);
        product.setMaSP("FD02");
        product.setSoLuongTon(4);
        var line = new ChiTietDonHang();
        line.setSanPham(product);
        line.setSoLuong(2);
        order.getChiTiet().add(line);
        when(orders.findById("DH200")).thenReturn(Optional.of(order));

        service.delete("DH200");

        assertEquals(6, product.getSoLuongTon());
        verify(products).save(product);
        verifyNoInteractions(archivedRevenue);
        verify(orders).delete(order);
    }

    @Test
    void deletingCancelledOrderDoesNotCreateRevenueOrRestoreStockTwice() {
        DonHang order = new DonHang();
        order.setMaDH("DH300");
        order.setTrangThai("Đã hủy");
        order.setDaTruKho(false);
        when(orders.findById("DH300")).thenReturn(Optional.of(order));

        service.delete("DH300");

        verifyNoInteractions(archivedRevenue);
        verify(products, never()).save(any(SanPham.class));
        verify(orders).delete(order);
    }

    @Test
    void deletingOrderKeepsCustomerEvenWhenItWasTheirOnlyOrder() {
        var customer = new KhachHang();
        customer.setMaKH("KH01");
        var order = new DonHang();
        order.setMaDH("DH400");
        order.setKhachHang(customer);
        order.setTrangThai("Mới");
        order.setDaTruKho(false);
        when(orders.findById("DH400")).thenReturn(Optional.of(order));

        service.delete("DH400");

        verify(orders).delete(order);
        verify(customers, never()).delete(any(KhachHang.class));
        verify(customers, never()).deleteById(anyString());
        verifyNoInteractions(archivedRevenue);
    }

    @Test
    void deletingCompletedOrderKeepsCustomerAndSalesRevenue() {
        var customer = new KhachHang();
        customer.setMaKH("KH02");
        var order = new DonHang();
        order.setMaDH("DH500");
        order.setKhachHang(customer);
        order.setTrangThai("Hoàn tất");
        order.setNgayDatHang(LocalDate.of(2026, 12, 3));
        order.setTongTien(BigDecimal.valueOf(15000));
        order.setDaTruKho(true);
        when(orders.findById("DH500")).thenReturn(Optional.of(order));

        service.delete("DH500");

        verify(orders).delete(order);
        verify(customers, never()).delete(any(KhachHang.class));
        verify(archivedRevenue).saveAndFlush(argThat(r ->
            r.getMaDH().equals("DH500") && r.getTongTien().compareTo(BigDecimal.valueOf(15000)) == 0));
    }

}
