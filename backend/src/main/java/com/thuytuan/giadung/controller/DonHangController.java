package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.dto.OrderRequest;
import com.thuytuan.giadung.entity.DonHang;
import com.thuytuan.giadung.repository.DonHangRepository;
import com.thuytuan.giadung.service.DonHangService;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/don-hang")
public class DonHangController {
    private final DonHangRepository orders;
    private final DonHangService service;
    public DonHangController(DonHangRepository o, DonHangService s) { this.orders = o; this.service = s; }

    @GetMapping
    public List<DonHang> all(@RequestParam(required = false) String q,
                             @RequestParam(required = false) String trangThai) {
        List<DonHang> list = orders.findAll();
        list.sort((a, b) -> b.getMaDH().compareTo(a.getMaDH()));
        if (q != null && !q.isBlank()) {
            String s = q.toLowerCase();
            list = list.stream().filter(o -> o.getMaDH().toLowerCase().contains(s)
                || (o.getKhachHang() != null && (o.getKhachHang().getHoTen().toLowerCase().contains(s)
                    || o.getKhachHang().getMaKH().toLowerCase().contains(s)))
                || (o.getNhanVien() != null && o.getNhanVien().getMaNV().toLowerCase().contains(s))).toList();
        }
        if (trangThai != null && !trangThai.isBlank())
            list = list.stream().filter(o -> trangThai.equals(o.getTrangThai())).toList();
        return list;
    }

    @GetMapping("/{id}")
    public DonHang one(@PathVariable String id) {
        return orders.findById(id).orElseThrow(() ->
            new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DonHang create(@Valid @RequestBody OrderRequest req) { return service.create(req); }

    @PatchMapping("/{id}")
    public DonHang status(@PathVariable String id, @RequestBody Map<String,String> body) {
        return service.confirm(id, body.get("trangThai"));
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) { service.delete(id); }
}
