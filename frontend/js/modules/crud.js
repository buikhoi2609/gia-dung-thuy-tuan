import { prepareProductPhoto } from "../components/upload-image.js";
import { productImage } from "../components/product-image.js";
import { api } from "../service/api.js";
import { ME } from "../config/config.js";
import { openModal, closeModal } from "../components/modal.js";
import { toast } from "../components/toast.js";
import { $, supplierCode } from "../utils/helpers.js";
import { markProductDeleted, clearProductDeleted } from "../utils/product-visibility.js?v=20261203-delete-stock-keep-ledger";

const text = (name, label, maxLength, required = false, value = "") =>
    ({ name, label, maxLength, required, value });
const number = (name, label, step = "1", min = 0) =>
    ({ name, label, type: "number", required: true, value: min, min, step });
const select = (name, label, options, required = true) =>
    ({ name, label, options, required });
const phone = required => ({ ...text("soDienThoai", "Số điện thoại", 20, required), type: "tel" });
const contact = required => [
    phone(required), { ...text("email", "Email", 100), type: "email" }, text("diaChi", "Địa chỉ", 255)
];
const statuses = ["Mới", "Đã xác nhận", "Hoàn tất", "Đã hủy"];
const choices = values => values.map(value => [value, value]);
const endpoint = resource => "/api/" + resource.path;
const detail = (resource, row) => endpoint(resource) + "/" + encodeURIComponent(row[resource.key]);

export const resources = {
    bSP: {
        path: "san-pham", label: "sản phẩm", key: "maSP", add: "btnAddSp",
        async fields(row) {
            const [categories, suppliers] = await Promise.all([api("/api/danh-muc"), api("/api/nha-cung-cap")]);
            return [
                text("tenSP", "Tên sản phẩm", 150, true),
                select("maDM", "Danh mục", [["", "Chọn danh mục"], ...categories.map(c => [c.maDM, c.tenDM])]),
                select("maNCC", "Nhà cung cấp", [["", "Chưa gán nhà cung cấp"],
                    ...suppliers.map(s => [s.maNCC, s.maNCC + " · " + s.tenNCC])], false),
                text("donViTinh", "Đơn vị tính", 20, true, "Cái"),
                number("giaNhap", "Giá nhập"), number("giaBan", "Giá bán"),
                number("soLuongTon", "Số lượng tồn"), { ...text("hinhAnh", "Đường dẫn ảnh hoặc biểu tượng", 255, false, "📦"),
                    placeholder: "https://… hoặc ./images/ten-san-pham.jpg" },
                text("trangThai", "Trạng thái", 30, true, "Đang kinh doanh")
            ].map(field => field.name === "maDM" ? { ...field, value: row?.danhMuc?.maDM } : field);
        }
    },
    bDM: {
        path: "danh-muc", label: "danh mục", key: "maDM", add: "btnAddDm",
        fields: () => [text("tenDM", "Tên danh mục", 100, true), text("moTa", "Mô tả", 255)]
    },
    bNCC: {
        path: "nha-cung-cap", label: "nhà cung cấp", key: "maNCC", add: "btnAddNcc",
        fields: () => [text("tenNCC", "Tên nhà cung cấp", 150, true), ...contact(true),
            text("trangThai", "Trạng thái", 30, true, "Đang hợp tác")]
    },
    bKH: {
        path: "khach-hang", label: "khách hàng", key: "maKH",
        fields: () => [text("hoTen", "Họ tên", 100, true), ...contact(true)]
    },
    bNV: {
        path: "nhan-vien", label: "nhân viên", key: "maNV", add: "btnAddNv",
        fields(row) {
            const states = ["Đang làm", "Tạm nghỉ", "Nghỉ hẳn"];
            if (row?.trangThai && !states.includes(row.trangThai)) states.push(row.trangThai);
            return [text("hoTen", "Họ tên", 100, true), ...contact(false),
                text("chucVu", "Chức vụ", 100, true, "Nhân viên bán hàng"),
                text("tenDangNhap", "Tài khoản liên kết", 50),
                select("trangThai", "Trạng thái", choices(states))];
        }
    },
    bDH: { path: "don-hang", label: "đơn hàng", key: "maDH", add: "btnAddDh" }
};

