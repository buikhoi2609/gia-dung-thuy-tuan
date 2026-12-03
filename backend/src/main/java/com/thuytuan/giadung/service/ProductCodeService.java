package com.thuytuan.giadung.service;

import com.thuytuan.giadung.repository.SanPhamRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.Locale;

/** New product codes use SP followed by exactly six decimal digits. */
public final class ProductCodeService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MAX_ATTEMPTS = 100;

    private ProductCodeService() {}

    public static boolean valid(String code) {
        return code != null && code.matches("SP[0-9]{6}");
    }

    public static String nextCode(SanPhamRepository products) {
        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            String candidate = "SP" + String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
            if (!products.existsById(candidate)) return candidate;
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Không thể tạo mã sản phẩm duy nhất. Vui lòng thử lại.");
    }
}
