package com.thuytuan.giadung.config;

import com.thuytuan.giadung.entity.*;
import com.thuytuan.giadung.repository.*;
import com.thuytuan.giadung.entity.*;
import com.thuytuan.giadung.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.math.BigDecimal;
import java.time.LocalDate;

@Configuration
@Profile("!hosted")
public class DataSeeder {
    @Bean
    CommandLineRunner seed(TaiKhoanRepository users, NhanVienRepository nvs,
                           KhachHangRepository khs, DanhMucRepository cats,
                           NhaCungCapRepository sups, SanPhamRepository prods,
                           PasswordEncoder enc) {
        return args -> {
            if (users.count() == 0) {
                TaiKhoan a = new TaiKhoan();
                a.setMaNV("NV001"); a.setTenDangNhap("admin");
                a.setMatKhau(enc.encode("123456")); a.setHoTen("Trần Quản Trị");
                a.setVaiTro("Quản lý"); a.setNgayTao(LocalDate.of(2026,1,5));
                TaiKhoan n = new TaiKhoan();
                n.setMaNV("NV002"); n.setTenDangNhap("nhanvien");
                n.setMatKhau(enc.encode("123456")); n.setHoTen("Lê Thị Hoa");
                n.setVaiTro("Nhân viên"); n.setNgayTao(LocalDate.of(2026,2,10));
                users.save(a); users.save(n);
            }
            if (nvs.count() == 0) {
                nvs.save(mknv("NV001","Trần Quản Trị","0901111222","admin@ankhang.vn","Hà Nội","Quản trị viên","admin"));
                nvs.save(mknv("NV002","Lê Thị Hoa","0903333444","hoa@ankhang.vn","Hà Nội","Nhân viên bán hàng","nhanvien"));
                nvs.save(mknv("NV003","Phạm Văn Đức","0905555666","duc@ankhang.vn","Hà Nội","Nhân viên kho",null));
            }
            if (khs.count() == 0) {
                khs.save(mkkh("KH001","Nguyễn Thị Lan","0912345678","lan@gmail.com","Cầu Giấy, Hà Nội"));
                khs.save(mkkh("KH002","Trần Văn Minh","0923456789","minh@gmail.com","Đống Đa, Hà Nội"));
                khs.save(mkkh("KH003","Phạm Thu Hà","0934567890","ha@gmail.com","Hải Châu, Đà Nẵng"));
                khs.save(mkkh("KH004","Lê Quốc Bảo","0945678901","bao@gmail.com","Q.3, TP.HCM"));
                khs.save(mkkh("KH005","Hoàng Anh Tuấn","0956789012","tuan@gmail.com","Q.1, TP.HCM"));
            }
            if (cats.count() == 0) {
                cats.save(new DanhMuc("DM01","Thiết bị nhà bếp","Nồi cơm, máy xay, bếp điện, ấm siêu tốc"));
                cats.save(new DanhMuc("DM02","Thiết bị điện","Quạt điện, bàn là, máy lọc nước"));
                cats.save(new DanhMuc("DM03","Thiết bị vệ sinh","Máy lọc nước, bình nóng lạnh"));
                cats.save(new DanhMuc("DM04","Đồ dùng sinh hoạt","Bộ nồi, chảo, hộp đựng"));
            }
            if (sups.count() == 0) {
                sups.save(mkncc("NCC01","Cty CP Điện gia dụng Sunhouse","02438681234","kd@sunhouse.com.vn","KCN Ngọc Hồi, Hà Nội"));
                sups.save(mkncc("NCC02","Cty TNHH Senko Việt Nam","02839781234","sales@senko.com.vn","KCN Tân Tạo, TP.HCM"));
                sups.save(mkncc("NCC03","NPP Kangaroo Miền Bắc","0987654321","pp@kangaroo.vn","Cầu Giấy, Hà Nội"));
            }
            // Retire only these exact demo catalog items. Keep historic orders and stock records.
            archiveDemoProduct(prods, "SP001", "Nồi cơm điện Sharp 1.8L");
            archiveDemoProduct(prods, "SP003", "Quạt đứng Senko 65W");
            if (prods.count() == 0) {
                DanhMuc d1 = cats.findById("DM01").orElse(null);
                DanhMuc d2 = cats.findById("DM02").orElse(null);
                DanhMuc d3 = cats.findById("DM03").orElse(null);
                DanhMuc d4 = cats.findById("DM04").orElse(null);
                // Existing stores can use their own categories. Only seed the complete demo catalog.
                if (d1 == null || d2 == null || d3 == null || d4 == null) return;
                NhaCungCap sunhouse = sups.findById("NCC01").orElse(null);
                NhaCungCap senko = sups.findById("NCC02").orElse(null);
                NhaCungCap kangaroo = sups.findById("NCC03").orElse(null);
                prods.save(mksp("SP005","Máy xay sinh tố Philips",d1,"Cái",780000,1090000,18,"🥤", null));
                prods.save(mksp("SP006","Bếp từ đơn Kangaroo",d1,"Cái",590000,850000,30,"🔥", kangaroo));
                prods.save(mksp("SP007","Ấm siêu tốc Sunhouse 1.8L",d1,"Cái",250000,390000,50,"🫖", sunhouse));
                prods.save(mksp("SP009","Máy lọc nước Kangaroo 9 lõi",d3,"Cái",3200000,4290000,6,"💧", kangaroo));
                prods.save(mksp("SP010","Bộ nồi inox 5 đáy Sunhouse",d4,"Bộ",890000,1290000,14,"🍲", sunhouse));
            }
        };
    }
    private void archiveDemoProduct(SanPhamRepository products, String id, String expectedName) {
        products.findById(id).ifPresent(product -> {
            if (expectedName.equals(product.getTenSP()) && !"Đã xóa".equals(product.getTrangThai())) {
                product.setTrangThai("Đã xóa");
                products.save(product);
            }
        });
    }
    private NhanVien mknv(String id, String ten, String sdt, String mail, String dc, String cv, String user){
        NhanVien n = new NhanVien();
        n.setMaNV(id); n.setHoTen(ten); n.setSoDienThoai(sdt); n.setEmail(mail);
        n.setDiaChi(dc); n.setChucVu(cv); n.setTenDangNhap(user); n.setTrangThai("Đang làm");
        return n;
    }
    private KhachHang mkkh(String id, String ten, String sdt, String mail, String dc){
        KhachHang k = new KhachHang();
        k.setMaKH(id); k.setHoTen(ten); k.setSoDienThoai(sdt); k.setEmail(mail); k.setDiaChi(dc);
        return k;
    }
    private NhaCungCap mkncc(String id, String ten, String sdt, String mail, String dc){
        NhaCungCap s = new NhaCungCap();
        s.setMaNCC(id); s.setTenNCC(ten); s.setSoDienThoai(sdt); s.setEmail(mail); s.setDiaChi(dc);
        s.setTrangThai("Đang hợp tác"); return s;
    }
    private SanPham mksp(String id,String ten,DanhMuc d,String dvt,long gn,long gb,int ton,String img,NhaCungCap supplier){
        SanPham p = new SanPham();
        p.setMaSP(id); p.setTenSP(ten); p.setDanhMuc(d); p.setNhaCungCap(supplier); p.setDonViTinh(dvt);
        p.setGiaNhap(BigDecimal.valueOf(gn)); p.setGiaBan(BigDecimal.valueOf(gb));
        p.setSoLuongTon(ton); p.setHinhAnh(img); p.setTrangThai("Đang kinh doanh"); return p;
    }
}