function input(form, field, initial) {
    const label = document.createElement("label");
    label.textContent = field.label;
    const control = document.createElement(field.options ? "select" : "input");
    if (field.options) {
        for (const [value, title] of field.options) control.add(new Option(title, value));
    } else {
        control.type = field.type || "text";
        if (field.maxLength) control.maxLength = field.maxLength;
        if (field.placeholder) control.placeholder = field.placeholder;
        if (field.step) {
            control.step = field.step;
            control.min = field.min;
        }
    }
    control.name = field.name;
    control.required = field.required || false;
    control.readOnly = field.readOnly || false;
    control.value = initial ?? field.value ?? field.options?.[0]?.[0] ?? "";
    label.append(control);
    form.append(label);
    return control;
}

function payload(form) {
    return Object.fromEntries(Array.from(form.elements)
        .filter(control => control.name && !control.disabled)
        .map(control => {
            const value = control.value.trim();
            if (control.required && !value) throw new Error("Vui lòng điền đầy đủ các trường bắt buộc");
            return [control.name, control.type === "number" ? Number(value) : value];
        }));
}

function button(parent, label, action, onError) {
    const control = document.createElement("button");
    control.type = "button";
    control.className = "btn bg sm";
    control.textContent = label;
    control.onclick = async () => {
        control.disabled = true;
        try {
            await action();
        } catch (error) {
            onError(error);
        } finally {
            control.disabled = false;
        }
    };
    parent.append(control);
    return control;
}

function dialog(title, saveLabel, build, save, reload, message, onError) {
    openModal(title, "", "");
    const container = $("mb");
    const form = document.createElement("form");
    form.className = "fm fl";
    const errorLine = document.createElement("p");
    errorLine.className = "fl";
    errorLine.setAttribute("role", "alert");
    errorLine.style.color = "#dc2626";
    container.append(form, errorLine);
    build(form);
    const saveButton = $("btnSave");
    saveButton.textContent = saveLabel;
    const cancel = $("btnCancel");
    const overlay = $("ov");
    form.onsubmit = async event => {
        let saveResult;
        event.preventDefault();
        if (saveButton.disabled) return;
        const values = [...form.elements].map(control => [control, control.disabled]);
        saveButton.disabled = cancel.disabled = true;
        overlay.dataset.saving = "true";
        errorLine.textContent = "";
        try {
            const data = payload(form);
            for (const [control] of values) control.disabled = true;
            saveResult = await save(data);
        } catch (error) {
            errorLine.textContent = error.message;
            return;
        } finally {
            delete overlay.dataset.saving;
            saveButton.disabled = cancel.disabled = false;
            for (const [control, disabled] of values) control.disabled = disabled;
        }
        closeModal();
        try {
            await reload();
            toast(typeof message === "function" ? message(saveResult) : message);
        } catch (error) {
            // Database action already succeeded, but never claim that the
            // displayed tables are current if refreshing them failed.
            onError(error);
        }
    };
    saveButton.onclick = () => form.requestSubmit();
}

const send = (path, method, values) => api(path, { method, body: JSON.stringify(values) });

