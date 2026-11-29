package com.thuytuan.giadung.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrderRequest {
    public String maDH;
    public String maNV;
    public String maKH;
    public LocalDate ngayDatHang = LocalDate.now();
    public String phuongThucThanhToan = "Tiền mặt";
    public String trangThai = "Chờ xử lý";
    public List<OrderItemDto> items = new ArrayList<>();
}
