package com.thuytuan.giadung.repository;

import com.thuytuan.giadung.entity.SanPham;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SanPhamRepository extends JpaRepository<SanPham, String> {
    List<SanPham> findByTenSPContainingIgnoreCaseOrMaSPContainingIgnoreCase(String ten, String ma);
    List<SanPham> findByDanhMuc_MaDM(String maDM);
    List<SanPham> findByTrangThai(String trangThai);
    long countByDanhMuc_MaDM(String maDM);
}
