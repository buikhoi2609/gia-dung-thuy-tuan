package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.NhaCungCap;
import com.thuytuan.giadung.repository.NhaCungCapRepository;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import com.thuytuan.giadung.service.CodeRenameService;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/nha-cung-cap")
@CrossOrigin
public class NhaCungCapController {
    private final NhaCungCapRepository sups;
    private final CodeRenameService renamer;
    public NhaCungCapController(NhaCungCapRepository s, CodeRenameService renamer) { this.sups = s; this.renamer = renamer; }

    @GetMapping
    public List<NhaCungCap> all(@RequestParam(required = false) String q) {
        List<NhaCungCap> list = sups.findAll();
        if (q != null && !q.isBlank()) {
            String s = q.toLowerCase();
            list = list.stream().filter(x -> x.getMaNCC().toLowerCase().contains(s)
                    || x.getTenNCC().toLowerCase().contains(s)
                    || (x.getSoDienThoai() != null && x.getSoDienThoai().contains(s))).toList();
        }
        return list;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NhaCungCap create(@Valid @RequestBody NhaCungCap s) {
        if (sups.existsById(s.getMaNCC()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ma NCC da ton tai");
        return sups.save(s);
    }

    @PutMapping("/{id}")
    @Transactional
    public NhaCungCap update(@PathVariable String id, @Valid @RequestBody NhaCungCap s) {
        NhaCungCap old = sups.findById(renamer.renameSupplier(id, s.getMaNCC()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay " + id));
        old.setTenNCC(s.getTenNCC()); old.setSoDienThoai(s.getSoDienThoai());
        old.setEmail(s.getEmail()); old.setDiaChi(s.getDiaChi()); old.setTrangThai(s.getTrangThai());
        return sups.save(old);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) {
        try {
            sups.deleteById(id);
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Nhà cung cấp đang được sử dụng", error);
        }
    }
}
