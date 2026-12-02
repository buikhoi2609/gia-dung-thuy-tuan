import { productImage } from "../components/product-image.js";
import { bindMutations, resources, rowActions, editWarehouseEntry, deleteWarehouseEntry, editInventoryStock } from "./crud.js?v=20261203-inventory-code";
import { api } from "../service/api.js";
import { bars } from "../components/chart.js";
import { fmt } from "../utils/format.js";
import { $, V, nvN, supplierCode } from "../utils/helpers.js";
import { visibleProduct, visibleStockRow } from "../utils/product-visibility.js?v=20261203-inventory-code";
import { inventoryTypeLabel } from "../utils/inventory-labels.js";

let refresh;
let handleError;
let readOnly;

async function loadTable(id, path, columns) {
    const received = await api(path);
    const rows = id === "bSP" ? received.filter(visibleProduct) : received;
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
    row => supplierCode(row) || "Chưa gán", row => fmt(row.giaBan),
    "soLuongTon", "trangThai"
]);

async function loadCategories() {
    const categories = await api("/api/danh-muc");
    const select = $("fDM");
    const selected = select.value;
    select.replaceChildren(new Option("— Tất cả danh mục —", ""));
    for (const category of categories) select.add(new Option(category.tenDM, category.maDM));
    if (categories.some(category => String(category.maDM) === selected)) select.value = selected;
    await Promise.all([loadDM(), loadSP()]);
}

const loadDM = () => loadTable("bDM", search("danh-muc", { q: "qDM" }), ["maDM", "tenDM", "moTa"]);
const loadNCC = () => loadTable("bNCC", search("nha-cung-cap", { q: "qNCC" }), ["maNCC", "tenNCC", "soDienThoai", "email", "trangThai"]);
const loadNV = () => loadTable("bNV", search("nhan-vien", { q: "qNV", trangThai: "fNV" }), ["maNV", "hoTen", "soDienThoai", "email", "diaChi", "chucVu", "tenDangNhap", "trangThai"]);
const loadTK = () => loadTable("bTK", "/api/auth/users", ["maNV", "tenDangNhap", "hoTen", "vaiTro"]);
let orderTableRequest = 0;

async function loadDH() {
    const request = ++orderTableRequest;
    const [orders, customers] = await Promise.all([api("/api/don-hang"), api("/api/khach-hang")]);
    if (request !== orderTableRequest) return;

    const byId = new Map(customers.map(customer => [customer.maKH, customer]));
    const withOrders = new Set(orders.map(order => order.khachHang?.maKH));
    const rows = orders.map(order => ({
        order,
        customer: byId.get(order.khachHang?.maKH) ?? order.khachHang
    }));
    for (const customer of customers) {
        if (!withOrders.has(customer.maKH)) rows.push({ customer });
    }

    const query = V("qDH").toLocaleLowerCase("vi");
    const status = V("fDH");
    const body = $("bDH");
    body.replaceChildren();
    for (const { order, customer } of rows) {
        if (status && order?.trangThai !== status) continue;
        const name = customer?.hoTen ?? "Khách lẻ";
        if (query && ![order?.maDH, customer?.maKH, name, customer?.soDienThoai, order && nvN(order)]
            .some(value => value?.toLocaleLowerCase("vi").includes(query))) continue;

        const row = body.insertRow();
        row.insertCell().textContent = order?.maDH ?? "Chưa có đơn";
        const photos = row.insertCell();
        const items = order?.chiTiet?.filter(item => item.sanPham) ?? [];
        if (items.length) {
            const list = document.createElement("ul");
            list.className = "order-photos";
            for (const { sanPham, soLuong } of items) {
                const entry = document.createElement("li");
                const caption = document.createElement("span");
                caption.textContent = sanPham.tenSP + " × " + soLuong;
                entry.append(productImage(sanPham), caption);
                list.append(entry);
            }
            photos.append(list);
        } else {
            photos.textContent = "—";
        }
        for (const value of [
            customer?.maKH, name,
            customer?.soDienThoai, customer?.email, customer?.diaChi,
            order && nvN(order), order?.ngayDatHang, order && fmt(order.tongTien), order?.trangThai
        ]) {
            row.insertCell().textContent = value ?? "—";
        }

        const orderActions = row.insertCell();
        const customerActions = row.insertCell();
        if (readOnly) continue;
        if (order) rowActions(orderActions, "bDH", order, () => refresh("bDH"), handleError);
        if (customer) rowActions(customerActions, "bKH", customer, () => refresh("bKH"), handleError);
    }
}

