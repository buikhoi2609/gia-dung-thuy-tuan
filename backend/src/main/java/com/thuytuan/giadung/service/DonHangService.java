package com.thuytuan.giadung.service;

import com.thuytuan.giadung.dto.OrderRequest;
import com.thuytuan.giadung.entity.*;
import com.thuytuan.giadung.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.UUID;

@Service
public class DonHangService {
    private final DonHangRepository orders;
    private final SanPhamRepository products;
    private final TaiKhoanRepository users;
    private final KhachHangRepository khs;
    private final KhoSoRepository ledger;
    private final DoanhThuLuuTruRepository savedRevenue;
    private final CustomerCodeService customerCodes;

    public DonHangService(DonHangRepository o, SanPhamRepository p, TaiKhoanRepository u,
                          KhachHangRepository k, KhoSoRepository l, DoanhThuLuuTruRepository savedRevenue,
                          CustomerCodeService customerCodes) {
        this.orders = o; this.products = p; this.users = u; this.khs = k; this.ledger = l; this.savedRevenue = savedRevenue; this.customerCodes = customerCodes;
    }

    @Transactional
    public DonHang create(OrderRequest req) {
        if (req.maNV == null || req.maNV.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần chọn nhân viên lập đơn");
        TaiKhoan nv = users.findById(req.maNV)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "MaNV khong ton tai: " + req.maNV));
        if (req.items == null || req.items.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Don hang phai co it nhat 1 san pham");
        String status = req.trangThai == null ? "Mới" : req.trangThai;
        boolean deduct = deductsStock(status);
        var quantities = new LinkedHashMap<SanPham, Integer>();
        var productIds = new HashSet<String>();
        for (var it : req.items) {
            if (it == null || it.maSP == null || it.maSP.isBlank() || it.soLuong == null || it.soLuong < 1)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần chọn sản phẩm và nhập số lượng ít nhất là 1");
            SanPham sp = products.findById(it.maSP)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "SP khong ton tai: " + it.maSP));
            if (!productIds.add(sp.getMaSP()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mỗi sản phẩm chỉ được xuất hiện một lần: " + sp.getMaSP());
            // Validate available stock for every new order, including status "Mới".
            // Reserving a new order without enough stock is not allowed.
            if (sp.getSoLuongTon() == null || sp.getSoLuongTon() < 1)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Sản phẩm " + sp.getMaSP() + " đã hết hàng (tồn kho = 0), không thể tạo đơn hàng");
            if (sp.getSoLuongTon() < it.soLuong)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Không đủ tồn kho " + sp.getMaSP() + " (còn " + sp.getSoLuongTon()
                        + ", yêu cầu " + it.soLuong + ")");
            quantities.put(sp, it.soLuong);
        }
        DonHang dh = new DonHang();
        dh.setMaDH(req.maDH != null && !req.maDH.isBlank() ? req.maDH : "DH" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        if (orders.existsById(dh.getMaDH()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ma don hang da ton tai");
        dh.setNhanVien(nv);
        if (req.khachHangMoi != null) {
            if ((req.maKH != null && !req.maKH.isBlank()) || req.khachHang != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chỉ chọn một cách gắn khách hàng");
            }
            var details = req.khachHangMoi;
            if (details.hoTen == null || details.soDienThoai == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần nhập họ tên và số điện thoại khách hàng");
            }
            var customer = new KhachHang();
            customer.setMaKH(customerCodes.nextCode());
            updateCustomer(customer, details);
            dh.setKhachHang(khs.save(customer));
        } else if (req.maKH != null && !req.maKH.isBlank()) {
            KhachHang customer = khs.findById(req.maKH)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã khách hàng không tồn tại"));
            updateCustomer(customer, req.khachHang);
            dh.setKhachHang(customer);
        } else if (req.khachHang != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hãy chọn khách hàng cần cập nhật");
        }
        dh.setNgayDatHang(req.ngayDatHang != null ? req.ngayDatHang : LocalDate.now());
        dh.setPhuongThucThanhToan(req.phuongThucThanhToan);
        dh.setTrangThai(status);
        dh.setDaTruKho(false);

        BigDecimal total = BigDecimal.ZERO;
        for (var item : quantities.entrySet()) {
            SanPham sp = item.getKey();
            int sl = item.getValue();
            if (deduct) {
                sp.setSoLuongTon(sp.getSoLuongTon() - sl);
                products.save(sp);
                KhoSo k = new KhoSo();
                k.setSanPham(sp); k.setNgay(LocalDate.now()); k.setLoai("ban"); k.setSoLuong(sl);
                k.setGhiChu("Bán " + dh.getMaDH());
                ledger.save(k);
            }
            ChiTietDonHang ct = new ChiTietDonHang();
            ct.setDonHang(dh); ct.setSanPham(sp);
            ct.setSoLuong(sl); ct.setDonGia(sp.getGiaBan());
            dh.getChiTiet().add(ct);
            total = total.add(sp.getGiaBan().multiply(BigDecimal.valueOf(sl)));
        }
        dh.setTongTien(total);
        dh.setDaTruKho(deduct);
        return orders.save(dh);
    }

    private void updateCustomer(KhachHang customer, OrderRequest.CustomerUpdate change) {
        if (change == null) return;
        if (change.hoTen != null) {
            if (change.hoTen.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Họ tên khách hàng không được để trống");
            }
            customer.setHoTen(change.hoTen.trim());
        }
        if (change.soDienThoai != null) {
            if (change.soDienThoai.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số điện thoại không được để trống");
            }
            customer.setSoDienThoai(change.soDienThoai.trim());
        }
        if (change.email != null) customer.setEmail(change.email.trim());
        if (change.diaChi != null) customer.setDiaChi(change.diaChi.trim());
    }

    private boolean deductsStock(String status) {
        return "Đã xác nhận".equals(status) || "Hoàn tất".equals(status);
    }

    @Transactional
    public DonHang confirm(String id, String trangThaiMoi) {
        if (trangThaiMoi == null || trangThaiMoi.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần chọn trạng thái đơn hàng");
        // Mới -> Đã xác nhận (tru kho) -> Hoàn tất ; huy -> hoan kho
        DonHang dh = orders.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay " + id));
        if (deductsStock(trangThaiMoi)) {
            if (!Boolean.TRUE.equals(dh.getDaTruKho())) {
                for (ChiTietDonHang ct : dh.getChiTiet()) {
                    SanPham sp = ct.getSanPham();
                    if (sp.getSoLuongTon() < ct.getSoLuong())
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Khong du ton " + sp.getMaSP() + " (con " + sp.getSoLuongTon() + ")");
                }
                for (ChiTietDonHang ct : dh.getChiTiet()) {
                    SanPham sp = ct.getSanPham();
                    sp.setSoLuongTon(sp.getSoLuongTon() - ct.getSoLuong());
                    products.save(sp);
                    KhoSo k = new KhoSo();
                    k.setSanPham(sp); k.setNgay(LocalDate.now()); k.setLoai("ban");
                    k.setSoLuong(ct.getSoLuong()); k.setGhiChu("Bán " + id);
                    ledger.save(k);
                }
                dh.setDaTruKho(true);
            }
        }
        if ("Đã hủy".equals(trangThaiMoi) && Boolean.TRUE.equals(dh.getDaTruKho())) {
            for (ChiTietDonHang ct : dh.getChiTiet()) {
                SanPham sp = ct.getSanPham();
                sp.setSoLuongTon(sp.getSoLuongTon() + ct.getSoLuong());
                products.save(sp);
            }
            dh.setDaTruKho(false);
        }
        dh.setTrangThai(trangThaiMoi);
        return orders.save(dh);
    }

    @Transactional
    public void delete(String id) {
        DonHang dh = orders.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay " + id));
        // Completed sales are real revenue: take an independent snapshot before
        // deleting the order and its line items, in the same SQL transaction.
        if ("Hoàn tất".equals(dh.getTrangThai())) {
            savedRevenue.saveAndFlush(new DoanhThuLuuTru(
                dh.getMaDH(), dh.getNgayDatHang(), dh.getTongTien()));
        }
        // Deleting an unfinished sale reverses reserved/deducted stock.
        // Deleting a completed sale must NOT put sold goods back into stock.
        if (Boolean.TRUE.equals(dh.getDaTruKho())
                && !"Đã hủy".equals(dh.getTrangThai())
                && !"Hoàn tất".equals(dh.getTrangThai())) {
            for (ChiTietDonHang ct : dh.getChiTiet()) {
                SanPham sp = ct.getSanPham();
                sp.setSoLuongTon(sp.getSoLuongTon() + ct.getSoLuong());
                products.save(sp);
            }
        }
        // Delete the order and its detail rows only. Customers are independent
        // records and remain available for future orders.
        dh.getChiTiet().clear();
        orders.flush();
        orders.delete(dh);
        orders.flush();
    }
}
