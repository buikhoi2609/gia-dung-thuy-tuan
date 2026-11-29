package com.thuytuan.giadung.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity @Table(name = "ChiTietDonHang")
@IdClass(ChiTietId.class)
public class ChiTietDonHang {
    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "MaDH", nullable = false)
    @JsonIgnore
    private DonHang donHang;

    @Id
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "MaSP", nullable = false)
    private SanPham sanPham;

    @Column(name = "SoLuong", nullable = false)
    private Integer soLuong = 1;

    @Column(name = "DonGia", nullable = false, precision = 18, scale = 0)
    private BigDecimal donGia = BigDecimal.ZERO;

    public ChiTietDonHang() {}
    public DonHang getDonHang() { return donHang; } public void setDonHang(DonHang v) { this.donHang = v; }
    public SanPham getSanPham() { return sanPham; } public void setSanPham(SanPham v) { this.sanPham = v; }
    public Integer getSoLuong() { return soLuong; } public void setSoLuong(Integer v) { this.soLuong = v; }
    public BigDecimal getDonGia() { return donGia; } public void setDonGia(BigDecimal v) { this.donGia = v; }
}
