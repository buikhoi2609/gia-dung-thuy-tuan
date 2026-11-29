package com.thuytuan.giadung.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

@Entity @Table(name = "TaiKhoan")
public class TaiKhoan {
    @Id @Column(name = "MaNV", length = 20)
    private String maNV;

    @Column(name = "TenDangNhap", nullable = false, unique = true, length = 50)
    @NotBlank(message = "Ten dang nhap khong duoc de trong")
    private String tenDangNhap;

    @JsonIgnore
    @Column(name = "MatKhau", nullable = false, length = 100)
    @NotBlank(message = "Mat khau khong duoc de trong")
    private String matKhau; // luu BCrypt

    @Column(name = "HoTen", nullable = false, length = 100)
    private String hoTen;

    @Column(name = "VaiTro", nullable = false, length = 20)
    private String vaiTro = "Nhân viên"; // "Quản lý" | "Nhân viên"

    @Column(name = "NgayTao")
    private LocalDate ngayTao = LocalDate.now();

    public TaiKhoan() {}
    public String getMaNV() { return maNV; } public void setMaNV(String v) { this.maNV = v; }
    public String getTenDangNhap() { return tenDangNhap; } public void setTenDangNhap(String v) { this.tenDangNhap = v; }
    public String getMatKhau() { return matKhau; } public void setMatKhau(String v) { this.matKhau = v; }
    public String getHoTen() { return hoTen; } public void setHoTen(String v) { this.hoTen = v; }
    public String getVaiTro() { return vaiTro; } public void setVaiTro(String v) { this.vaiTro = v; }
    public LocalDate getNgayTao() { return ngayTao; } public void setNgayTao(LocalDate v) { this.ngayTao = v; }
}
