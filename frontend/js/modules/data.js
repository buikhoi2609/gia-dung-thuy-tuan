import { productImage } from "../components/product-image.js";
import { bindMutations, resources, rowActions } from "./crud.js";
import { api } from "../service/api.js";
import { bars } from "../components/chart.js";
import { fmt } from "../utils/format.js";
import { $, V, khN, nvN } from "../utils/helpers.js";

let refresh;
let handleError;
let readOnly;

async function loadTable(id, path, columns) {
    const rows = await api(path);
    const body = $(id);
    body.replaceChildren();
    for (const row of rows) {
        const tr = body.insertRow();
        for (const column of columns) {
            const value = typeof column === "function" ? column(row) : row[column];
            const cell = tr.insertCell();
            if (value instanceof Node) cell.append(value);
            else cell.textContent = value ?? "";
        }
        if (resources[id]) {
            const cell = tr.insertCell();
            if (!readOnly) rowActions(cell, id, row, () => refresh(id), handleError);
        }
    }
}

function search(path, fields) {
    const params = new URLSearchParams();
    for (const [name, id] of Object.entries(fields)) {
        const value = V(id);
        if (value) params.set(name, value);
    }
    return "/api/" + path + "?" + params;
}

export const loadSP = () => loadTable("bSP", search("san-pham", { q: "qSP", maDM: "fDM" }), [
    productImage, "maSP", "tenSP", row => row.danhMuc?.maDM ?? "—", row => row.danhMuc?.tenDM,
    row => row.maNCC ?? "—", row => fmt(row.giaBan),
    "soLuongTon", "trangThai"
]);

async function loadCategories() {
    const categories = await api("/api/danh-muc");
    const select = $("fDM");
    const selected = select.value;
    select.replaceChildren(new Option("— Tất cả danh mục —", ""));
    for (const category of categories) select.add(new Option(category.tenDM, category.maDM));
    if (categories.some(category => category.maDM === selected)) select.value = selected;
    await Promise.all([loadDM(), loadSP()]);
}

const loadDM = () => loadTable("bDM", search("danh-muc", { q: "qDM" }), ["maDM", "tenDM", "moTa"]);
const loadNCC = () => loadTable("bNCC", search("nha-cung-cap", { q: "qNCC" }), ["maNCC", "tenNCC", "soDienThoai", "email", "trangThai"]);
const loadKH = () => loadTable("bKH", search("khach-hang", { q: "qKH" }), ["maKH", "hoTen", "soDienThoai", "email", "diaChi"]);
const loadNV = () => loadTable("bNV", search("nhan-vien", { q: "qNV" }), ["maNV", "hoTen", "soDienThoai", "chucVu", "tenDangNhap", "trangThai"]);
const loadTK = () => loadTable("bTK", "/api/auth/users", ["maNV", "tenDangNhap", "hoTen", "vaiTro"]);
const loadDH = () => loadTable("bDH", search("don-hang", { q: "qDH", trangThai: "fDH" }), [
    "maDH", row => row.khachHang?.maKH ?? "—", row => khN(row) || "Khách lẻ", nvN, "ngayDatHang", row => fmt(row.tongTien), "trangThai"
]);
const loadKho = () => Promise.all([
    loadTable("bKho", "/api/kho/ton-kho", ["maSP", "tenSP", "ton", "muc", ""]),
    loadTable("bSo", "/api/kho/so", ["ngay", "tenSP", "loai", "soLuong", "ghiChu"])
]);

async function dashboard(year) {
    const [summary, monthly, best, products] = await Promise.all([
        api("/api/thong-ke/tong-quan"),
        api("/api/thong-ke/doanh-thu-thang?nam=" + year),
        api("/api/thong-ke/ban-chay?top=5"),
        api("/api/san-pham")
    ]);
    $("dRev").textContent = fmt(summary.doanhThu);
    $("dOrd").textContent = summary.tongDon;
    $("dPro").textContent = summary.tongSanPham;
    $("dLow").textContent = summary.sapHetHang;
    $("y0").textContent = year;
    bars($("c7"), monthly.map(row => row.thang), monthly.map(row => row.doanhThu));
    $("best").replaceChildren(...best.map(row => {
        const line = document.createElement("p");
        line.textContent = row.tenSP + " · " + row.soLuong;
        return line;
    }));
    $("lowB").replaceChildren();
    for (const product of products.filter(row => row.soLuongTon < 15)) {
        const tr = $("lowB").insertRow();
        tr.insertCell().append(productImage(product));
        for (const value of [product.maSP, product.tenSP,
            product.soLuongTon, fmt(product.giaBan), ""]) {
            tr.insertCell().textContent = value ?? "";
        }
    }
}

async function report() {
    const [year, month] = V("rpM").split("-");
    const reportYear = Number(V("rpY"));
    if (!year || !month || !Number.isInteger(reportYear) || reportYear < 1 || reportYear > 9999) {
        throw new Error("Hãy chọn tháng và năm báo cáo hợp lệ");
    }
    const [daily, monthly] = await Promise.all([
        api("/api/thong-ke/doanh-thu-ngay?nam=" + year + "&thang=" + month),
        api("/api/thong-ke/doanh-thu-thang?nam=" + reportYear)
    ]);
    $("yL").textContent = reportYear;
    bars($("cM"), daily.map(row => row.ngay.slice(-2)), daily.map(row => row.doanhThu));
    bars($("cY"), monthly.map(row => row.thang), monthly.map(row => row.doanhThu));
    $("rpOut").textContent = "Doanh thu tháng " + month + "/" + year + " · " +
        fmt(daily.reduce((total, row) => total + Number(row.doanhThu), 0));
}

export function initData(isAdmin, onError, viewer = false) {
    readOnly = viewer;
    const now = new Date();
    const year = now.getFullYear();
    $("rpM").value = year + "-" + String(now.getMonth() + 1).padStart(2, "0");
    $("rpY").value = year;

    for (const [id, load] of Object.entries({
        qSP: loadSP, fDM: loadSP, qDM: loadDM, qNCC: loadNCC, qDH: loadDH,
        fDH: loadDH, qKH: loadKH, qNV: loadNV
    })) {
        $(id).addEventListener("change", () => load().catch(onError));
    }
    $("btnRp").onclick = () => report().catch(onError);

    handleError = onError;
    const reload = {
        bSP: () => Promise.all([loadSP(), loadKho(), dashboard(year)]),
        bDM: () => Promise.all([loadCategories(), dashboard(year)]),
        bNCC: loadNCC,
        bKH: () => Promise.all([loadKH(), loadDH()]),
        bNV: loadNV,
        bDH: () => Promise.all([loadDH(), loadSP(), loadKho(), dashboard(year)]),
        bKho: () => Promise.all([loadKho(), loadSP(), dashboard(year)])
    };
    refresh = id => reload[id]();
    if (viewer) {
        for (const { add } of Object.values(resources)) $(add).hidden = true;
        $("btnNhap").hidden = true;
    } else {
        bindMutations(isAdmin, refresh, onError);
    }

    const requests = [loadCategories(), loadNCC(), loadKho(), loadDH(), loadKH(), dashboard(year)];
    if (isAdmin) requests.push(loadNV(), loadTK());
    requests.forEach(request => request.catch(onError));
}
