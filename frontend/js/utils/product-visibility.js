// The demo products SP001 (rice cooker) and SP003 (fan) were explicitly removed
// from the store. Keep their database rows for order and inventory history,
// but never present them as live products, even against an older backend API.
const removedDemoCodes = new Set(["SP001", "SP003"]);

function isRemovedCode(value) {
    return removedDemoCodes.has(String(value ?? "").trim().toUpperCase());
}

export function visibleProduct(product) {
    if (!product) return false;
    return !isRemovedCode(product.maSP)
        && String(product.trangThai ?? "").trim().toLocaleLowerCase("vi") !== "đã xóa";
}

export function visibleStockRow(row) {
    if (!row) return false;
    return !isRemovedCode(row.maSP)
        && String(row.trangThai ?? "").trim().toLocaleLowerCase("vi") !== "đã xóa";
}
