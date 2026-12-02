package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.dto.*;
import com.thuytuan.giadung.dto.LoginRequest;
import com.thuytuan.giadung.dto.RegisterRequest;
import com.thuytuan.giadung.entity.TaiKhoan;
import com.thuytuan.giadung.repository.TaiKhoanRepository;
import com.thuytuan.giadung.service.TokenStore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final TaiKhoanRepository users;
    private final PasswordEncoder enc;
    private final TokenStore tokens;
    @Value("${app.registration.enabled:true}")
    private boolean registrationEnabled;
    public AuthController(TaiKhoanRepository u, PasswordEncoder e, TokenStore t) {
        this.users = u; this.enc = e; this.tokens = t;
    }

    @PostMapping("/register")
    public Map<String,Object> register(@Valid @RequestBody RegisterRequest r) {
        if (!registrationEnabled)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tự đăng ký đã được tắt");
        if (r.tenDangNhap == null || r.tenDangNhap.isBlank() || r.matKhau == null || r.matKhau.length() < 4)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ten dang nhap / mat khau (>=4 ky tu) khong hop le");
        if (users.existsByTenDangNhap(r.tenDangNhap))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ten dang nhap da ton tai");
        TaiKhoan t = new TaiKhoan();
        t.setMaNV("NV" + System.currentTimeMillis() % 100000);
        t.setTenDangNhap(r.tenDangNhap.trim());
        t.setMatKhau(enc.encode(r.matKhau));
        t.setHoTen(r.hoTen != null ? r.hoTen : r.tenDangNhap);
        t.setVaiTro("Nhân viên");
        t.setNgayTao(LocalDate.now());
        users.save(t);
        return Map.of("message", "Dang ky thanh cong", "tenDangNhap", t.getTenDangNhap());
    }

    @PostMapping("/login")
    public Map<String,Object> login(@RequestBody LoginRequest r) {
        if (r.tenDangNhap == null || r.tenDangNhap.isBlank() || r.matKhau == null || r.matKhau.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần nhập tên đăng nhập và mật khẩu");
        TaiKhoan t = users.findByTenDangNhap(r.tenDangNhap.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sai ten dang nhap hoac mat khau"));
        if (!enc.matches(r.matKhau, t.getMatKhau()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sai ten dang nhap hoac mat khau");
        Map<String,Object> m = userInfo(t);
        m.put("token", tokens.create(t)); // frontend luu token, gui kem header X-Auth-Token
        return m;
    }

    @PostMapping("/logout")
    public Map<String,String> logout(HttpServletRequest req) {
        tokens.remove(req.getHeader("X-Auth-Token"));
        return Map.of("message", "Da dang xuat");
    }

    @GetMapping("/me")
    public Map<String,Object> me(HttpServletRequest req) {
        String u = (String) req.getAttribute("tenDangNhap");
        return userInfo(users.findByTenDangNhap(u).orElseThrow());
    }

    @GetMapping("/users")
    public List<Map<String,Object>> all() { // da chan non-admin o Interceptor
        List<Map<String,Object>> out = new ArrayList<>();
        for (TaiKhoan t : users.findAll()) out.add(userInfo(t));
        return out;
    }

    private Map<String,Object> userInfo(TaiKhoan t) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("maNV", t.getMaNV()); m.put("tenDangNhap", t.getTenDangNhap());
        m.put("hoTen", t.getHoTen()); m.put("vaiTro", t.getVaiTro());
        m.put("ngayTao", String.valueOf(t.getNgayTao()));
        return m;
    }
}
