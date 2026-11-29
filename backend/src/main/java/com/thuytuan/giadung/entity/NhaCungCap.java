package com.thuytuan.giadung.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity @Table(name = "NhaCungCap")
public class NhaCungCap {
    @Id @Column(name = "MaNCC", length = 20)
    @NotBlank(message = "Ma NCC khong duoc de trong")
    private String maNCC;

    @Column(name = "TenNCC", nullable = false, length = 150)
    @NotBlank(message = "Ten NCC khong duoc de trong")
    private String tenNCC;

    @Column(name = "SoDienThoai", nullable = false, length = 20)
    @NotBlank(message = "SDT khong duoc de trong")
    @Pattern(regexp = "^[0-9+\\s.()-]{9,20}$", message = "So dien thoai chua hop le")
    private String soDienThoai;

    @Column(name = "Email", length = 100)
    @Email(message = "Email chua hop le")
    private String email;

    @Column(name = "DiaChi", length = 255)
    private String diaChi;

    @Column(name = "TrangThai", length = 30)
    private String trangThai = "Đang hợp tác";

    public NhaCungCap() {}
    public String getMaNCC() { return maNCC; } public void setMaNCC(String v) { this.maNCC = v; }
    public String getTenNCC() { return tenNCC; } public void setTenNCC(String v) { this.tenNCC = v; }
    public String getSoDienThoai() { return soDienThoai; } public void setSoDienThoai(String v) { this.soDienThoai = v; }
    public String getEmail() { return email; } public void setEmail(String v) { this.email = v; }
    public String getDiaChi() { return diaChi; } public void setDiaChi(String v) { this.diaChi = v; }
    public String getTrangThai() { return trangThai; } public void setTrangThai(String v) { this.trangThai = v; }
}
