package com.thuytuan.giadung.config;

import com.thuytuan.giadung.service.TokenStore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final TokenStore tokens;
    public AuthInterceptor(TokenStore t) { this.tokens = t; }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object h) throws Exception {
        String path = req.getRequestURI();
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) return true;
        if (path.equals("/api/auth/login") || path.equals("/api/auth/register")) return true;
        String token = req.getHeader("X-Auth-Token");
        if (token == null) {
            String auth = req.getHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) token = auth.substring(7);
        }
        TokenStore.Session s = tokens.get(token);
        if (s == null) {
            res.setStatus(401);
            res.setContentType("application/json;charset=UTF-8");
            res.getWriter().write("{\"error\":\"Chua dang nhap (thieu/khong dung token)\"}");
            return false;
        }
        req.setAttribute("maNV", s.maNV());
        req.setAttribute("tenDangNhap", s.tenDangNhap());
        req.setAttribute("vaiTro", s.vaiTro());
        // chi Quan ly moi duoc vao /api/nhan-vien va xem /api/auth/users
        if ("Người xem".equals(s.vaiTro()) && !("GET".equals(req.getMethod()) || path.equals("/api/auth/logout"))) {
            res.setStatus(403);
            res.setContentType("application/json;charset=UTF-8");
            res.getWriter().write("{\"error\":\"Tai khoan chi co quyen xem\"}");
            return false;
        }
        if ((path.startsWith("/api/nhan-vien") || path.equals("/api/auth/users"))
                && !"Quản lý".equals(s.vaiTro())) {
            res.setStatus(403);
            res.setContentType("application/json;charset=UTF-8");
            res.getWriter().write("{\"error\":\"Chi Quan ly duoc truy cap\"}");
            return false;
        }
        return true;
    }
}
