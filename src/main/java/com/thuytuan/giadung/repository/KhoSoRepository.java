package com.ankhang.giadung.repository;

import com.ankhang.giadung.entity.KhoSo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface KhoSoRepository extends JpaRepository<KhoSo, Integer> {
    List<KhoSo> findAllByOrderByIdDesc();
}
