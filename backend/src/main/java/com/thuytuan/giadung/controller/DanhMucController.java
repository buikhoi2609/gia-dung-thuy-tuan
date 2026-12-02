package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.DanhMuc;
import com.thuytuan.giadung.repository.*;
import com.thuytuan.giadung.repository.DanhMucRepository;
import com.thuytuan.giadung.repository.SanPhamRepository;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import com.thuytuan.giadung.service.CodeRenameService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/danh-muc")
@CrossOrigin
public class DanhMucController {
    private final DanhMucRepository cats;
    private final SanPhamRepository prods;
    private final CodeRenameService renamer;
    public DanhMucController(DanhMucRepository c, SanPhamRepository p, CodeRenameService renamer) { this.cats = c; this.prods = p; this.renamer = renamer; }

    @GetMapping
    public List<DanhMuc> all(@RequestParam(required = false) String q) {
        List<DanhMuc> list = cats.findAll();
        if (q != null && !q.isBlank()) {
            String s = q.toLowerCase();
            list = list.stream().filter(c -> c.getMaDM().toLowerCase().contains(s)
                    || c.getTenDM().toLowerCase().contains(s)).toList();
        }
        return list;
    }

    @GetMapping("/{id}")
    public DanhMuc one(@PathVariable String id) {
        return cats.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DanhMuc create(@Valid @RequestBody DanhMuc c) {
        if (cats.existsById(c.getMaDM()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ma danh muc da ton tai");
        return cats.save(c);
    }

    @PutMapping("/{id}")
    @Transactional
    public DanhMuc update(@PathVariable String id, @Valid @RequestBody DanhMuc c) {
        DanhMuc old = one(renamer.renameCategory(id, c.getMaDM()));
        old.setTenDM(c.getTenDM()); old.setMoTa(c.getMoTa());
        return cats.save(old);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) {
        if (prods.countByDanhMuc_MaDM(id) > 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Con san pham thuoc danh muc, khong the xoa");
        cats.deleteById(id);
    }
}
