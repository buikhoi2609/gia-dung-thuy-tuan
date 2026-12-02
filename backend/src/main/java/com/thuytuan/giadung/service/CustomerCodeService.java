package com.thuytuan.giadung.service;

import com.thuytuan.giadung.repository.KhachHangRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;

/** Generates unique customer IDs formatted KH followed by six decimal digits. */
@Service
public class CustomerCodeService {
    private static final int MAX_ATTEMPTS = 100;
    private final KhachHangRepository customers;
    private final SecureRandom random = new SecureRandom();

    public CustomerCodeService(KhachHangRepository customers) {
        this.customers = customers;
    }

    public String nextCode() {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String code = "KH" + String.format(java.util.Locale.ROOT, "%06d", random.nextInt(1_000_000));
            if (!customers.existsById(code)) return code;
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Không thể tạo mã khách hàng duy nhất, vui lòng thử lại");
    }
}
