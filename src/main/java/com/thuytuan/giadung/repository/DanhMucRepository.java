package com.ankhang.giadung.repository;

import com.ankhang.giadung.entity.DanhMuc;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DanhMucRepository extends JpaRepository<DanhMuc, String> {
}
