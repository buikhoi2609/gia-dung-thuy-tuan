# Cửa hàng đồ gia dụng An Khang — 3 phần riêng biệt

| Thư mục | Nội dung | Công nghệ |
|---|---|---|
| `backend/` | REST API: auth token, sản phẩm, danh mục, NCC, khách hàng, nhân viên, đơn hàng, kho, thống kê | Java 17, Spring Boot 3.2, Spring Data JPA, SQL Server |
| `frontend/` | Giao diện gọi API (`index.html` + `styles.css` + `app.js`) | HTML, CSS, JS thuần (không cần build) |
| `database/` | Script tạo DB + dữ liệu mẫu (`database.sql`) | Microsoft SQL Server |

## Chạy nhanh (3 bước)
1. **database**: mở `database/database.sql` trong SSMS/sqlcmd và Execute → tạo DB `QuanLyCuaHangGiaDung`.
2. **backend**: `cd backend` → sửa user/pass SQL Server trong `src/main/resources/application.properties` → `mvn spring-boot:run` (API ở `http://localhost:8080`).
3. **frontend**: mở `frontend/index.html` bằng trình duyệt (nhấp đúp, hoặc Live Server) → đăng nhập `admin / 123456`.

Token đăng nhập lưu ở `localStorage`, gửi kèm header `X-Auth-Token` cho mọi API (trừ login/register).

## API chính
- `POST /api/auth/register | /login | /logout`, `GET /me`, `GET /users` (Quản lý)
- `GET/POST /api/san-pham`, `PUT/DELETE /api/san-pham/{id}` (+ lọc `?q=&maDM=`)
- `GET/POST/PUT/DELETE /api/danh-muc`, `/api/nha-cung-cap`, `/api/khach-hang` (+ `/{id}/don-hang` lịch sử)
- `GET/POST/PUT /api/nhan-vien` (chỉ Quản lý)
- `GET/POST /api/don-hang`, `PATCH /api/don-hang/{id}` `{trangThai}` (Mới→Đã xác nhận trừ kho→Hoàn tất; Hủy hoàn kho)
- `GET /api/kho/ton-kho`, `POST /api/kho/nhap`, `GET /api/kho/so`
- `GET /api/thong-ke/tong-quan | /doanh-thu-ngay?nam=&thang= | /doanh-thu-thang?nam= | /ban-chay?top=`

## Bản xem thử trên GitHub Pages

Bản xem thử mở giao diện với dữ liệu mẫu, không yêu cầu đăng nhập, Java hoặc SQL Server. Khách có thể xem tổng quan, lọc sản phẩm, xem đơn hàng mẫu, tồn kho và báo cáo. Các thao tác ghi dữ liệu chỉ có trong phiên bản chạy cùng backend.

Để xuất bản lần đầu, chủ repository vào **Settings → Pages → Deploy from a branch**, chọn nhánh **master** và thư mục **/ (root)**, rồi bấm **Save**. Khi GitHub báo triển khai thành công, mở liên kết **Visit site** trong trang Pages. Trang gốc tự mở bản xem thử. Để chạy ứng dụng với backend, mở `frontend/index.html` qua máy chủ HTTP như Live Server và dùng URL không có tham số `demo=1`.
