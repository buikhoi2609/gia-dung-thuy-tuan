package com.thuytuan.giadung.entity;

import java.io.Serializable;
import java.util.Objects;

public class ChiTietId implements Serializable {
    private String donHang;
    private String sanPham;
    public ChiTietId() {}
    public ChiTietId(String donHang, String sanPham) { this.donHang = donHang; this.sanPham = sanPham; }
    public String getDonHang() { return donHang; } public void setDonHang(String v) { this.donHang = v; }
    public String getSanPham() { return sanPham; } public void setSanPham(String v) { this.sanPham = v; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChiTietId that)) return false;
        return Objects.equals(donHang, that.donHang) && Objects.equals(sanPham, that.sanPham);
    }
    @Override public int hashCode() { return Objects.hash(donHang, sanPham); }
}
