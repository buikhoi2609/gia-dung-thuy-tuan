const labels = Object.freeze({
    nhap: "Nhập",
    xuat: "Xuất",
    ban: "Bán hàng"
});

/** Convert stored ledger operation codes to Vietnamese labels for display. */
export function inventoryTypeLabel(value) {
    const normalized = String(value ?? "").trim().toLowerCase();
    return labels[normalized] ?? (value == null ? "" : String(value));
}
