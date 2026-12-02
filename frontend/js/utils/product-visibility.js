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

export function isRemovedCode(value) {
    const code = String(value ?? "").trim().toUpperCase();
    return removedDemoCodes.has(code) || /^DEL[0-9A-F]{16}$/.test(code);
}


// Hide a successfully deleted product in the current browser tab even if a
// concurrently running list request returns a snapshot taken before deletion.
const deletedInSession = new Set();
const sessionKey = "giadung_deleted_products";
try {
    for (const id of JSON.parse(globalThis.sessionStorage?.getItem(sessionKey) || "[]")) {
        if (typeof id === "string") deletedInSession.add(id);
    }
} catch {
    // Session storage may be restricted; in-memory filtering still works.
}
export function markProductDeleted(id) {
    const key = String(id ?? "").trim().toUpperCase();
    if (!key) return;
    deletedInSession.add(key);
    try { globalThis.sessionStorage?.setItem(sessionKey, JSON.stringify([...deletedInSession])); }
    catch { /* storage unavailable */ }
}
export function clearProductDeleted(id) {
    deletedInSession.delete(String(id ?? "").trim().toUpperCase());
    try { globalThis.sessionStorage?.setItem(sessionKey, JSON.stringify([...deletedInSession])); }
    catch { /* storage unavailable */ }
}

export function visibleProduct(product) {
    return Boolean(product) && !isRemovedCode(product.maSP) && !deletedInSession.has(String(product.maSP ?? '').trim().toUpperCase())
        && !isDeletedProductStatus(product.trangThai);
}

export function visibleStockRow(row) {
    return Boolean(row) && !isRemovedCode(row.maSP) && !deletedInSession.has(String(row.maSP ?? '').trim().toUpperCase())
        && !isDeletedProductStatus(row.trangThai);
}
