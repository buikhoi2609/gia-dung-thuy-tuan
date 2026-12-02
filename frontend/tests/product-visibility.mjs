import test from "node:test";
import assert from "node:assert/strict";
import { visibleProduct, visibleStockRow } from "../js/utils/product-visibility.js";

test("removed demo products are not displayed even when the API still returns them", () => {
    const products = [
        { maSP: "FD02", tenSP: "Máy giặt", trangThai: "Đang kinh doanh" },
        { maSP: "SP001", tenSP: "Nồi cơm điện Sharp 1.8L", trangThai: "Đã xóa" },
        { maSP: "SP003", tenSP: "Quạt điện Senko 65W", trangThai: "Đã xóa" }
    ];
    assert.deepEqual(products.filter(visibleProduct).map(p => p.maSP), ["FD02"]);
    assert.deepEqual(products.map(p => ({...p, trangThai: "Đang kinh doanh"}))
        .filter(visibleProduct).map(p => p.maSP), ["FD02"]);
});

test("stock and stock transaction lists suppress SP001 and SP003", () => {
    const rows = [
        { maSP: "FD02", tenSP: "Máy giặt", ton: 6 },
        { maSP: "SP001", tenSP: "Nồi cơm điện Sharp 1.8L", ton: 24 },
        { maSP: "SP003", tenSP: "Quạt điện Senko 65W", ton: 40 }
    ];
    assert.deepEqual(rows.filter(visibleStockRow).map(row => row.maSP), ["FD02"]);
    const entries = [
        { maSP: "SP001", loai: "ban", soLuong: 1 },
        { maSP: "SP003", loai: "ban", soLuong: 1 },
        { maSP: "FD02", loai: "nhap", soLuong: 1 }
    ];
    assert.deepEqual(entries.filter(visibleStockRow).map(row => row.maSP), ["FD02"]);
});

test("other retired products are hidden, but unrelated products remain available", () => {
    assert.equal(visibleProduct({maSP:"AB12", trangThai:" Đã xóa "}), false);
    assert.equal(visibleProduct({maSP:"AB12", trangThai:"Đang kinh doanh"}), true);
    assert.equal(visibleStockRow({maSP:"AB12", trangThai:"Đã xóa"}), false);
    assert.equal(visibleStockRow({maSP:"AB12"}), true);
});
