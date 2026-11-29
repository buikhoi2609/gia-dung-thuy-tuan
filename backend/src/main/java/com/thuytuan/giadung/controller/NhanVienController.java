package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.NhanVien;
import com.thuytuan.giadung.repository.NhanVienRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/nhan-vien") // chi Quan ly (chan o AuthInterceptor)
public class NhanVienController {
    private final NhanVienRepository nvs;
    public NhanVienController(NhanVienRepository n) { this.nvs = n; }

    @GetMapping
    public List<NhanVien> all(@RequestParam(required = false) String q,
                              @RequestParam(required = false) String trangThai) {
        String query = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
        String status = "Đã nghỉ".equals(trangThai) ? "Nghỉ hẳn" : trangThai;
        return nvs.findAll().stream()
            .filter(n -> status == null || status.isBlank() || status.equals(n.getTrangThai()))
            .filter(n -> query.isEmpty() || Stream.of(n.getMaNV(), n.getHoTen(), n.getSoDienThoai(),
                    n.getEmail(), n.getChucVu(), n.getTenDangNhap())
                .anyMatch(value -> value != null && value.toLowerCase(Locale.ROOT).contains(query)))
            .sorted(Comparator.comparing(NhanVien::getMaNV))
            .toList();
    }

    @GetMapping("/{id}")
    public NhanVien one(@PathVariable String id) {
        return nvs.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy nhân viên " + id));
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public NhanVien create(@Valid @RequestBody NhanVien n) {
        if (nvs.existsById(n.getMaNV()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ma NV da ton tai");
        return nvs.save(n);
    }

    @PutMapping("/{id}")
    public NhanVien update(@PathVariable String id, @Valid @RequestBody NhanVien n) {
        NhanVien old = one(id);
        old.setHoTen(n.getHoTen()); old.setSoDienThoai(n.getSoDienThoai());
        old.setEmail(n.getEmail()); old.setDiaChi(n.getDiaChi());
        old.setChucVu(n.getChucVu()); old.setTenDangNhap(n.getTenDangNhap());
        old.setTrangThai(n.getTrangThai());
        return nvs.save(old);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) { nvs.delete(one(id)); }
}
