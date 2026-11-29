package com.thuytuan.giadung.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrderRequest {
    public String maDH;
    public String maNV;
    public String maKH;
    @Valid
    public CustomerUpdate khachHang;
    @Valid
    public CustomerUpdate khachHangMoi;
    public LocalDate ngayDatHang = LocalDate.now();
    public String phuongThucThanhToan = "Tiền mặt";
    public String trangThai = "Mới";
    public List<OrderItemDto> items = new ArrayList<>();

    public static class CustomerUpdate {
        @Size(max = 100)
        public String hoTen;
        @Size(max = 20)
        public String soDienThoai;
        @Email @Size(max = 100)
        public String email;
        @Size(max = 255)
        public String diaChi;
    }
}