async function edit(resource, row, reload, onError) {
    if (resource === resources.bDH) {
        if (!row) return addOrder(reload, onError);
        const options = choices(statuses);
        if (row.trangThai && !statuses.includes(row.trangThai)) options.unshift([row.trangThai, row.trangThai]);
        dialog("Cập nhật trạng thái " + row.maDH, "Lưu", form =>
            input(form, select("trangThai", "Trạng thái", options), row.trangThai),
        data => send(detail(resource, row), "PATCH", data), reload, "Đã cập nhật đơn hàng", onError);
        return;
    }

    const fields = await resource.fields(row);
    let photoInput;
    let uploadedPhoto;
    let preparedPhoto;
    dialog((row ? "Sửa " : "Thêm ") + resource.label, "Lưu", form => {
        input(form, resource === resources.bSP && !row
            ? { ...text(resource.key, "Mã sản phẩm (SP + 6 số, tự động khi lưu)", 8), readOnly: true,
                placeholder: "Tự động tạo SP######" }
            : { ...text(resource.key, "Mã", 20, true), readOnly: resource === resources.bNV && Boolean(row) },
            row?.[resource.key]);
        for (const field of fields) {
            const value = field.name === "maNCC" && resource === resources.bSP
                ? supplierCode(row) : row?.[field.name];
            input(form, field, value);
        }
        if (resource === resources.bSP) {
            photoInput = input(form, { name: "", label: "Chọn ảnh từ thiết bị (tối đa 20 MB)", type: "file" });
            photoInput.accept = "image/*";
            const preview = document.createElement("img");
            preview.alt = "Ảnh sản phẩm xem trước";
            preview.className = "product-upload-preview";
            preview.hidden = true;
            form.append(preview);
            photoInput.addEventListener("change", () => {
                uploadedPhoto = undefined;
                preview.hidden = true;
                const photo = photoInput.files[0];
                preparedPhoto = photo && prepareProductPhoto(photo).then(
                    blob => ({ blob }),
                    error => ({ error })
                );
                if (!preparedPhoto) return;
                preparedPhoto.then(({ blob, error }) => {
                    if (photoInput.files[0] !== photo) return;
                    if (error) {
                        onError(error);
                        return;
                    }
                    const reader = new FileReader();
                    reader.addEventListener("load", () => {
                        if (photoInput.files[0] !== photo) return;
                        preview.src = reader.result;
                        preview.hidden = false;
                    });
                    reader.readAsDataURL(blob);
                });
            });
        }
    }, async data => {
        const photo = photoInput?.files[0];
        if (photo) {
            const { blob, error } = await preparedPhoto;
            if (error) throw error;
            if (!uploadedPhoto) {
                const body = new FormData();
                body.append("file", blob, "product.jpg");
                uploadedPhoto = await api("/api/san-pham/anh", { method: "POST", body });
            }
            data.hinhAnh = uploadedPhoto.url;
        }
        const result = await send(row ? detail(resource, row) : endpoint(resource), row ? "PUT" : "POST", data);
        if (resource === resources.bSP) clearProductDeleted(data.maSP);
        return result;
    },
    reload, "Đã lưu " + resource.label, onError);
}

