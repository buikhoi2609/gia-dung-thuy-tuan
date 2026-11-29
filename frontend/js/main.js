
import {
    ME,
    isAdmin
} from "./config/config.js";

import { initAuth } from "./modules/auth.js";

import { initModal } from "./components/modal.js";
import { toast } from "./components/toast.js";

import { loadSP } from "./modules/product.js";
import { loadDM } from "./modules/category.js";
import { loadNCC } from "./modules/supplier.js";
import { loadKho } from "./modules/inventory.js";
import { loadDH } from "./modules/order.js";
import { loadKH } from "./modules/customer.js";
import { loadNV } from "./modules/employee.js";
import { loadTK } from "./modules/account.js";
import { report } from "./modules/report.js";
import { dash } from "./modules/dashboard.js";

// Khởi tạo giao diện đăng nhập
function initApp() {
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

    document.getElementById("rpM").value = "2026-11";
    document.getElementById("rpY").value = 2026;
    document.getElementById("y0").textContent = 2026;

    document.querySelectorAll(".ni").forEach(item => {
        item.onclick = () => go(item.dataset.pg, item);
    });

    loadAll();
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

// Tải dữ liệu ban đầu
async function loadAll() {
    try {
        await Promise.all([
            loadDM(true),
            loadSP(),
            loadNCC(),
            loadKho(),
            loadDH(),
            loadKH(),
            report(),
            dash()
        ]);

        if (isAdmin()) {
            await Promise.all([
                loadNV(),
                loadTK()
            ]);
        }
    } catch (error) {
        toast("❌ " + error.message);
    }
}

// Chạy ứng dụng
document.addEventListener("DOMContentLoaded", initApp);
