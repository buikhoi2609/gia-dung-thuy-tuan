import test from "node:test";
import assert from "node:assert/strict";
import { visibleProduct, visibleStockRow, isDeletedProductStatus, markProductDeleted, clearProductDeleted, isRemovedCode } from "../js/utils/product-visibility.js";

test("archive product IDs are hidden regardless of returned status", () => {
    for (const id of ["DEL334277CA539D46B6", "DELE7740FF28A0641E1", "DELEB941AE902684ED8"]) {
        assert.equal(isRemovedCode(id), true);
        assert.equal(visibleProduct({maSP:id, trangThai:"Đang kinh doanh"}), false);
        assert.equal(visibleStockRow({maSP:id, ton:12}), false);
    }
    assert.equal(isRemovedCode("DELIVERY1"), false);
    assert.equal(visibleProduct({maSP:"SP900", trangThai:"Đang kinh doanh"}), true);
});

test("archived demo rows stay hidden but reused active IDs appear", () => {
    const products = [
        { maSP: "FD02", tenSP: "Máy giặt", trangThai: "Đang kinh doanh" },
        { maSP: "SP001", tenSP: "Nồi cơm điện Sharp 1.8L", trangThai: "Đã xóa" },
        { maSP: "SP003", tenSP: "Quạt điện Senko 65W", trangThai: "Đã xóa" }
    ];
    assert.deepEqual(products.filter(visibleProduct).map(p => p.maSP), ["FD02"]);
    assert.deepEqual(products.map(p => ({...p, trangThai: "Đang kinh doanh"}))
        .filter(visibleProduct).map(p => p.maSP), ["FD02", "SP001", "SP003"]);
});

test("inventory and ledger show products stored with reused SP001 and SP003 codes", () => {
    const rows = [
        { maSP: "FD02", tenSP: "Máy giặt", ton: 6 },
        { maSP: "SP001", tenSP: "Nồi cơm điện Sharp 1.8L", ton: 24 },
        { maSP: "SP003", tenSP: "Quạt điện Senko 65W", ton: 40 }
    ];
    assert.deepEqual(rows.filter(visibleStockRow).map(row => row.maSP), ["FD02", "SP001", "SP003"]);
    const entries = [
        { maSP: "SP001", loai: "ban", soLuong: 1 },
        { maSP: "SP003", loai: "ban", soLuong: 1 },
        { maSP: "FD02", loai: "nhap", soLuong: 1 }
    ];
    assert.deepEqual(entries.filter(visibleStockRow).map(row => row.maSP), ["SP001", "SP003", "FD02"]);
});

test("other retired products are hidden, but unrelated products remain available", () => {
    assert.equal(visibleProduct({maSP:"AB12", trangThai:" Đã xóa "}), false);
    assert.equal(visibleProduct({maSP:"AB12", trangThai:"Đang kinh doanh"}), true);
    assert.equal(visibleStockRow({maSP:"AB12", trangThai:"Đã xóa"}), false);
    assert.equal(visibleStockRow({maSP:"AB12"}), true);
});

test("removed status handles trailing whitespace, BOM and decomposed Vietnamese accents", () => {
    assert.equal(isDeletedProductStatus("Đã xóa "), true);
    assert.equal(isDeletedProductStatus(" Đã xóa\uFEFF"), true);
    assert.equal(isDeletedProductStatus("Đa\u0303 xo\u0301a"), true);
    assert.equal(visibleProduct({ maSP: "FD02", trangThai: "Đã xóa  " }), false);
    assert.equal(visibleProduct({ maSP: "SP369", trangThai: "Đã xóa" }), false);
    assert.equal(visibleStockRow({ maSP: "SP369", trangThai: "Đã xóa" }), false);
});

test("current browser entrypoint refreshes the data module and its visibility dependency", async () => {
    const { readFile } = await import("node:fs/promises");
    const main = await readFile(new URL("../js/main.js", import.meta.url), "utf8");
    const data = await readFile(new URL("../js/modules/data.js", import.meta.url), "utf8");
    const html = await readFile(new URL("../index.html", import.meta.url), "utf8");
    assert.match(html, /js\/main\.js\?v=20261203-delete-stock-keep-ledger/);
    assert.match(main, /modules\/data\.js\?v=20261203-delete-stock-keep-ledger/);
    assert.match(data, /product-visibility\.js\?v=20261203-delete-stock-keep-ledger/);
});

test("browser deletion marker never hides an active product returned by SQL Server", () => {
    const code = "SP001";
    const row = {maSP:code, trangThai:"Đang kinh doanh"};
    markProductDeleted(code);
    assert.equal(visibleProduct(row), true);
    assert.equal(visibleStockRow({maSP:code, ton:5}), true);
    clearProductDeleted(code);
    assert.equal(visibleProduct(row), true);
    assert.equal(visibleProduct({...row, trangThai:"Đã xóa"}), false);
});

