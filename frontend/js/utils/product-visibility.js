// SP001 and SP003 are retired demo items. Retain their historical database rows.
const removedDemoCodes = new Set(["SP001", "SP003"]);

export function isDeletedProductStatus(value) {
    // SQL Server and old API versions may return padded or decomposed Unicode text.
    const normalized = String(value ?? "")
        .normalize("NFC")
        .replace(/[\u200B-\u200D\uFEFF]/g, "")
        .trim()
        .toLocaleLowerCase("vi");
    return normalized === "đã xóa";
}

function isRemovedCode(value) {
    return removedDemoCodes.has(String(value ?? "").trim().toUpperCase());
}

export function visibleProduct(product) {
    return Boolean(product) && !isRemovedCode(product.maSP)
        && !isDeletedProductStatus(product.trangThai);
}

export function visibleStockRow(row) {
    return Boolean(row) && !isRemovedCode(row.maSP)
        && !isDeletedProductStatus(row.trangThai);
}
