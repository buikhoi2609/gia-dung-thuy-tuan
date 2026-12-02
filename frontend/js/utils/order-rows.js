/**
 * Only actual orders belong in the order table. Customer records are kept
 * separately in the database and remain available in the create-order picker.
 * This avoids showing "Chưa có đơn" after an order has been deleted.
 */
export function rowsForOrders(orders, customers) {
    const byId = new Map(customers.map(customer => [customer.maKH, customer]));
    return orders.map(order => ({
        order,
        customer: byId.get(order.khachHang?.maKH) ?? order.khachHang ?? null
    }));
}
