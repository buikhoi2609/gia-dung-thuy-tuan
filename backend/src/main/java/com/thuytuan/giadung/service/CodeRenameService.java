package com.thuytuan.giadung.service;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CodeRenameService {
    private final JdbcTemplate jdbc;
    public CodeRenameService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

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

    private String rename(String table, String key, String otherColumns, String oldId,
                          String requested, String[][] children) {
        String target = requested == null ? oldId : requested.trim();
        if (target.isBlank() || target.length() > 20)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã phải có từ 1 đến 20 ký tự");
        if (oldId.equals(target)) return oldId;
        String qTable = "[" + table + "]";
        String qKey = "[" + key + "]";
        if (jdbc.queryForObject("SELECT COUNT(*) FROM " + qTable + " WHERE " + qKey + " = ?",
                Integer.class, target) > 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã mới đã tồn tại: " + target);
        String[] cols = otherColumns.split(",");
        StringBuilder names = new StringBuilder();
        for (String col : cols) names.append(",[").append(col).append("]");
        int inserted = jdbc.update("INSERT INTO " + qTable + " (" + qKey + names + ") SELECT ?"
            + names + " FROM " + qTable + " WHERE " + qKey + " = ?", target, oldId);
        if (inserted != 1)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy mã: " + oldId);
        for (String[] child : children) {
            jdbc.update("UPDATE [" + child[0] + "] SET [" + child[1] + "] = ? WHERE ["
                + child[1] + "] = ?", target, oldId);
        }
        jdbc.update("DELETE FROM " + qTable + " WHERE " + qKey + " = ?", oldId);
        return target;
    }
}
