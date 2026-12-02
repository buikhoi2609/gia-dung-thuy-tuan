package com.thuytuan.giadung.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Revenue snapshot retained after a completed order is deleted.
 * Does not reference the deleted order (no foreign key).
 */
@Entity
@Table(name = "DoanhThuLuuTru")
public class DoanhThuLuuTru {
    @Id
    @Column(name = "MaDH", length = 20)
    private String maDH;

    @Column(name = "NgayDatHang", nullable = false)
    private LocalDate ngayDatHang;

    @Column(name = "TongTien", nullable = false, precision = 18, scale = 0)
    private BigDecimal tongTien;

    public DoanhThuLuuTru() {}
    public DoanhThuLuuTru(String maDH, LocalDate ngayDatHang, BigDecimal tongTien) {
        this.maDH = maDH;
        this.ngayDatHang = ngayDatHang;
        this.tongTien = tongTien;
    }
    public String getMaDH() { return maDH; }
    public LocalDate getNgayDatHang() { return ngayDatHang; }
    public BigDecimal getTongTien() { return tongTien; }
}
