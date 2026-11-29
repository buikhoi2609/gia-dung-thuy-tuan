package com.thuytuan.giadung.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity @Table(name = "KhoSo")
public class KhoSo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "MaSP", nullable = false)
    private SanPham sanPham;

    @Column(name = "Ngay", nullable = false)
    private LocalDate ngay = LocalDate.now();

    @Column(name = "Loai", nullable = false, length = 10)
    private String loai = "nhap"; // nhap | ban

    @Column(name = "SoLuong", nullable = false)
    private Integer soLuong = 0;

    @Column(name = "GhiChu", length = 255)
    private String ghiChu;

    public KhoSo() {}
    public Integer getId() { return id; }
    public SanPham getSanPham() { return sanPham; } public void setSanPham(SanPham v) { this.sanPham = v; }
    public LocalDate getNgay() { return ngay; } public void setNgay(LocalDate v) { this.ngay = v; }
    public String getLoai() { return loai; } public void setLoai(String v) { this.loai = v; }
    public Integer getSoLuong() { return soLuong; } public void setSoLuong(Integer v) { this.soLuong = v; }
    public String getGhiChu() { return ghiChu; } public void setGhiChu(String v) { this.ghiChu = v; }
}
