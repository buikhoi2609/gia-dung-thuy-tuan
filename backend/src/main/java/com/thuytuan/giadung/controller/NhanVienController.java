package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.NhanVien;
import com.thuytuan.giadung.repository.NhanVienRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/nhan-vien") // chi Quan ly (chan o AuthInterceptor)
public class NhanVienController {
    private final NhanVienRepository nvs;
    public NhanVienController(NhanVienRepository n) { this.nvs = n; }

    @GetMapping
    public List<NhanVien> all(@RequestParam(required = false) String q) {
        List<NhanVien> list = nvs.findAll();
        if (q != null && !q.isBlank()) {
            String s = q.toLowerCase();
            list = list.stream().filter(n -> n.getHoTen().toLowerCase().contains(s)
                || n.getMaNV().toLowerCase().contains(s)).toList();
        }
        return list;
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public NhanVien create(@Valid @RequestBody NhanVien n) {
        if (nvs.existsById(n.getMaNV()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ma NV da ton tai");
        return nvs.save(n);
    }

    @PutMapping("/{id}")
    public NhanVien update(@PathVariable String id, @Valid @RequestBody NhanVien n) {
        NhanVien old = nvs.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay " + id));
        old.setHoTen(n.getHoTen()); old.setSoDienThoai(n.getSoDienThoai());
        old.setEmail(n.getEmail()); old.setDiaChi(n.getDiaChi());
        old.setChucVu(n.getChucVu()); old.setTenDangNhap(n.getTenDangNhap());
        old.setTrangThai(n.getTrangThai());
        return nvs.save(old);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) { nvs.deleteById(id); }
}
