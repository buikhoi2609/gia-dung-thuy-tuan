package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.DanhMuc;
import com.thuytuan.giadung.entity.SanPham;
import com.thuytuan.giadung.util.ProductStatus;
import com.thuytuan.giadung.repository.DanhMucRepository;
import com.thuytuan.giadung.repository.NhaCungCapRepository;
import com.thuytuan.giadung.repository.SanPhamRepository;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import com.thuytuan.giadung.service.CodeRenameService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/san-pham")
@CrossOrigin
public class SanPhamController {
    private final SanPhamRepository prods;
    private final DanhMucRepository cats;
    private final NhaCungCapRepository suppliers;
    private final CodeRenameService renamer;

    public SanPhamController(SanPhamRepository prods, DanhMucRepository cats, NhaCungCapRepository suppliers, CodeRenameService renamer) {
        this.prods = prods;
        this.cats = cats;
        this.suppliers = suppliers;
        this.renamer = renamer;
    }

    @GetMapping
    public List<SanPham> all(@RequestParam(required = false) String q,
                             @RequestParam(required = false) String maDM,
                             @RequestParam(required = false) String trangThai) {
        List<SanPham> list = prods.findAll().stream()
                .filter(p -> !ProductStatus.isDeleted(p.getTrangThai())).toList();
        if (q != null && !q.isBlank()) {
            String s = q.toLowerCase();
            list = list.stream().filter(p -> p.getMaSP().toLowerCase().contains(s)
                    || p.getTenSP().toLowerCase().contains(s)).toList();
        }
        if (maDM != null && !maDM.isBlank()) list = list.stream().filter(p -> p.getDanhMuc() != null && maDM.equals(p.getDanhMuc().getMaDM())).toList();
        if (trangThai != null && !trangThai.isBlank()) list = list.stream().filter(p -> trangThai.equals(p.getTrangThai())).toList();
        return list;
    }

    @GetMapping("/{id}")
    public SanPham one(@PathVariable String id) {
        return prods.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay SP " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SanPham create(@Valid @RequestBody SanPhamDto dto) { return save(null, dto); }

    @PutMapping("/{id}")
    @Transactional
    public SanPham update(@PathVariable String id, @Valid @RequestBody SanPhamDto dto) { return save(id, dto); }

    private SanPham save(String id, SanPhamDto dto) {
        DanhMuc dm = cats.findById(dto.maDM)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "MaDM khong ton tai: " + dto.maDM));
        SanPham p;
        if (id == null) {
            if (prods.existsById(dto.maSP))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ma SP da ton tai");
            p = new SanPham(); p.setMaSP(dto.maSP);
        } else {
            p = one(renamer.renameProduct(id, dto.maSP));
        }
        // Older clients omit maNCC. An empty string explicitly clears the supplier.
        if (dto.maNCC != null) {
            p.setNhaCungCap(dto.maNCC.isBlank() ? null : suppliers.findById(dto.maNCC.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã nhà cung cấp không tồn tại")));
        }
        p.setTenSP(dto.tenSP); p.setDanhMuc(dm);
        p.setDonViTinh(dto.donViTinh); p.setHinhAnh(dto.hinhAnh); p.setGiaNhap(dto.giaNhap);
        p.setGiaBan(dto.giaBan); p.setSoLuongTon(dto.soLuongTon); p.setTrangThai(dto.trangThai);
        return prods.save(p);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public void delete(@PathVariable String id) {
        SanPham product = one(id);
        // Soft deletion preserves historical orders, inventory records and foreign keys.
        product.setTrangThai("Đã xóa");
        prods.save(product);
    }

    // DTO nhan maDM dang String thay vi object DanhMuc
    public static class SanPhamDto {
        public String maSP; public String tenSP; public String maDM;
        public String maNCC;
        public String donViTinh = "Cái";
        public java.math.BigDecimal giaNhap = java.math.BigDecimal.ZERO;
        public java.math.BigDecimal giaBan = java.math.BigDecimal.ZERO;
        public Integer soLuongTon = 0;
        public String hinhAnh = "📦";
        public String trangThai = "Đang kinh doanh";
    }
}
