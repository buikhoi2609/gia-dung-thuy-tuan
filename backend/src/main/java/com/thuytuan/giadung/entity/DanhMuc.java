package com.thuytuan.giadung.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "DanhMuc")
public class DanhMuc {
    @Id @Column(name = "MaDM", length = 20)
    @NotBlank(message = "Ma danh muc khong duoc de trong")
    private String maDM;

    @Column(name = "TenDM", nullable = false, length = 100)
    @NotBlank(message = "Ten danh muc khong duoc de trong")
    private String tenDM;

    @Column(name = "MoTa", length = 255)
    private String moTa;

    @OneToMany(mappedBy = "danhMuc", cascade = CascadeType.ALL, orphanRemoval = false)
    @JsonIgnore
    private List<SanPham> sanPhams = new ArrayList<>();

    public DanhMuc() {}
    public DanhMuc(String maDM, String tenDM, String moTa) { this.maDM = maDM; this.tenDM = tenDM; this.moTa = moTa; }
    public String getMaDM() { return maDM; } public void setMaDM(String v) { this.maDM = v; }
    public String getTenDM() { return tenDM; } public void setTenDM(String v) { this.tenDM = v; }
    public String getMoTa() { return moTa; } public void setMoTa(String v) { this.moTa = v; }
    public List<SanPham> getSanPhams() { return sanPhams; }
}
