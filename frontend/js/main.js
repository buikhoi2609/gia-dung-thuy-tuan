import { demoMode } from "./service/demo.js";

import {
    ME,
    isAdmin
} from "./config/config.js";

import { initAuth } from "./modules/auth.js";

import { initModal } from "./components/modal.js";
import { toast } from "./components/toast.js";

import { initData } from "./modules/data.js";

// Khởi tạo giao diện đăng nhập
function initApp() {
    if (demoMode) {
        enter();
        return;
    }
    initAuth();
    initModal();

    // Nếu đã đăng nhập trước đó
    if (ME) {
        enter();
    }

    // Lắng nghe sự kiện đăng nhập thành công
    document.addEventListener("auth:success", () => {
        location.reload();
    });
}

// Hiển thị giao diện chính
function enter() {
    const admin = !demoMode && isAdmin();
    document.getElementById("auth").style.display = "none";
    document.getElementById("app").style.display = "block";
    if (!demoMode) document.getElementById("btnOut").style.display = "inline-block";

    document.getElementById("chip").textContent =
        demoMode ? "Bản xem thử · Dữ liệu mẫu" : "👤 " + ME.hoTen + " • " + ME.vaiTro;

    document.getElementById("hi").textContent =
        demoMode ? "khách xem thử!" : ME.hoTen + "!";

    document.getElementById("niNV").style.display =
        admin ? "flex" : "none";

    document.getElementById("niTK").style.display =
        admin ? "flex" : "none";

    document.querySelectorAll(".ni").forEach(item => {
        item.onclick = () => go(item.dataset.pg, item);
    });

    initData(admin, error => toast("❌ " + error.message), demoMode);
}

// Chuyển trang
function go(page, element) {
    if (
        (page === "nv" || page === "tk") &&
        (demoMode || !isAdmin())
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
