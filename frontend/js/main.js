
import {
    ME,
    TOKEN,
    setUser,
    isAdmin
} from "./config/config.js";

import { api } from "./service/api.js";
import { initAuth } from "./modules/auth.js";

import { initModal } from "./components/modal.js";
import { toast } from "./components/toast.js";

import { initData } from "./modules/data.js?v=20261203-delete-stock-keep-ledger";

// Khởi tạo giao diện đăng nhập
async function initApp() {
    initAuth();
    initModal();

    // Lắng nghe sự kiện đăng nhập thành công
    document.addEventListener("auth:success", () => {
        enter();
    });

    if (TOKEN) {
        const token = TOKEN;
        try {
            const user = await api("/api/auth/me");
            if (TOKEN === token) {
                setUser({ ...user, token });
                enter();
            }
        } catch (error) {
            if (TOKEN === token) {
                setUser(null);
                document.getElementById("ae").textContent = "Vui lòng đăng nhập lại. " + error.message;
            }
        }
    }
}

// Hiển thị giao diện chính
function enter() {
    document.getElementById("auth").style.display = "none";
    document.getElementById("app").style.display = "block";
    document.getElementById("btnOut").style.display = "inline-block";

    document.getElementById("chip").textContent =
        "👤 " + ME.hoTen + " • " + ME.vaiTro;

    document.getElementById("hi").textContent =
        ME.hoTen + "!";

    document.getElementById("niNV").style.display =
        isAdmin() ? "flex" : "none";

    document.getElementById("niTK").style.display =
        isAdmin() ? "flex" : "none";

    document.querySelectorAll(".ni").forEach(item => {
        item.onclick = () => go(item.dataset.pg, item);
    });

    initData(isAdmin(), error => toast("❌ " + error.message), ME.vaiTro === "Người xem");
}

// Chuyển trang
function go(page, element) {
    if (
        (page === "nv" || page === "tk") &&
        !isAdmin()
    ) {
        toast("⛔ Chỉ Quản lý được truy cập");
        return;
    }

    document.querySelectorAll(".ni").forEach(item => {
        item.classList.remove("on");
    });

    element.classList.add("on");

    document.querySelectorAll(".pg").forEach(item => {
        item.classList.remove("on");
    });

    document.getElementById("p-" + page)?.classList.add("on");
}

// Chạy ứng dụng
document.addEventListener("DOMContentLoaded", initApp);
