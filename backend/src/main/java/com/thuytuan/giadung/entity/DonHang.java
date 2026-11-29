package com.thuytuan.giadung.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "DonHang")
public class DonHang {
    @Id @Column(name = "MaDH", length = 20)
    private String maDH;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "MaNV", nullable = false)
    private TaiKhoan nhanVien;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "MaKH")
    private KhachHang khachHang;

    @Column(name = "DaTruKho", nullable = false)
    private Boolean daTruKho = false;

    @Column(name = "NgayDatHang", nullable = false)
    private LocalDate ngayDatHang = LocalDate.now();

    @Column(name = "TongTien", nullable = false, precision = 18, scale = 0)
    private BigDecimal tongTien = BigDecimal.ZERO;

    @Column(name = "PhuongThucThanhToan", nullable = false, length = 30)
    private String phuongThucThanhToan = "Tiền mặt";

    @Column(name = "TrangThai", length = 30)
    private String trangThai = "Chờ xử lý";

    @OneToMany(mappedBy = "donHang", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ChiTietDonHang> chiTiet = new ArrayList<>();

    public DonHang() {}
    public String getMaDH() { return maDH; } public void setMaDH(String v) { this.maDH = v; }
    public TaiKhoan getNhanVien() { return nhanVien; } public void setNhanVien(TaiKhoan v) { this.nhanVien = v; }
    public KhachHang getKhachHang() { return khachHang; } public void setKhachHang(KhachHang v) { this.khachHang = v; }
    public Boolean getDaTruKho() { return daTruKho; } public void setDaTruKho(Boolean v) { this.daTruKho = v; }
    public LocalDate getNgayDatHang() { return ngayDatHang; } public void setNgayDatHang(LocalDate v) { this.ngayDatHang = v; }
    public BigDecimal getTongTien() { return tongTien; } public void setTongTien(BigDecimal v) { this.tongTien = v; }
    public String getPhuongThucThanhToan() { return phuongThucThanhToan; } public void setPhuongThucThanhToan(String v) { this.phuongThucThanhToan = v; }
    public String getTrangThai() { return trangThai; } public void setTrangThai(String v) { this.trangThai = v; }
    public List<ChiTietDonHang> getChiTiet() { return chiTiet; } public void setChiTiet(List<ChiTietDonHang> v) { this.chiTiet = v; }
}
