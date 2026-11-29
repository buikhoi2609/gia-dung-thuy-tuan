package com.thuytuan.giadung.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity @Table(name = "NhanVien")
public class NhanVien {
    @Id @Column(name = "MaNV", length = 20)
    @Size(max = 20)
    @NotBlank(message = "Ma NV khong duoc de trong")
    private String maNV;

    @Column(name = "HoTen", nullable = false, length = 100)
    @Size(max = 100)
    @NotBlank(message = "Ho ten NV khong duoc de trong")
    private String hoTen;

    @Column(name = "SoDienThoai", length = 20)
    @Size(max = 20)
    private String soDienThoai;

    @Column(name = "Email", length = 100)
    @Size(max = 100)
    @Email(message = "Email chua hop le")
    private String email;

    @Column(name = "DiaChi", length = 255)
    @Size(max = 255)
    private String diaChi;

    @Column(name = "ChucVu", length = 100)
    @Size(max = 100)
    private String chucVu = "Nhân viên bán hàng";

    @Column(name = "TenDangNhap", length = 50)
    @Size(max = 50)
    private String tenDangNhap; // lien ket TaiKhoan, co the null

    @Column(name = "TrangThai", length = 30)
    @Size(max = 30)
    private String trangThai = "Đang làm";

    public NhanVien() {}
    public String getMaNV() { return maNV; } public void setMaNV(String v) { this.maNV = v; }
    public String getHoTen() { return hoTen; } public void setHoTen(String v) { this.hoTen = v; }
    public String getSoDienThoai() { return soDienThoai; } public void setSoDienThoai(String v) { this.soDienThoai = v; }
    public String getEmail() { return email; } public void setEmail(String v) { this.email = v; }
    public String getDiaChi() { return diaChi; } public void setDiaChi(String v) { this.diaChi = v; }
    public String getChucVu() { return chucVu; } public void setChucVu(String v) { this.chucVu = v; }
    public String getTenDangNhap() { return tenDangNhap; } public void setTenDangNhap(String v) { this.tenDangNhap = v; }
    public String getTrangThai() { return "Đã nghỉ".equals(trangThai) ? "Nghỉ hẳn" : trangThai; } public void setTrangThai(String v) { this.trangThai = v; }
}
