package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.*;
import com.thuytuan.giadung.repository.*;
import com.thuytuan.giadung.entity.KhoSo;
import com.thuytuan.giadung.entity.SanPham;
import com.thuytuan.giadung.util.ProductStatus;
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
            if (!ProductStatus.isVisible(p.getMaSP(), p.getTrangThai())) continue;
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
        if (!ProductStatus.isVisible(p.getMaSP(), p.getTrangThai()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Sản phẩm đã xóa không được nhập xuất kho");
        p.setSoLuongTon(p.getSoLuongTon() + d.soLuong);
        prods.save(p);
        KhoSo k = new KhoSo();
        k.setSanPham(p); k.setNgay(LocalDate.now()); k.setLoai("nhap"); k.setSoLuong(d.soLuong);
        k.setGhiChu("Nhập " + (d.nhaCungCap == null ? "" : d.nhaCungCap) + (d.ghiChu == null ? "" : " — " + d.ghiChu));
        ledger.save(k);
        return Map.of("maSP", p.getMaSP(), "tonMoi", p.getSoLuongTon());
    }


    public static class XuatDto {
        public String maSP;
        public Integer soLuong;
        public String ghiChu;
    }

    @PostMapping("/xuat")
    @Transactional
    public Map<String, Object> xuat(@RequestBody XuatDto dto) {
        if (dto.soLuong == null || dto.soLuong < 1)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng xuất phải lớn hơn 0");
        SanPham product = prods.findById(dto.maSP)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sản phẩm không tồn tại"));
        if (!ProductStatus.isVisible(product.getMaSP(), product.getTrangThai()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Sản phẩm đã xóa không được nhập xuất kho");
        if (product.getSoLuongTon() < dto.soLuong)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng xuất vượt tồn kho");
        product.setSoLuongTon(product.getSoLuongTon() - dto.soLuong);
        prods.save(product);
        KhoSo record = new KhoSo();
        record.setSanPham(product);
        record.setNgay(LocalDate.now());
        record.setLoai("xuat");
        record.setSoLuong(dto.soLuong);
        record.setGhiChu(dto.ghiChu == null ? "" : dto.ghiChu);
        ledger.save(record);
        return Map.of("maSP", product.getMaSP(), "tonMoi", product.getSoLuongTon());
    }

    public static class DieuChinhTonDto {
        public String maSP;
        public Integer tonCu;
        public Integer tonMoi;
        public String ghiChu;
    }

    @PostMapping("/dieu-chinh")
    @Transactional
    public Map<String, Object> dieuChinhTon(@RequestBody DieuChinhTonDto dto) {
        if (dto == null || dto.maSP == null || dto.maSP.isBlank()
                || dto.tonCu == null || dto.tonMoi == null || dto.tonMoi < 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dữ liệu điều chỉnh tồn kho không hợp lệ");
        if (dto.ghiChu != null && dto.ghiChu.length() > 220)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ghi chú tối đa 220 ký tự");
        SanPham product = prods.findById(dto.maSP)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        if (!ProductStatus.isVisible(product.getMaSP(), product.getTrangThai()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sản phẩm đã xóa không thể điều chỉnh tồn kho");
        int oldStock = product.getSoLuongTon();
        if (oldStock != dto.tonCu)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tồn kho đã thay đổi, hãy tải lại trước khi sửa");
        long delta = (long) dto.tonMoi - oldStock;
        if (delta == 0)
            return Map.of("maSP", product.getMaSP(), "tonMoi", oldStock);
        product.setSoLuongTon(dto.tonMoi);
        prods.save(product);
        KhoSo record = new KhoSo();
        record.setSanPham(product);
        record.setNgay(LocalDate.now());
        record.setLoai(delta > 0 ? "nhap" : "xuat");
        record.setSoLuong((int) Math.abs(delta));
        record.setGhiChu("Điều chỉnh tồn kho từ " + oldStock + " thành " + dto.tonMoi
            + (dto.ghiChu == null || dto.ghiChu.isBlank() ? "" : " — " + dto.ghiChu.trim()));
        ledger.save(record);
        return Map.of("maSP", product.getMaSP(), "tonMoi", dto.tonMoi);
    }

    public static class SuaPhieuDto {
        public String maSP;
        public String loai;
        public Integer soLuong;
        public String ghiChu;
    }

    @PutMapping("/so/{id}")
    @Transactional
    public Map<String, Object> suaPhieu(@PathVariable Integer id, @RequestBody SuaPhieuDto dto) {
        KhoSo record = ledger.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phiếu kho"));
        if (!ProductStatus.isVisible(record.getSanPham().getMaSP(), record.getSanPham().getTrangThai()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Phiếu kho lịch sử của sản phẩm đã xóa chỉ được xem, không thể sửa hoặc xóa");
        if (!"nhap".equals(record.getLoai()) && !"xuat".equals(record.getLoai()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phiếu bán hàng phải sửa từ đơn hàng");
        if (dto.maSP != null && !record.getSanPham().getMaSP().equals(dto.maSP))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không thể đổi sản phẩm của phiếu kho");
        if (!"nhap".equals(dto.loai) && !"xuat".equals(dto.loai))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Loại phiếu không hợp lệ");
        if (dto.soLuong == null || dto.soLuong < 1)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng phải lớn hơn 0");
        if (dto.ghiChu != null && dto.ghiChu.length() > 255)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ghi chú tối đa 255 ký tự");

        SanPham product = record.getSanPham();
        int current = product.getSoLuongTon();
        // Reverse the original entry, then apply the corrected entry atomically.
        long restored = current + ("nhap".equals(record.getLoai())
            ? -(long) record.getSoLuong() : (long) record.getSoLuong());
        long updated = restored + ("nhap".equals(dto.loai) ? dto.soLuong : -(long) dto.soLuong);
        if (updated < 0 || updated > Integer.MAX_VALUE)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng sửa không hợp lệ với tồn kho hiện tại");
        product.setSoLuongTon((int) updated);
        record.setLoai(dto.loai);
        record.setSoLuong(dto.soLuong);
        record.setGhiChu(dto.ghiChu == null ? "" : dto.ghiChu);
        prods.save(product);
        ledger.save(record);
        return Map.of("id", id, "maSP", product.getMaSP(), "tonMoi", updated);
    }

    @DeleteMapping("/so/{id}")
    @Transactional
    public Map<String, Object> xoaPhieu(@PathVariable Integer id) {
        KhoSo record = ledger.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phiếu kho"));
        if (!ProductStatus.isVisible(record.getSanPham().getMaSP(), record.getSanPham().getTrangThai()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Phiếu kho lịch sử của sản phẩm đã xóa chỉ được xem, không thể sửa hoặc xóa");
        if ("ban".equals(record.getLoai())) {
            SanPham product = record.getSanPham();
            ledger.delete(record);
            ledger.flush();
            return Map.of("id", id, "maSP", product.getMaSP(), "tonMoi", (long) product.getSoLuongTon());
        }
        if (!"nhap".equals(record.getLoai()) && !"xuat".equals(record.getLoai()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Loại phiếu không hợp lệ");
        SanPham product = record.getSanPham();
        long newStock = product.getSoLuongTon()
            + ("nhap".equals(record.getLoai()) ? -(long) record.getSoLuong() : (long) record.getSoLuong());
        if (newStock < 0 || newStock > Integer.MAX_VALUE)
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Không thể xóa phiếu vì tồn kho hiện tại sẽ không hợp lệ");
        product.setSoLuongTon((int) newStock);
        prods.save(product);
        ledger.delete(record);
        ledger.flush();
        return Map.of("id", id, "maSP", product.getMaSP(), "tonMoi", newStock);
    }

    @GetMapping("/so")
    public List<Map<String,Object>> so() {
        // so nhap - xuat kho
        List<Map<String,Object>> out = new ArrayList<>();
        for (KhoSo k : ledger.findAllByOrderByIdDesc()) {
            // Historical receipts/exports stay visible after the product and
            // its stock have been deleted from the active catalogue.
            boolean archived = !ProductStatus.isVisible(
                k.getSanPham().getMaSP(), k.getSanPham().getTrangThai());
            out.add(Map.of("id", k.getId(), "maSP", k.getSanPham().getMaSP(),
                "tenSP", k.getSanPham().getTenSP(), "ngay", String.valueOf(k.getNgay()),
                "loai", k.getLoai(), "soLuong", k.getSoLuong(),
                "ghiChu", k.getGhiChu() == null ? "" : k.getGhiChu(),
                "daLuuTru", archived));
        }
        return out;
    }
}
