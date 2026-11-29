
export const $ = id =>
    document.getElementById(id);

export const V = id =>
    $(id)?.value.trim() || "";

export const oT = order =>
    (order.chiTiet || []).reduce(
        (sum, item) =>
            sum + item.soLuong * item.donGia,
        0
    );

export const khN = order =>
    order.khachHang?.hoTen || "";

export const nvN = order =>
    order.nhanVien?.maNV || "";

export const supplierCode = product =>
    product?.maNCC?.trim() || product?.nhaCungCap?.maNCC?.trim() || "";