test("delete flow and inventory edit use shared module and combined backend endpoint", async () => {
    const { readFile } = await import("node:fs/promises");
    const crud = await readFile(new URL("../js/modules/crud.js", import.meta.url), "utf8");
    const data = await readFile(new URL("../js/modules/data.js", import.meta.url), "utf8");
    assert.match(crud, /product-visibility\.js\?v=20261203-delete-stock-keep-ledger/);
    assert.match(data, /product-visibility\.js\?v=20261203-delete-stock-keep-ledger/);
    assert.match(crud, /markProductDeleted\(row\.maSP\)/);
    assert.match(crud, /maMoi/);
    assert.match(crud, /\/ton-kho", "PATCH"/);
});

test("delete success toast waits for product, inventory and dashboard refresh", async () => {
    const { readFile } = await import("node:fs/promises");
    const crud = await readFile(new URL("../js/modules/crud.js", import.meta.url), "utf8");
    const data = await readFile(new URL("../js/modules/data.js", import.meta.url), "utf8");
    assert.match(crud, /await reload\(\);\s*toast\(typeof message === "function" \? message\(saveResult\) : message\)/);
    assert.match(data, /bSP:\s*\(\)\s*=>\s*Promise\.all\(\[loadSP\(\), loadKho\(\), dashboard\(year\)\]\)/);
    assert.match(data, /bKho:\s*\(\)\s*=>\s*Promise\.all\(\[loadKho\(\), loadSP\(\), dashboard\(year\)\]\)/);
});

test("delete response shows real SQL result and refreshes before feedback", async () => {
    const {readFile} = await import("node:fs/promises");
    const crud = await readFile(new URL("../js/modules/crud.js", import.meta.url), "utf8");
    assert.match(crud, /result\?\.mode === "deleted"/);
    assert.match(crud, /await reload\(\);\s*toast\(typeof message === "function" \? message\(saveResult\) : message\)/);
    assert.match(crud, /return result;/);
});

test("order deletion warns about archived revenue and prevents early product deletion", async () => {
    const {readFile} = await import("node:fs/promises");
    const crud = await readFile(new URL("../js/modules/crud.js", import.meta.url), "utf8");
    assert.match(crud, /Doanh thu đã hoàn tất sẽ được giữ lại/);
    assert.match(crud, /Sản phẩm thuộc đơn chưa hoàn tất sẽ không được xóa/);
});

test("create-order form offers only in-stock products and limits ordered quantity", async () => {
    const { readFile } = await import("node:fs/promises");
    const crud = await readFile(new URL("../js/modules/crud.js", import.meta.url), "utf8");
    assert.match(crud, /availableProducts = products\.filter\(p => Number\(p\.soLuongTon\) >= 1\)/);
    assert.match(crud, /quantity\.max = selected \? String\(selected\.soLuongTon\) : "1"/);
    assert.match(crud, /item\.soLuong > Number\(selected\.soLuongTon\)/);
});

test("customer row actions have no delete button but keep edit", async () => {
    const {readFile} = await import("node:fs/promises");
    const crud = await readFile(new URL("../js/modules/crud.js", import.meta.url), "utf8");
    const actions = crud.slice(crud.indexOf("export function rowActions("), crud.indexOf("export function bindMutations("));
    assert.match(actions, /button\(cell, id === "bDH" \? "Đổi trạng thái" : "Sửa"/);
    assert.match(actions, /if \(id === "bKH"\) return;/);
    assert.ok(actions.indexOf('if (id === "bKH") return;') < actions.indexOf('button(cell, "Xóa"'));
});

test("product and inventory load independently and a failed ledger cannot blank stock", async () => {
    const { readFile } = await import("node:fs/promises");
    const data = await readFile(new URL("../js/modules/data.js", import.meta.url), "utf8");
    const stockLoader = data.slice(data.indexOf("async function loadKho()"), data.indexOf("async function dashboard("));
    assert.ok(stockLoader.indexOf('api("/api/kho/ton-kho")') < stockLoader.indexOf('api("/api/kho/so")'));
    assert.ok(stockLoader.indexOf("inventoryBody.replaceChildren()") < stockLoader.indexOf('api("/api/kho/so")'));
    assert.match(data, /const requests = \[loadSP\(\), loadCategories\(\)/);
});

test("new product form receives an auto-generated SP plus six-digit code", async () => {
    const { readFile } = await import("node:fs/promises");
    const crud = await readFile(new URL("../js/modules/crud.js", import.meta.url), "utf8");
    assert.match(crud, /Mã sản phẩm \(SP \+ 6 số, tự động khi lưu\)/);
    assert.match(crud, /Tự động tạo SP######/);
    assert.match(crud, /readOnly: true/);
});

test("stock is deleted but archived import export ledger stays visible and read-only", async () => {
    const {readFile} = await import("node:fs/promises");
    const data = await readFile(new URL("../js/modules/data.js", import.meta.url), "utf8");
    const kho = data.slice(data.indexOf("async function loadKho()"), data.indexOf("async function dashboard("));
    assert.match(kho, /const inventory = stockRows\.filter\(visibleStockRow\)/);
    assert.match(kho, /const entries = ledgerRows;/);
    assert.match(kho, /entry\.daLuuTru \? " \(đã xóa\)" : ""/);
    assert.match(kho, /!readOnly && !entry\.daLuuTru/);
});
