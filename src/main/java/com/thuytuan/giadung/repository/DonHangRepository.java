package com.ankhang.giadung.repository;

import com.ankhang.giadung.entity.DonHang;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DonHangRepository extends JpaRepository<DonHang, String> {
    List<DonHang> findByTrangThai(String trangThai);
    List<DonHang> findByMaDHContainingIgnoreCase(String q);
}
