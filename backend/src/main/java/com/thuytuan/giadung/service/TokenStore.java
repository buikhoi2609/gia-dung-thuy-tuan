package com.thuytuan.giadung.service;

import com.thuytuan.giadung.entity.TaiKhoan;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Luu phien dang nhap dang token de frontend tinh (mo file://) goi API duoc. */
@Component
public class TokenStore {
    public record Session(String maNV, String tenDangNhap, String hoTen, String vaiTro) {}
    private final Map<String, Session> map = new ConcurrentHashMap<>();

    public String create(TaiKhoan t) {
        String token = UUID.randomUUID().toString();
        map.put(token, new Session(t.getMaNV(), t.getTenDangNhap(), t.getHoTen(), t.getVaiTro()));
        return token;
    }
    public Session get(String token) { return token == null ? null : map.get(token); }
    public void remove(String token) { if (token != null) map.remove(token); }
}
