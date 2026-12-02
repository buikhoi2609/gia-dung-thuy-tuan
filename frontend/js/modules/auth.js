
import {
    API,
    hosted,
    setAPI,
    setUser
} from "../config/config.js";

import { api } from "../service/api.js";
import { $ } from "../utils/helpers.js";

export function showReg(isReg) {
    $("fL").style.display = isReg ? "none" : "block";
    $("fR").style.display = isReg ? "block" : "none";

    $("at").textContent = isReg
        ? "Đăng ký"
        : "Đăng nhập";
}

export function initAuth() {
    $("apiUrl").value = API;
    $("apiSettings").hidden = hosted;
    $("backendHint").hidden = hosted;
    $("registerLink").hidden = hosted;

    $("goReg").onclick = event => {
        event.preventDefault();
        showReg(true);
    };

    $("goLogin").onclick = event => {
        event.preventDefault();
        showReg(false);
    };

    $("fL").onsubmit = async (event) => {
        event.preventDefault();

        const url = $("apiUrl").value.trim().replace(/\/$/, "");
        try {
            if (!hosted) {
                if (!url) throw new Error("Hãy nhập địa chỉ backend, ví dụ http://localhost:8080");
                setAPI(url);
            }
            const user = await api("/api/auth/login", {
                method: "POST",
                body: JSON.stringify({
                    tenDangNhap: $("l_u").value.trim(),
                    matKhau: $("l_p").value
                })
            });

            if (!user?.token) {
                throw new Error("Máy chủ chưa trả về phiên đăng nhập. Hãy kiểm tra địa chỉ backend.");
            }
            setUser(user);

            document.dispatchEvent(
                new CustomEvent("auth:success")
            );

        } catch (error) {
            console.error(error);
            $("ae").textContent = error instanceof TypeError
                ? "Không kết nối được với backend. Kiểm tra Spring Boot đang chạy và địa chỉ API."
                : "❌ " + error.message;
        }
    };

    $("btnReg").onclick = async () => {
        try {
            await api("/api/auth/register", {
                method: "POST",
                body: JSON.stringify({
                    tenDangNhap: $("r_u").value.trim(),
                    matKhau: $("r_p").value,
                    hoTen: $("r_n").value
                })
            });

            showReg(false);

            $("ae").style.color = "#16a34a";
            $("ae").textContent =
                "✅ Đăng ký thành công, hãy đăng nhập";

        } catch (error) {
            $("ae").textContent = "❌ " + error.message;
        }
    };

    $("btnOut").onclick = async () => {
        try {
            await api("/api/auth/logout", {
                method: "POST"
            });
        } catch (error) {
            // Vẫn xóa phiên đăng nhập ở Frontend
        }

        setUser(null);
        location.reload();
    };
}
