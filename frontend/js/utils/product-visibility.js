// Only actual archived products should be hidden. Codes SP001/SP003 may be
// legitimately reused; never blacklist customer-created product IDs.
export function isDeletedProductStatus(value) {
    const normalized = String(value ?? "")
        .normalize("NFC")
        .replace(/[\u200B-\u200D\uFEFF]/g, "")
        .trim()
        .toLocaleLowerCase("vi");
    return normalized === "đã xóa";
}

export function isRemovedCode(value) {
    return /^DEL[0-9A-F]{16}$/i.test(String(value ?? "").trim());
}

// Kept for compatibility with CRUD imports. Never cache deletions in the
// browser: SQL Server is the authority, and a reused code must reappear.
export function markProductDeleted(_id) {}
export function clearProductDeleted(_id) {}

export function visibleProduct(product) {
    return Boolean(product) && !isRemovedCode(product.maSP)
        && !isDeletedProductStatus(product.trangThai);
}

export function visibleStockRow(row) {
    return Boolean(row) && !isRemovedCode(row.maSP)
        && !isDeletedProductStatus(row.trangThai);
}
