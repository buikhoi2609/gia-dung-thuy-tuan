package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.*;
import com.thuytuan.giadung.util.ProductStatus;
import com.thuytuan.giadung.repository.*;
import com.thuytuan.giadung.entity.ChiTietDonHang;
import com.thuytuan.giadung.entity.DonHang;
import com.thuytuan.giadung.entity.SanPham;
import com.thuytuan.giadung.repository.DonHangRepository;
import com.thuytuan.giadung.repository.SanPhamRepository;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/thong-ke")
public class ThongKeController {
    private final DonHangRepository orders;
    private final SanPhamRepository prods;
    private final DoanhThuLuuTruRepository storedRevenue;
    public ThongKeController(DonHangRepository o, SanPhamRepository p, DoanhThuLuuTruRepository storedRevenue) {
        this.orders = o; this.prods = p; this.storedRevenue = storedRevenue;
    }

    private boolean done(DonHang o) { return "Hoàn tất".equals(o.getTrangThai()); }

    @GetMapping("/tong-quan")
    public Map<String,Object> tongQuan() {
        var all = orders.findAll();
        var archived = storedRevenue.findAll();
        BigDecimal rev = all.stream().filter(this::done).map(DonHang::getTongTien)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .add(archived.stream().map(DoanhThuLuuTru::getTongTien)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        var visibleProducts = prods.findAll().stream()
            .filter(p -> ProductStatus.isVisible(p.getMaSP(), p.getTrangThai())).toList();
        long low = visibleProducts.stream().filter(p -> p.getSoLuongTon() < 15).count();
        return Map.of("tongDon", all.size(),
            "donHoanTat", all.stream().filter(this::done).count(),
            "doanhThu", rev,
            "tongSanPham", visibleProducts.size(),
            "sapHetHang", low);
    }

    @GetMapping("/doanh-thu-ngay")
    public List<Map<String,Object>> theoNgay(@RequestParam int nam, @RequestParam int thang) {
        // doanh thu tung ngay trong thang
        int dim = LocalDate.of(nam, thang, 1).lengthOfMonth();
        List<Map<String,Object>> out = new ArrayList<>();
        for (int d = 1; d <= dim; d++) {
            LocalDate dt = LocalDate.of(nam, thang, d);
            BigDecimal t = orders.findAll().stream()
                .filter(o -> done(o) && dt.equals(o.getNgayDatHang()))
                .map(DonHang::getTongTien).reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(storedRevenue.findAll().stream()
                    .filter(o -> dt.equals(o.getNgayDatHang()))
                    .map(DoanhThuLuuTru::getTongTien).reduce(BigDecimal.ZERO, BigDecimal::add));
            out.add(Map.of("ngay", dt.toString(), "doanhThu", t));
        }
        return out;
    }

    @GetMapping("/doanh-thu-thang")
    public List<Map<String,Object>> theoThang(@RequestParam int nam) {
        // doanh thu 12 thang trong nam
        List<Map<String,Object>> out = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            final int mm = m;
            BigDecimal t = orders.findAll().stream()
                .filter(o -> done(o) && o.getNgayDatHang() != null
                    && o.getNgayDatHang().getYear() == nam && o.getNgayDatHang().getMonthValue() == mm)
                .map(DonHang::getTongTien).reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(storedRevenue.findAll().stream()
                    .filter(o -> o.getNgayDatHang().getYear() == nam && o.getNgayDatHang().getMonthValue() == mm)
                    .map(DoanhThuLuuTru::getTongTien).reduce(BigDecimal.ZERO, BigDecimal::add));
            out.add(Map.of("thang", m, "doanhThu", t));
        }
        return out;
    }

    @GetMapping("/ban-chay")
    public List<Map<String,Object>> banChay(@RequestParam(defaultValue = "5") int top) {
        // san pham ban chay (tru don da huy)
        Map<String, long[]> agg = new LinkedHashMap<>(); // maSP -> [sl, doanhThu]
        for (DonHang o : orders.findAll()) {
            if ("Đã hủy".equals(o.getTrangThai())) continue;
            for (ChiTietDonHang c : o.getChiTiet()) {
                long[] a = agg.computeIfAbsent(c.getSanPham().getMaSP(), k -> new long[2]);
                a[0] += c.getSoLuong();
                a[1] += c.getDonGia().longValue() * c.getSoLuong();
            }
        }
        return agg.entrySet().stream()
            .sorted((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]))
            .limit(top)
            .map(e -> {
                SanPham p = prods.findById(e.getKey()).orElse(null);
                Map<String, Object> maSP = Map.<String, Object>of(
                        "maSP", e.getKey(),
                        "tenSP", p == null ? e.getKey() : p.getTenSP(),
                        "soLuong", e.getValue()[0],
                        "doanhThu", e.getValue()[1]
                );
                return maSP;
            }).toList();
    }
}
