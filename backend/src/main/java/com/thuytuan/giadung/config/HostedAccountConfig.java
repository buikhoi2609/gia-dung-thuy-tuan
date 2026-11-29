package com.thuytuan.giadung.config;

import com.thuytuan.giadung.entity.TaiKhoan;
import com.thuytuan.giadung.repository.TaiKhoanRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Configuration
@Profile("hosted")
class HostedAccountConfig {
    @Bean
    CommandLineRunner configureViewer(TaiKhoanRepository users, PasswordEncoder encoder,
                                      @Value("${VIEWER_USERNAME}") String username,
                                      @Value("${VIEWER_PASSWORD}") String password) {
        return args -> {
            if (username.isBlank() || username.length() > 50 || !username.equals(username.trim())
                    || password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalStateException("Cấu hình tài khoản Người xem không hợp lệ");
            }
            for (String demoUsername : new String[]{"admin", "nhanvien"}) {
                var demo = users.findByTenDangNhap(demoUsername);
                if (demo.isPresent() && encoder.matches("123456", demo.get().getMatKhau())) {
                    throw new IllegalStateException("Hãy đổi mật khẩu mẫu trước khi xuất bản");
                }
            }
            var existing = users.findByTenDangNhap(username);
            if (existing.isPresent()) {
                TaiKhoan viewer = existing.get();
                if (!"Người xem".equals(viewer.getVaiTro())) {
                    throw new IllegalStateException("Tên tài khoản Người xem đang được dùng");
                }
                if (!encoder.matches(password, viewer.getMatKhau())) {
                    viewer.setMatKhau(encoder.encode(password));
                    users.save(viewer);
                }
                return;
            }
            TaiKhoan viewer = new TaiKhoan();
            viewer.setMaNV("X" + UUID.randomUUID().toString().replace("-", "").substring(0, 19));
            viewer.setTenDangNhap(username);
            viewer.setMatKhau(encoder.encode(password));
            viewer.setHoTen("Khách được cấp quyền");
            viewer.setVaiTro("Người xem");
            users.save(viewer);
        };
    }
}
