package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.KhachHang;
import com.thuytuan.giadung.repository.DonHangRepository;
import com.thuytuan.giadung.repository.KhachHangRepository;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import com.thuytuan.giadung.service.CodeRenameService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController
@RequestMapping("/api/khach-hang")
public class KhachHangController {
    private final KhachHangRepository khs;
    private final DonHangRepository orders;
    private final CodeRenameService renamer;
    public KhachHangController(KhachHangRepository k, DonHangRepository o, CodeRenameService renamer) { this.khs = k; this.orders = o; this.renamer = renamer; }

    @GetMapping
    public List<KhachHang> all(@RequestParam(required = false) String q) {
        List<KhachHang> list = khs.findAll();
        if (q != null && !q.isBlank()) {
            String s = q.toLowerCase();
            list = list.stream().filter(k -> k.getHoTen().toLowerCase().contains(s)
                || k.getSoDienThoai().contains(s) || k.getMaKH().toLowerCase().contains(s)).toList();
        }
        return list;
    }

    @GetMapping("/{id}/don-hang")
    public List<Map<String,Object>> history(@PathVariable String id) {
        // lich su mua hang cua khach
        List<Map<String,Object>> out = new ArrayList<>();
        for (var o : orders.findAll()) {
            if (o.getKhachHang() != null && id.equals(o.getKhachHang().getMaKH())) {
                Map<String,Object> m = new LinkedHashMap<>();
                m.put("maDH", o.getMaDH()); m.put("ngay", String.valueOf(o.getNgayDatHang()));
                m.put("tongTien", o.getTongTien()); m.put("trangThai", o.getTrangThai());
                m.put("items", o.getChiTiet().stream().map(c -> Map.of(
                    "ten", c.getSanPham().getTenSP(), "soLuong", c.getSoLuong(),
                    "donGia", c.getDonGia())).toList());
                out.add(m);
            }
        }
        return out;
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public KhachHang create(@Valid @RequestBody KhachHang k) {
        if (khs.existsById(k.getMaKH()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ma KH da ton tai");
        return khs.save(k);
    }

    @PutMapping("/{id}")
    @Transactional
    public KhachHang update(@PathVariable String id, @Valid @RequestBody KhachHang k) {
        KhachHang old = khs.findById(renamer.renameCustomer(id, k.getMaKH()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay " + id));
        old.setHoTen(k.getHoTen()); old.setSoDienThoai(k.getSoDienThoai());
        old.setEmail(k.getEmail()); old.setDiaChi(k.getDiaChi());
        return khs.save(old);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) {
        boolean used = orders.findAll().stream()
            .anyMatch(o -> o.getKhachHang() != null && id.equals(o.getKhachHang().getMaKH()));
        if (used) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "KH da co don hang, khong the xoa");
        khs.deleteById(id);
    }
}
