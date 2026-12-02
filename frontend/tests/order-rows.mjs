import test from "node:test";
import assert from "node:assert/strict";
import { rowsForOrders } from "../js/utils/order-rows.js";

test("deleting an order removes both order and customer details from its table row", () => {
    const customer = { maKH: "KH01", hoTen: "Trần Văn Minh" };
    const order = { maDH: "DH01", khachHang: { maKH: "KH01" } };
    assert.deepEqual(rowsForOrders([order], [customer]), [{ order, customer }]);
    // The customer is deliberately retained in SQL and available in the
    // separate customer list even after the order is removed.
    assert.deepEqual(rowsForOrders([], [customer]), []);
    assert.equal(customer.hoTen, "Trần Văn Minh");
});

test("customer shared across multiple orders remains available on the other order", () => {
    const customer = { maKH: "KH02", hoTen: "Khách chung" };
    const first = { maDH: "DH01", khachHang: customer };
    const second = { maDH: "DH02", khachHang: customer };
    assert.equal(rowsForOrders([first, second], [customer]).length, 2);
    assert.deepEqual(rowsForOrders([second], [customer]), [{order: second, customer}]);
});

test("customer created independently is not shown as a phantom order", () => {
    assert.deepEqual(rowsForOrders([], [{maKH:"KH03", hoTen:"Chưa mua hàng"}]), []);
    const guestOrder = {maDH:"DH03"};
    assert.deepEqual(rowsForOrders([guestOrder], []), [{order:guestOrder, customer:null}]);
});