async function addOrder(reload, onError) {
    const [products, customers] = await Promise.all([api("/api/san-pham"), api("/api/khach-hang")]);
    const availableProducts = products.filter(p => Number(p.soLuongTon) >= 1);
    if (!availableProducts.length)
        throw new Error("Không thể tạo đơn hàng: tất cả sản phẩm đã hết hàng (tồn kho phải >= 1)");
    const items = [];
    const newCustomerOption = "__tao_khach_hang_moi__";
    const customerFields = [text("hoTen", "Họ tên", 100, true), ...contact(true)];
    dialog("Thêm đơn hàng", "Lưu", form => {
        form.classList.add("order-form");
        const customer = input(form, select("maKH", "Khách hàng", [[newCustomerOption, "Tạo khách hàng mới"], ["", "Khách lẻ"],
            ...customers.map(c => [c.maKH, c.maKH + " · " + c.hoTen])], false));
        input(form, select("phuongThucThanhToan", "Thanh toán", choices(["Tiền mặt", "Chuyển khoản", "Thẻ"])));
        const details = document.createElement("fieldset");
        details.className = "fm fl order-section";
        const legend = document.createElement("legend");
        legend.textContent = "Thông tin khách hàng sẽ được cập nhật khi lưu đơn";
        details.append(legend);
        form.append(details);
        const code = input(details, { ...text("", "Mã khách hàng", 20), readOnly: true });
        const controls = customerFields.map(field => input(details, field));
        const showCustomer = () => {
            const row = customers.find(c => c.maKH === customer.value);
            const creating = customer.value === newCustomerOption;
            details.hidden = !row && !creating;
            code.value = row?.maKH ?? "KH + 6 số (tự động khi lưu)";
            legend.textContent = creating ? "Thông tin khách hàng mới" : "Thông tin khách hàng sẽ được cập nhật khi lưu đơn";
            for (const control of controls) {
                control.disabled = !row && !creating;
                control.value = row?.[control.name] ?? "";
            }
        };
        customer.addEventListener("change", showCustomer);
        showCustomer();
        const lines = document.createElement("fieldset");
        lines.className = "fl order-section";
        const productsTitle = document.createElement("legend");
        productsTitle.textContent = "Sản phẩm trong đơn";
        const productRows = document.createElement("div");
        lines.append(productsTitle, productRows);
        form.append(lines);
        function addLine() {
            const line = document.createElement("div");
            line.className = "fm order-line";
            productRows.append(line);
            const product = input(line, select("", "Sản phẩm", availableProducts.map(p => [p.maSP, p.tenSP + " (" + p.maSP + ") · còn " + p.soLuongTon])));
            const quantity = input(line, number("", "Số lượng", "1", 1));
            const updateQuantityLimit = () => {
                const selected = availableProducts.find(row => row.maSP === product.value);
                quantity.max = selected ? String(selected.soLuongTon) : "1";
            };
            product.addEventListener("change", updateQuantityLimit);
            updateQuantityLimit();
            const preview = document.createElement("div");
            preview.className = "order-product-preview";
            const updatePreview = () => {
                const selected = availableProducts.find(row => row.maSP === product.value);
                preview.replaceChildren(productImage(selected));
            };
            product.addEventListener("change", updatePreview);
            updatePreview();
            line.append(preview);
            const item = { product, quantity };
            items.push(item);
            button(line, "Bỏ dòng", () => {
                if (items.length === 1) throw new Error("Đơn hàng cần ít nhất một sản phẩm");
                items.splice(items.indexOf(item), 1);
                line.remove();
            }, onError);
        }
        addLine();
        button(lines, "Thêm dòng sản phẩm", addLine, onError);
    }, ({ maKH, phuongThucThanhToan, ...details }) => {
        const lines = items.map(({ product, quantity }) => ({ maSP: product.value, soLuong: Number(quantity.value) }));
        if (lines.some(line => !line.maSP || !Number.isInteger(line.soLuong) || line.soLuong < 1)) {
            throw new Error("Cần chọn sản phẩm và nhập số lượng nguyên ít nhất là 1");
        }
        for (const item of lines) {
            const selected = availableProducts.find(row => row.maSP === item.maSP);
            if (!selected || Number(selected.soLuongTon) < 1)
                throw new Error("Sản phẩm đã hết hàng, không thể tạo đơn");
            if (item.soLuong > Number(selected.soLuongTon))
                throw new Error("Sản phẩm " + selected.tenSP + " chỉ còn " + selected.soLuongTon + " trong kho");
        }
        if (new Set(lines.map(line => line.maSP)).size !== lines.length) {
            throw new Error("Mỗi sản phẩm chỉ được xuất hiện một lần. Hãy gộp số lượng vào cùng một dòng");
        }
        const order = { phuongThucThanhToan, maNV: ME.maNV, trangThai: "Mới", items: lines };
        if (maKH === newCustomerOption) {
            order.khachHangMoi = details;
        } else if (maKH) {
            order.maKH = maKH;
            const customer = customers.find(c => c.maKH === maKH);
            const changes = Object.entries(details)
                .filter(([name, value]) => value !== (customer?.[name] ?? "").trim());
            if (changes.length) order.khachHang = Object.fromEntries(changes);
        }
        return send("/api/don-hang", "POST", order);
    }, reload, "Đã tạo đơn hàng", onError);
}

async function showEmployee(resource, row) {
    const employee = await api(detail(resource, row));
    openModal("Hồ sơ nhân viên", employee.maNV, "");
    const fields = [
        ["Họ tên", employee.hoTen], ["Số điện thoại", employee.soDienThoai],
        ["Email", employee.email], ["Địa chỉ", employee.diaChi],
        ["Chức vụ", employee.chucVu], ["Tài khoản liên kết", employee.tenDangNhap],
        ["Trạng thái", employee.trangThai]
    ];
    for (const [label, value] of fields) {
        const entry = document.createElement("p");
        const title = document.createElement("strong");
        title.textContent = label;
        entry.append(title, document.createElement("br"), value || "—");
        $("mb").append(entry);
    }
    $("btnSave").style.display = "none";
}

