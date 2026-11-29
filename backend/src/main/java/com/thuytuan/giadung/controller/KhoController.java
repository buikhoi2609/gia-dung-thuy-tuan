package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.*;
import com.thuytuan.giadung.repository.*;
import com.thuytuan.giadung.entity.KhoSo;
import com.thuytuan.giadung.entity.SanPham;
import com.thuytuan.giadung.repository.KhoSoRepository;
import com.thuytuan.giadung.repository.SanPhamRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/kho")
public class KhoController {
    private final SanPhamRepository prods;
    private final KhoSoRepository ledger;
    public KhoController(SanPhamRepository p, KhoSoRepository l) { this.prods = p; this.ledger = l; }

    @GetMapping("/ton-kho")
    public List<Map<String,Object>> tonKho() {
        // theo doi ton kho + muc canh bao
        List<Map<String,Object>> out = new ArrayList<>();
        for (SanPham p : prods.findAll()) {
            String muc = p.getSoLuongTon() == 0 ? "Hết hàng" : p.getSoLuongTon() < 15 ? "Sắp hết" : "Ổn định";
            out.add(Map.of("maSP", p.getMaSP(), "tenSP", p.getTenSP(), "ton", p.getSoLuongTon(),
                "donVi", p.getDonViTinh() == null ? "" : p.getDonViTinh(), "muc", muc));
        }
        return out;
    }

    public static class NhapDto {
        public String maSP; public Integer soLuong; public String nhaCungCap; public String ghiChu;
    }

    @PostMapping("/nhap")
    @Transactional
    public Map<String,Object> nhap(@RequestBody NhapDto d) {
        // nhap hang: tang ton + ghi so
        if (d.soLuong == null || d.soLuong < 1)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "So luong nhap >= 1");
        SanPham p = prods.findById(d.maSP)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "SP khong ton tai"));
        p.setSoLuongTon(p.getSoLuongTon() + d.soLuong);
        prods.save(p);
        KhoSo k = new KhoSo();
        k.setSanPham(p); k.setNgay(LocalDate.now()); k.setLoai("nhap"); k.setSoLuong(d.soLuong);
        k.setGhiChu("Nhập " + (d.nhaCungCap == null ? "" : d.nhaCungCap) + (d.ghiChu == null ? "" : " — " + d.ghiChu));
        ledger.save(k);
        return Map.of("maSP", p.getMaSP(), "tonMoi", p.getSoLuongTon());
    }

    @GetMapping("/so")
    public List<Map<String,Object>> so() {
        // so nhap - xuat kho
        List<Map<String,Object>> out = new ArrayList<>();
        for (KhoSo k : ledger.findAllByOrderByIdDesc()) {
            out.add(Map.of("id", k.getId(), "maSP", k.getSanPham().getMaSP(),
                "tenSP", k.getSanPham().getTenSP(), "ngay", String.valueOf(k.getNgay()),
                "loai", k.getLoai(), "soLuong", k.getSoLuong(),
                "ghiChu", k.getGhiChu() == null ? "" : k.getGhiChu()));
        }
        return out;
    }
}
