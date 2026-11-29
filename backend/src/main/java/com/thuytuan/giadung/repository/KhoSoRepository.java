package com.thuytuan.giadung.repository;

import com.thuytuan.giadung.entity.KhoSo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface KhoSoRepository extends JpaRepository<KhoSo, Integer> {
    List<KhoSo> findAllByOrderByIdDesc();
}