const productDeletionMessage = result => result?.mode === "deleted"
    ? "Đã xóa sản phẩm khỏi SQL Server và giao diện"
    : "Đã xóa sản phẩm và tồn kho; chỉ giữ lịch sử nhập – xuất và đơn hàng đã hoàn tất";

export function rowActions(cell, id, row, reload, onError) {
    const resource = resources[id];
    if (!resource) return;
    if (id === "bNV") {
        button(cell, "Xem", () => showEmployee(resource, row), onError);
        cell.append(" ");
    }
    button(cell, id === "bDH" ? "Đổi trạng thái" : "Sửa", () => edit(resource, row, reload, onError), onError);
    if (id === "bKH") return; // Customer records must not have a delete control.
    cell.append(" ");
    button(cell, "Xóa", () => dialog("Xóa " + resource.label, "Xóa", form => {
        const note = document.createElement("p");
        note.textContent = id === "bDH"
            ? "Xóa đơn hàng " + row.maDH + " khỏi giao diện và SQL Server? Thông tin khách hàng sẽ biến mất khỏi dòng đơn hàng này nhưng vẫn được giữ trong database để sử dụng lại. "
                + (row.trangThai === "Hoàn tất"
                    ? "Doanh thu đã hoàn tất sẽ được giữ lại trong báo cáo; số lượng hàng đã bán không được hoàn kho."
                    : "Nếu đơn đã trừ kho nhưng chưa hoàn tất, hàng sẽ được hoàn lại; đơn chưa hoàn tất không được tính doanh thu.")
            : id === "bSP"
                ? "Xóa sản phẩm " + row.maSP + " và số lượng tồn kho? Lịch sử nhập – xuất vẫn được giữ. Đơn hàng chưa hoàn tất sẽ chặn xóa."
                : "Bạn có chắc muốn xóa " + row[resource.key] + "?";
        form.append(note);
    }, async () => {
        const result = await api(detail(resource, row), { method: "DELETE" });
        if (id === "bSP") markProductDeleted(row.maSP);
        return result;
    }, reload,
    id === "bSP" ? productDeletionMessage : id === "bDH"
        ? "Đã xóa đơn hàng; thông tin khách hàng vẫn được lưu trong SQL Server"
        : "Đã xóa " + resource.label, onError), onError);
}

export function bindMutations(isAdmin, refresh, onError) {
    for (const [id, resource] of Object.entries(resources)) {
        if (resource.add && (id !== "bNV" || isAdmin)) {
            $(resource.add).onclick = () => edit(resource, null, () => refresh(id), onError).catch(onError);
        }
    }

    $("btnXuat").onclick = async () => {
        try {
            const products = await api("/api/san-pham");
            if (!products.length) throw new Error("Chưa có sản phẩm để xuất kho");
            dialog("Xuất kho", "Lưu", form => {
                input(form, select("maSP", "Sản phẩm", products.map(p => [p.maSP, p.tenSP])));
                input(form, number("soLuong", "Số lượng xuất", "1", 1));
                input(form, text("ghiChu", "Ghi chú", 255));
            }, data => send("/api/kho/xuat", "POST", data),
            () => refresh("bKho"), "Đã xuất kho", onError);
        } catch (error) { onError(error); }
    };
    $("btnNhap").onclick = async () => {
        try {
            const [products, suppliers] = await Promise.all([api("/api/san-pham"), api("/api/nha-cung-cap")]);
            if (!products.length) throw new Error("Hãy thêm sản phẩm trước khi nhập kho");
            dialog("Nhập kho", "Lưu", form => {
                const product = input(form, select("maSP", "Sản phẩm", products.map(p => [p.maSP, p.tenSP])));
                input(form, number("soLuong", "Số lượng nhập", "1", 1));
                const supplier = input(form, select("nhaCungCap", "Nhà cung cấp", [
                    ["", "Chọn nhà cung cấp"], ...suppliers.map(s => [s.maNCC, s.maNCC + " · " + s.tenNCC])
                ], false));
                const selectDefaultSupplier = () => {
                    const code = supplierCode(products.find(p => p.maSP === product.value));
                    supplier.value = suppliers.some(s => s.maNCC === code) ? code : "";
                };
                product.addEventListener("change", selectDefaultSupplier);
                selectDefaultSupplier();
                input(form, text("ghiChu", "Ghi chú", 75));
            }, data => {
                const supplier = suppliers.find(s => s.maNCC === data.nhaCungCap);
                return send("/api/kho/nhap", "POST", {
                    ...data, nhaCungCap: supplier ? supplier.maNCC + " · " + supplier.tenNCC : null,
                    ghiChu: data.ghiChu || null
                });
            }, () => refresh("bKho"), "Đã nhập kho", onError);
        } catch (error) {
            onError(error);
        }
    };
}

