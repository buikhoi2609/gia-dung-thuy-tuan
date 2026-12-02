package com.thuytuan.giadung.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thuytuan.giadung.config.AuthInterceptor;
import com.thuytuan.giadung.entity.TaiKhoan;
import com.thuytuan.giadung.repository.TaiKhoanRepository;
import com.thuytuan.giadung.service.TokenStore;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class HostedLoginTest {
    @RestController
    static class TestProducts {
        @GetMapping("/api/san-pham")
        String list() { return "products"; }

        @PostMapping("/api/san-pham")
        String create() { return "created"; }
    }

    @Test
    void loginReturnsBadRequestForUnreadableJson() throws Exception {
        var users = mock(TaiKhoanRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var mvc = MockMvcBuilders.standaloneSetup(new AuthController(users, new BCryptPasswordEncoder(4), new TokenStore()))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Nội dung JSON thiếu hoặc không hợp lệ"));
        verifyNoInteractions(users);
    }

    @Test
    void viewerMustLogInAndCannotModifyData() throws Exception {
        var users = mock(TaiKhoanRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var encoder = new BCryptPasswordEncoder(4);
        var tokens = new TokenStore();
        var viewer = new TaiKhoan();
        viewer.setMaNV("VIEW1");
        viewer.setTenDangNhap("viewer");
        viewer.setHoTen("Viewer");
        viewer.setVaiTro("Người xem");
        viewer.setMatKhau(encoder.encode("test-password"));
        when(users.findByTenDangNhap("viewer")).thenReturn(Optional.of(viewer));

        var mvc = MockMvcBuilders.standaloneSetup(new AuthController(users, encoder, tokens), new TestProducts())
            .setControllerAdvice(new GlobalExceptionHandler())
            .addInterceptors(new AuthInterceptor(tokens))
            .build();

        mvc.perform(get("/api/san-pham")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenDangNhap\":\"viewer\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"matKhau\":\"test-password\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenDangNhap\":\"viewer\",\"matKhau\":\"wrong\"}"))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isForbidden());

        var response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenDangNhap\":\" viewer \",\"matKhau\":\"test-password\"}"))
            .andExpect(status().isOk()).andReturn().getResponse();
        String token = new ObjectMapper().readTree(response.getContentAsString()).get("token").asText();

        mvc.perform(get("/api/auth/me").header("X-Auth-Token", token)).andExpect(status().isOk());
        mvc.perform(get("/api/san-pham").header("X-Auth-Token", token)).andExpect(status().isOk());
        mvc.perform(post("/api/san-pham").header("X-Auth-Token", token)).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout").header("X-Auth-Token", token)).andExpect(status().isOk());
        mvc.perform(get("/api/san-pham").header("X-Auth-Token", token)).andExpect(status().isUnauthorized());
    }
}
