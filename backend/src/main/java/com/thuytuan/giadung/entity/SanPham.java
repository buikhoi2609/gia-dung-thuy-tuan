package com.thuytuan.giadung.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

@Entity @Table(name = "SanPham")
public class SanPham {
    @Id @Column(name = "MaSP", length = 20)
    @NotBlank(message = "Ma SP khong duoc de trong")
    private String maSP;

    @Column(name = "TenSP", nullable = false, length = 150)
    @NotBlank(message = "Ten SP khong duoc de trong")
    private String tenSP;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "MaDM", nullable = false)
    @JsonIgnoreProperties("sanPhams")
    private DanhMuc danhMuc;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "MaNCC")
    @JsonIgnore
    private NhaCungCap nhaCungCap;

    @Column(name = "DonViTinh", length = 20)
    private String donViTinh = "Cái";

    @Column(name = "GiaNhap", nullable = false, precision = 18, scale = 0)
    @DecimalMin(value = "0", message = "Gia nhap >= 0")
    private BigDecimal giaNhap = BigDecimal.ZERO;

    @Column(name = "GiaBan", nullable = false, precision = 18, scale = 0)
    @DecimalMin(value = "0", message = "Gia ban >= 0")
    private BigDecimal giaBan = BigDecimal.ZERO;

    @Column(name = "SoLuongTon", nullable = false)
    @Min(value = 0, message = "Ton kho >= 0")
    private Integer soLuongTon = 0;

    @Column(name = "HinhAnh", length = 255)
    private String hinhAnh = "📦";

    @Column(name = "TrangThai", length = 30)
    private String trangThai = "Đang kinh doanh";

    public SanPham() {}
    public String getMaSP() { return maSP; } public void setMaSP(String v) { this.maSP = v; }
    public String getTenSP() { return tenSP; } public void setTenSP(String v) { this.tenSP = v; }
    public DanhMuc getDanhMuc() { return danhMuc; } public void setDanhMuc(DanhMuc v) { this.danhMuc = v; }
    @JsonProperty("maNCC")
    public String getMaNCC() { return nhaCungCap == null ? null : nhaCungCap.getMaNCC(); }
    public void setNhaCungCap(NhaCungCap value) { this.nhaCungCap = value; }
    public String getDonViTinh() { return donViTinh; } public void setDonViTinh(String v) { this.donViTinh = v; }
    public BigDecimal getGiaNhap() { return giaNhap; } public void setGiaNhap(BigDecimal v) { this.giaNhap = v; }
    public BigDecimal getGiaBan() { return giaBan; } public void setGiaBan(BigDecimal v) { this.giaBan = v; }
    public Integer getSoLuongTon() { return soLuongTon; } public void setSoLuongTon(Integer v) { this.soLuongTon = v; }
    public String getHinhAnh() { return hinhAnh; } public void setHinhAnh(String v) { this.hinhAnh = v; }
    public String getTrangThai() { return trangThai; } public void setTrangThai(String v) { this.trangThai = v; }
}