export function editInventoryStock(row, reload, onError) {
    dialog("Sửa sản phẩm trong kho: " + row.tenSP, "Lưu", form => {
        input(form, { ...text("maMoi", "Mã sản phẩm mới", 20, true) }, row.maSP);
        input(form, number("tonMoi", "Số lượng tồn mới", "1", 0), row.ton);
        input(form, text("ghiChu", "Lý do điều chỉnh", 180));
    }, async data => {
        const code = data.maMoi.trim();
        if (code !== row.maSP && !/^SP[0-9]{6}$/.test(code))
            throw new Error("Mã sản phẩm mới phải có dạng SP + 6 chữ số");
        if (!Number.isSafeInteger(data.tonMoi) || data.tonMoi < 0)
            throw new Error("Số lượng tồn phải là số nguyên không âm");
        const result = await send("/api/san-pham/" + encodeURIComponent(row.maSP) + "/ton-kho", "PATCH", {
            maMoi: code,
            tonCu: row.ton,
            tonMoi: data.tonMoi,
            ghiChu: data.ghiChu || ""
        });
        clearProductDeleted(result.maSP);
        return result;
    }, reload, "Đã cập nhật mã sản phẩm và tồn kho", onError);
}

export function editWarehouseEntry(row, reload, onError) {
    if (row.loai === "ban") {
        onError(new Error("Phiếu bán hàng được quản lý qua trạng thái đơn hàng, không sửa trực tiếp tại sổ kho"));
        return;
    }
    dialog("Sửa phiếu nhập / xuất kho", "Lưu", form => {
        input(form, { ...text("maSP", "Mã sản phẩm", 20), readOnly: true }, row.maSP);
        input(form, select("loai", "Loại", [["nhap", "Nhập"], ["xuat", "Xuất"]]), row.loai);
        input(form, number("soLuong", "Số lượng", "1", 1), row.soLuong);
        input(form, text("ghiChu", "Ghi chú", 255), row.ghiChu);
    }, data => send("/api/kho/so/" + encodeURIComponent(row.id), "PUT", data),
    reload, "Đã cập nhật phiếu kho", onError);
}

export function deleteWarehouseEntry(row, kind, reload, onError) {
    const isProduct = kind === "product";
    if (!isProduct && !["nhap", "xuat", "ban"].includes(row.loai)) {
        onError(new Error("Loại phiếu không hợp lệ"));
        return;
    }
    const item = isProduct ? row.maSP + " · " + row.tenSP : row.tenSP + " (" + row.ngay + ")";
    dialog(isProduct ? "Xóa khỏi tồn kho" : "Xóa phiếu nhập / xuất kho", "Xóa", form => {
        const notice = document.createElement("p");
        notice.textContent = isProduct
            ? "Xóa sản phẩm " + item + " khỏi SQL Server? Nếu còn đơn hàng hoặc phiếu kho liên quan, hệ thống sẽ từ chối xóa."
            : row.loai === "ban" ? "Xóa bản ghi bán hàng " + item + "? Không thay đổi tồn kho hoặc doanh thu." : "Xóa phiếu " + item + "? Phiếu sẽ bị xóa vĩnh viễn khỏi cơ sở dữ liệu và tồn kho sẽ được cập nhật; thao tác không thực hiện nếu làm tồn kho âm.";
        form.append(notice);
    }, async () => {
        const result = await api(isProduct
            ? "/api/san-pham/" + encodeURIComponent(row.maSP)
            : "/api/kho/so/" + encodeURIComponent(row.id), { method: "DELETE" });
        if (isProduct) markProductDeleted(row.maSP);
        return result;
    }, reload, isProduct ? productDeletionMessage : "Đã xóa phiếu kho", onError);
}
