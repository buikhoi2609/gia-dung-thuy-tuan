package com.thuytuan.giadung.repository;

import com.thuytuan.giadung.entity.DonHang;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DonHangRepository extends JpaRepository<DonHang, String> {
    List<DonHang> findByTrangThai(String trangThai);
    List<DonHang> findByMaDHContainingIgnoreCase(String q);
    boolean existsByKhachHang_MaKH(String maKH);
}
