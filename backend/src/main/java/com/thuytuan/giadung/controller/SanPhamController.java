package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.DanhMuc;
import com.thuytuan.giadung.entity.SanPham;
import com.thuytuan.giadung.entity.KhoSo;
import com.thuytuan.giadung.repository.KhoSoRepository;
import com.thuytuan.giadung.util.ProductStatus;
import com.thuytuan.giadung.repository.DanhMucRepository;
import com.thuytuan.giadung.repository.NhaCungCapRepository;
import com.thuytuan.giadung.repository.SanPhamRepository;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import com.thuytuan.giadung.service.CodeRenameService;
import com.thuytuan.giadung.service.ProductCodeService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/san-pham")
@CrossOrigin
public class SanPhamController {
    private final SanPhamRepository prods;
    private final DanhMucRepository cats;
    private final NhaCungCapRepository suppliers;
    private final CodeRenameService renamer;
    private final KhoSoRepository ledger;

    public SanPhamController(SanPhamRepository prods, DanhMucRepository cats, NhaCungCapRepository suppliers, CodeRenameService renamer, KhoSoRepository ledger) {
        this.prods = prods;
        this.cats = cats;
        this.suppliers = suppliers;
        this.renamer = renamer;
        this.ledger = ledger;
    }

    @GetMapping
    public List<SanPham> all(@RequestParam(required = false) String q,
                             @RequestParam(required = false) String maDM,
                             @RequestParam(required = false) String trangThai) {
        List<SanPham> list = prods.findAll().stream()
                .filter(p -> ProductStatus.isVisible(p.getMaSP(), p.getTrangThai())).toList();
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
    @Transactional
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
            // Product codes are generated centrally. Existing legacy codes
            // are never migrated automatically because orders and stock reference them.
            if (dto.maSP == null || dto.maSP.isBlank()) {
                dto.maSP = ProductCodeService.nextCode(prods);
            } else {
                dto.maSP = dto.maSP.trim();
                if (!ProductCodeService.valid(dto.maSP))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Mã sản phẩm mới phải có dạng SP + 6 chữ số (ví dụ SP000123)");
            }
            // Move a previously soft-deleted row to an internal archival code,
            // retaining all historical order and warehouse references.
            // The transaction also covers inserting the new product.
            renamer.freeDeletedProductCode(dto.maSP);
            p = new SanPham(); p.setMaSP(dto.maSP);
        } else {
            // Preserve pre-existing legacy IDs when editing product information.
            String requestedCode = dto.maSP == null || dto.maSP.isBlank() ? id : dto.maSP.trim();
            if (!id.equals(requestedCode) && !ProductCodeService.valid(requestedCode))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Mã sản phẩm mới phải có dạng SP + 6 chữ số");
            p = one(renamer.renameProduct(id, requestedCode));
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


    public static class StockEditDto {
        public String maMoi;
        public Integer tonCu;
        public Integer tonMoi;
        public String ghiChu;
    }

    @PatchMapping("/{id}/ton-kho")
    @Transactional
    public Map<String, Object> updateStockAndCode(@PathVariable String id, @RequestBody StockEditDto dto) {
        if (dto == null || dto.maMoi == null || dto.maMoi.isBlank()
            || dto.maMoi.trim().length() > 20 || dto.tonCu == null
            || dto.tonMoi == null || dto.tonMoi < 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã và số lượng tồn phải hợp lệ");
        if (dto.ghiChu != null && dto.ghiChu.length() > 180)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ghi chú tối đa 180 ký tự");

        SanPham product = one(id);
        if (!ProductStatus.isVisible(product.getMaSP(), product.getTrangThai()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không thể sửa sản phẩm đã xóa");
        int existing = product.getSoLuongTon();
        if (existing != dto.tonCu)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tồn kho đã thay đổi; hãy tải lại trước khi sửa");

        // Keep order details and inventory history linked to the renamed product.
        String newId = dto.maMoi.trim();
        if (!id.equals(newId) && !ProductCodeService.valid(newId))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã sản phẩm mới phải có dạng SP + 6 chữ số");
        if (!id.equals(newId)) {
            String updatedId = renamer.renameProduct(id, newId);
            product = one(updatedId);
        }
        long delta = (long) dto.tonMoi - existing;
        if (delta != 0) {
            product.setSoLuongTon(dto.tonMoi);
            prods.save(product);
            KhoSo record = new KhoSo();
            record.setSanPham(product);
            record.setNgay(LocalDate.now());
            record.setLoai(delta > 0 ? "nhap" : "xuat");
            record.setSoLuong((int) Math.abs(delta));
            record.setGhiChu("Điều chỉnh tồn kho từ " + existing + " thành " + dto.tonMoi
                + (dto.ghiChu == null || dto.ghiChu.isBlank() ? "" : " — " + dto.ghiChu.trim()));
            ledger.save(record);
        }
        return Map.of("maSP", product.getMaSP(), "tonMoi", dto.tonMoi);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public Map<String, String> delete(@PathVariable String id) {
        String mode = renamer.deleteProductInDatabase(id);
        return Map.of("maSP", id, "mode", mode);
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
