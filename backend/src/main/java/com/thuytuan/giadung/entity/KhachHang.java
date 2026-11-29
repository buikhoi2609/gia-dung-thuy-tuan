package com.thuytuan.giadung.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity @Table(name = "KhachHang")
public class KhachHang {
    @Id @Column(name = "MaKH", length = 20)
    @NotBlank(message = "Ma KH khong duoc de trong")
    private String maKH;

    @Column(name = "HoTen", nullable = false, length = 100)
    @NotBlank(message = "Ho ten KH khong duoc de trong")
    private String hoTen;

    @Column(name = "SoDienThoai", nullable = false, length = 20)
    @NotBlank(message = "SDT KH khong duoc de trong")
    private String soDienThoai;

    @Column(name = "Email", length = 100)
    @Email(message = "Email chua hop le")
    private String email;

    @Column(name = "DiaChi", length = 255)
    private String diaChi;

    public KhachHang() {}
    public String getMaKH() { return maKH; } public void setMaKH(String v) { this.maKH = v; }
    public String getHoTen() { return hoTen; } public void setHoTen(String v) { this.hoTen = v; }
    public String getSoDienThoai() { return soDienThoai; } public void setSoDienThoai(String v) { this.soDienThoai = v; }
    public String getEmail() { return email; } public void setEmail(String v) { this.email = v; }
    public String getDiaChi() { return diaChi; } public void setDiaChi(String v) { this.diaChi = v; }
}