async function loadKho() {
    const inventory = (await api("/api/kho/ton-kho")).filter(visibleStockRow);
    const inventoryBody = $("bKho");
    inventoryBody.replaceChildren();
    for (const product of inventory) {
        const tr = inventoryBody.insertRow();
        for (const value of [product.maSP, product.tenSP, product.ton, product.muc]) {
            tr.insertCell().textContent = value ?? "";
        }
        const actions = tr.insertCell();
        if (!readOnly) {
            const edit = document.createElement("button");
            edit.type = "button";
            edit.className = "btn bg sm";
            edit.textContent = "Sửa";
            edit.onclick = () => editInventoryStock(product, () => refresh("bKho"), handleError);
            actions.append(edit);
            const del = document.createElement("button");
            del.type = "button";
            del.className = "btn bg sm";
            del.textContent = "Xóa";
            del.style.marginLeft = "6px";
            del.onclick = () => deleteWarehouseEntry(product, "product", () => refresh("bKho"), handleError);
            actions.append(del);
        }
    }
    const entries = (await api("/api/kho/so")).filter(visibleStockRow);
    const body = $("bSo");
    body.replaceChildren();
    for (const entry of entries) {
        const tr = body.insertRow();
        for (const value of [entry.ngay, entry.tenSP, inventoryTypeLabel(entry.loai), entry.soLuong, entry.ghiChu]) {
            tr.insertCell().textContent = value ?? "";
        }
        const actions = tr.insertCell();
        if (!readOnly && entry.loai !== "ban") {
            const button = document.createElement("button");
            button.type = "button";
            button.className = "btn bg sm";
            button.textContent = "Sửa";
            button.onclick = () => editWarehouseEntry(entry, () => refresh("bKho"), handleError);
            actions.append(button);
            const del = document.createElement("button");
            del.type = "button";
            del.className = "btn bg sm";
            del.textContent = "Xóa";
            del.style.marginLeft = "6px";
            del.onclick = () => deleteWarehouseEntry(entry, "ledger", () => refresh("bKho"), handleError);
            actions.append(del);
        }
    }
}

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
    for (const product of products.filter(row => visibleProduct(row) && row.soLuongTon < 15)) {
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
        fDH: loadDH, qNV: loadNV, fNV: loadNV
    })) {
        $(id).addEventListener("change", () => load().catch(onError));
    }
    $("btnRp").onclick = () => report().catch(onError);

    handleError = onError;
    const reload = {
        bSP: () => Promise.all([loadSP(), loadKho(), dashboard(year)]),
        bDM: () => Promise.all([loadCategories(), dashboard(year)]),
        bNCC: loadNCC,
        bKH: loadDH,
        bNV: loadNV,
        bDH: () => Promise.all([loadDH(), loadSP(), loadKho(), dashboard(year)]),
        bKho: () => Promise.all([loadKho(), loadSP(), dashboard(year)])
    };
    refresh = id => reload[id]();
    if (viewer) {
        for (const { add } of Object.values(resources)) {
            if (add) $(add).hidden = true;
        }
        $("btnNhap").hidden = true;
        $("btnXuat").hidden = true;
    } else {
        bindMutations(isAdmin, refresh, onError);
    }

    const requests = [loadCategories(), loadNCC(), loadKho(), loadDH(), dashboard(year)];
    if (isAdmin) requests.push(loadNV(), loadTK());
    requests.forEach(request => request.catch(onError));
}
