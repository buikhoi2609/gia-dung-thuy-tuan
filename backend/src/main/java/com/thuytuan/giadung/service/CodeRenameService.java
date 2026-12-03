package com.thuytuan.giadung.service;

import com.thuytuan.giadung.util.ProductStatus;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class CodeRenameService {
    private final JdbcTemplate jdbc;

    public CodeRenameService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static String normalized(String name) {
        return name.replace("_", "").toLowerCase(Locale.ROOT);
    }

    private static String quoted(String identifier) {
        return "[" + identifier.replace("]", "]]") + "]";
    }

    /**
     * Hibernate's Spring naming strategy may create san_pham/ma_sp, whereas a
     * manually created SQL Server database may contain SanPham/MaSP. Resolve
     * actual schema, table and columns before using raw SQL.
     */
    private SqlTable resolve(String logicalTable) {
        List<Map<String, Object>> metadata = jdbc.queryForList(
            "SELECT TABLE_SCHEMA, TABLE_NAME, COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS");
        List<Map<String, Object>> matches = metadata.stream()
            .filter(row -> normalized(String.valueOf(row.get("TABLE_NAME")))
                .equals(normalized(logicalTable)))
            .toList();
        if (matches.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Không tìm thấy bảng " + logicalTable + " trong database đang kết nối. "
                    + "Kiểm tra DATABASE_URL và tên schema trong SQL Server.");
        }
        String schema = String.valueOf(matches.get(0).get("TABLE_SCHEMA"));
        String tableName = String.valueOf(matches.get(0).get("TABLE_NAME"));
        if (matches.stream().anyMatch(row ->
            !schema.equals(String.valueOf(row.get("TABLE_SCHEMA")))
                || !tableName.equals(String.valueOf(row.get("TABLE_NAME"))))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Tìm thấy nhiều bảng trùng tên " + logicalTable + " ở các schema khác nhau.");
        }
        return new SqlTable(schema, tableName, matches);
    }

    private record SqlTable(String schema, String name, List<Map<String, Object>> rows) {
        String tableSql() {
            return quoted(schema) + "." + quoted(name);
        }

        String column(String logicalName) {
            return rows.stream()
                .map(row -> String.valueOf(row.get("COLUMN_NAME")))
                .filter(columnName -> normalized(columnName).equals(normalized(logicalName)))
                .findFirst().map(CodeRenameService::quoted)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bảng " + tableSql() + " thiếu cột " + logicalName));
        }
    }

    @Transactional
    public String renameCustomer(String oldId, String newId) {
        return rename("KhachHang", "MaKH", "HoTen,SoDienThoai,Email,DiaChi", oldId, newId,
            new String[][]{{"DonHang", "MaKH"}});
    }

    @Transactional
    public String renameSupplier(String oldId, String newId) {
        return rename("NhaCungCap", "MaNCC", "TenNCC,SoDienThoai,Email,DiaChi,TrangThai", oldId, newId,
            new String[][]{{"SanPham", "MaNCC"}});
    }

    @Transactional
    public String renameCategory(String oldId, String newId) {
        return rename("DanhMuc", "MaDM", "TenDM,MoTa", oldId, newId,
            new String[][]{{"SanPham", "MaDM"}});
    }

    @Transactional
    public String renameProduct(String oldId, String newId) {
        return rename("SanPham", "MaSP",
            "TenSP,MaDM,MaNCC,DonViTinh,GiaNhap,GiaBan,SoLuongTon,HinhAnh,TrangThai", oldId, newId,
            new String[][]{{"ChiTietDonHang", "MaSP"}, {"KhoSo", "MaSP"}});
    }

    /**
     * Physically delete unreferenced products in SQL Server. Preserve historical
     * invoices and stock records for referenced products by archiving them.
     * Return the actual operation for accurate UI feedback.
     */
    @Transactional
    public String deleteProductInDatabase(String code) {
        if (code == null || code.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã sản phẩm không hợp lệ");

        SqlTable product = resolve("SanPham");
        String key = product.column("MaSP");
        String table = product.tableSql();
        Integer found = jdbc.queryForObject(
            "SELECT COUNT(*) FROM " + table + " WHERE " + key + " = ?",
            Integer.class, code);
        if (!Integer.valueOf(1).equals(found))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Không tìm thấy sản phẩm: " + code);

        SqlTable orderLines = resolve("ChiTietDonHang");
        SqlTable orderTable = resolve("DonHang");
        // Do not delete a product used by an unfinished order. Archived
        // products can only be removed from the active catalogue after all
        // associated orders have reached Hoàn tất.
        Integer pending = jdbc.queryForObject(
            "SELECT COUNT(*) FROM " + orderLines.tableSql() + " AS c"
                + " JOIN " + orderTable.tableSql() + " AS d ON c."
                + orderLines.column("MaDH") + " = d." + orderTable.column("MaDH")
                + " WHERE c." + orderLines.column("MaSP") + " = ? AND (d."
                + orderTable.column("TrangThai") + " IS NULL OR d."
                + orderTable.column("TrangThai") + " <> ?)",
            Integer.class, code, "Hoàn tất");
        if (pending == null || pending > 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Sản phẩm đang thuộc đơn hàng chưa hoàn tất. Chỉ được xóa khi tất cả đơn liên quan đã hoàn tất.");

        SqlTable stockHistory = resolve("KhoSo");
        Integer orderCount = jdbc.queryForObject(
            "SELECT COUNT(*) FROM " + orderLines.tableSql()
                + " WHERE " + orderLines.column("MaSP") + " = ?",
            Integer.class, code);
        Integer historyCount = jdbc.queryForObject(
            "SELECT COUNT(*) FROM " + stockHistory.tableSql()
                + " WHERE " + stockHistory.column("MaSP") + " = ?",
            Integer.class, code);

        // No references: hard-delete regardless of remaining stock.
        if (Integer.valueOf(0).equals(orderCount) && Integer.valueOf(0).equals(historyCount)) {
            int deleted = jdbc.update("DELETE FROM " + table + " WHERE " + key + " = ?", code);
            if (deleted != 1)
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xác nhận xóa sản phẩm trong SQL Server");
            Integer remaining = jdbc.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE " + key + " = ?",
                Integer.class, code);
            if (!Integer.valueOf(0).equals(remaining))
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Sản phẩm vẫn còn trong SQL Server; giao dịch xóa sẽ được hoàn tác");
            return "deleted";
        }

        // Historical records require the referenced product key to remain.
        // Keep order and warehouse history, but remove current stock.
        String archivedCode = archiveAndReleaseProductCode(code);
        int zeroed = jdbc.update("UPDATE " + table + " SET " + product.column("SoLuongTon")
            + " = 0 WHERE " + key + " = ?", archivedCode);
        if (zeroed != 1)
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Không xóa được tồn kho của sản phẩm lưu trữ; giao dịch sẽ được hoàn tác");
        Integer remainingStock = jdbc.queryForObject(
            "SELECT " + product.column("SoLuongTon") + " FROM " + table
                + " WHERE " + key + " = ?", Integer.class, archivedCode);
        if (!Integer.valueOf(0).equals(remainingStock))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Tồn kho vẫn còn trong SQL Server; giao dịch sẽ được hoàn tác");
        return "archived";
    }

    /**
     * Delete the product from the active catalogue and release its public code
     * immediately. Preserve order details and warehouse history by moving
     * their foreign keys to a deleted archival record in one transaction.
     *
     * Use JDBC consistently instead of mixing JPA changes with an immediate
     * JDBC primary-key rename (which could otherwise flush a stale entity).
     */
    @Transactional
    public String archiveAndReleaseProductCode(String code) {
        if (code == null || code.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã sản phẩm không hợp lệ");

        SqlTable product = resolve("SanPham");
        String table = product.tableSql();
        String key = product.column("MaSP");
        String status = product.column("TrangThai");

        // The DELETE action must work for both active products and products
        // already soft-deleted by earlier versions. Do not run the duplicate
        // active-code validation intended for CREATE: it wrongly rejected DELETE.
        int affected = jdbc.update("UPDATE " + table + " SET " + status
            + " = ? WHERE " + key + " = ?", "Đã xóa", code);
        if (affected == 0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Không tìm thấy sản phẩm: " + code);

        String archiveId;
        do {
            archiveId = "DEL" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 16).toUpperCase(Locale.ROOT);
        } while (jdbc.queryForObject(
            "SELECT COUNT(*) FROM " + table + " WHERE " + key + " = ?",
            Integer.class, archiveId) > 0);

        // Rename the already-deleted row and re-point order and stock history.
        // This operation is part of the same transaction as the status update.
        renameProduct(code, archiveId);

        // Never acknowledge deletion unless SQL Server confirms that the old
        // product key is free and the archived record was retained.
        Integer oldCount = jdbc.queryForObject(
            "SELECT COUNT(*) FROM " + table + " WHERE " + key + " = ?",
            Integer.class, code);
        Integer archivedCount = jdbc.queryForObject(
            "SELECT COUNT(*) FROM " + table + " WHERE " + key + " = ?",
            Integer.class, archiveId);
        if (!Integer.valueOf(0).equals(oldCount)
            || !Integer.valueOf(1).equals(archivedCount)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Xóa sản phẩm chưa được xác nhận trong SQL Server; dữ liệu đã được hoàn tác.");
        }
        return archiveId;
    }

    /**
     * Keep the old deleted product and its order/stock references under a
     * private archive ID so the original code can be reused safely.
     * The caller's transaction includes the new product INSERT.
     */
    @Transactional
    public void freeDeletedProductCode(String code) {
        SqlTable product = resolve("SanPham");
        String key = product.column("MaSP");
        String status = product.column("TrangThai");
        var statuses = jdbc.query("SELECT " + status + " FROM " + product.tableSql()
                + " WHERE " + key + " = ?",
            (rs, index) -> rs.getString(1), code);
        if (statuses.isEmpty()) return;
        if (!ProductStatus.isDeleted(statuses.get(0)))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Mã sản phẩm đang được sử dụng: " + code);

        String archivedCode;
        do {
            archivedCode = "DEL" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 16).toUpperCase(Locale.ROOT);
        } while (jdbc.queryForObject(
            "SELECT COUNT(*) FROM " + product.tableSql() + " WHERE " + key + " = ?",
            Integer.class, archivedCode) > 0);
        renameProduct(code, archivedCode);
    }

    private String rename(String table, String key, String otherColumns, String oldId,
                          String requested, String[][] children) {
        String target = requested == null ? oldId : requested.trim();
        if (target == null || target.isBlank() || target.length() > 20)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Mã phải có từ 1 đến 20 ký tự");
        if (oldId.equals(target)) return oldId;

        SqlTable parent = resolve(table);
        String keySql = parent.column(key);
        if (jdbc.queryForObject("SELECT COUNT(*) FROM " + parent.tableSql()
                + " WHERE " + keySql + " = ?",
            Integer.class, target) > 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Mã mới đã tồn tại: " + target);

        StringBuilder cols = new StringBuilder();
        for (String col : otherColumns.split(",")) {
            cols.append(",").append(parent.column(col));
        }
        int inserted = jdbc.update("INSERT INTO " + parent.tableSql()
            + " (" + keySql + cols + ") SELECT ?" + cols
            + " FROM " + parent.tableSql() + " WHERE " + keySql + " = ?", target, oldId);
        if (inserted != 1)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Không tìm thấy mã: " + oldId);

        for (String[] child : children) {
            SqlTable childTable = resolve(child[0]);
            String foreignKey = childTable.column(child[1]);
            jdbc.update("UPDATE " + childTable.tableSql() + " SET " + foreignKey
                + " = ? WHERE " + foreignKey + " = ?", target, oldId);
        }
        jdbc.update("DELETE FROM " + parent.tableSql()
            + " WHERE " + keySql + " = ?", oldId);
        return target;
    }
}
