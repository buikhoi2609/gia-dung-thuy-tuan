import test from "node:test";
import assert from "node:assert/strict";
import { inventoryTypeLabel } from "../js/utils/inventory-labels.js";

test("warehouse ledger renders Vietnamese type labels", () => {
    assert.equal(inventoryTypeLabel("nhap"), "Nhập");
    assert.equal(inventoryTypeLabel("xuat"), "Xuất");
    assert.equal(inventoryTypeLabel("ban"), "Bán hàng");
});

test("inventory type label tolerates whitespace and legacy codes", () => {
    assert.equal(inventoryTypeLabel(" NHAP "), "Nhập");
    assert.equal(inventoryTypeLabel("xuat "), "Xuất");
    assert.equal(inventoryTypeLabel("ban "), "Bán hàng");
    assert.equal(inventoryTypeLabel("khac"), "khac");
    assert.equal(inventoryTypeLabel(null), "");
});
