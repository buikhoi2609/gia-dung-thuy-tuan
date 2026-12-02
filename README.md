# Cửa hàng đồ gia dụng Thuỷ Tuấn — 3 phần riêng biệt

| Thư mục | Nội dung | Công nghệ |
|---|---|---|
| `backend/` | REST API: auth token, sản phẩm, danh mục, NCC, khách hàng, nhân viên, đơn hàng, kho, thống kê | Java 17, Spring Boot 3.2, Spring Data JPA, SQL Server |
| `frontend/` | Giao diện quản lý, được Maven đóng gói cùng backend | HTML, CSS, JS thuần |
| `database/` | Script tạo database nếu chưa tồn tại | Microsoft SQL Server |

## Chạy nhanh (3 bước)
1. Mở `database/database.sql` bằng SSMS hoặc sqlcmd và chạy trên SQL Server bằng tài khoản có quyền tạo database. Script tạo `QuanLyCuaHangDB` nếu chưa có. Hibernate tạo bảng và Spring Boot nạp dữ liệu mẫu khi chạy cục bộ với database trống.
2. Đặt `DATABASE_USERNAME` và `DATABASE_PASSWORD` cho tài khoản SQL Server có quyền tạo và cập nhật bảng trong database. Nếu máy chủ, cổng hoặc tên database khác cấu hình mặc định, đặt thêm `DATABASE_URL`. Từ thư mục gốc, chạy `mvn -f backend/pom.xml spring-boot:run` với JDK 17 trở lên.
3. Mở `http://localhost:8080/`. Với database mẫu mới, đăng nhập bằng `admin / 123456`.

### Chạy thử bằng Docker Compose

Đặt `DATABASE_PASSWORD` trong môi trường chạy Compose. Đây là mật khẩu `sa` của SQL Server trong container và phải đáp ứng chính sách độ phức tạp của SQL Server. Từ thư mục gốc, chạy `docker compose up --build`. Compose chờ SQL Server sẵn sàng, tạo database rồi khởi động backend. Mở `http://localhost:8080/` trên máy đang chạy Docker. Cấu hình này dùng tài khoản và dữ liệu mẫu để chạy thử cục bộ.

### Kiểm thử

- Backend dùng `mvn -f backend/pom.xml clean test`.
- Kiểm thử giao diện nhân viên cần Playwright và Chromium. Với một database mẫu dành riêng cho kiểm thử, chạy backend trên cổng `8765` (đặt `SERVER_PORT=8765` khi chạy Maven), rồi chạy `node frontend/tests/employee-management.cjs`.

Token đăng nhập lưu ở `localStorage`, gửi kèm header `X-Auth-Token` cho mọi API (trừ login/register).

## API chính
- `POST /api/auth/register | /login | /logout`, `GET /me`, `GET /users` (Quản lý)
- `GET/POST /api/san-pham`, `PUT/DELETE /api/san-pham/{id}` (+ lọc `?q=&maDM=`)
- `GET/POST/PUT/DELETE /api/danh-muc`, `/api/nha-cung-cap`, `/api/khach-hang` (+ `/{id}/don-hang` lịch sử)
- `GET/POST/PUT /api/nhan-vien` (chỉ Quản lý)
- `GET/POST /api/don-hang`, `PATCH /api/don-hang/{id}` `{trangThai}` (Mới→Đã xác nhận trừ kho→Hoàn tất; Hủy hoàn kho)
- `GET /api/kho/ton-kho`, `POST /api/kho/nhap`, `GET /api/kho/so`
- `GET /api/thong-ke/tong-quan | /doanh-thu-ngay?nam=&thang= | /doanh-thu-thang?nam= | /ban-chay?top=`

## Xuất bản đường link yêu cầu đăng nhập

Triển khai `Dockerfile` từ thư mục gốc trên máy chủ hỗ trợ container và có HTTPS. Container phục vụ cả giao diện và API trên cùng tên miền. Dùng địa chỉ HTTPS do máy chủ cấp làm đường link chia sẻ. GitHub lưu mã nguồn, còn máy chủ chạy Spring Boot.

Cấu hình các biến trong phần Secrets hoặc Environment của máy chủ:

| Biến | Giá trị |
|---|---|
| `DATABASE_URL` | JDBC URL của SQL Server mà máy chủ truy cập được. Tạo database trước và dùng TLS với chứng chỉ hợp lệ. |
| `DATABASE_USERNAME`, `DATABASE_PASSWORD` | Tài khoản dịch vụ SQL Server. Khi chạy cục bộ, cũng cần đặt `DATABASE_PASSWORD` theo máy của bạn. |
| `APP_BASE_URL` | Origin HTTPS của website, ví dụ `https://giadung.example.com`, không có dấu gạch chéo cuối. |
| `VIEWER_USERNAME`, `VIEWER_PASSWORD` | Tài khoản Người xem được tạo lúc khởi động. Dùng mật khẩu riêng ít nhất 12 ký tự và gửi riêng cho người được cấp quyền. |

Chế độ xuất bản tắt tự đăng ký và không tạo tài khoản mẫu. Tài khoản Người xem đọc các dữ liệu nghiệp vụ hiển thị trên giao diện, gồm sản phẩm, khách hàng, đơn hàng, kho và báo cáo. Dùng cơ sở dữ liệu trình diễn riêng nếu nội dung hiện có không phù hợp để chia sẻ. Quyền sửa dữ liệu và quản lý nhân viên bị chặn tại API.

## Sửa lỗi SQL Server “Login failed for user” trên IntelliJ

1. Mở **Run → Edit Configurations…**, chọn cấu hình chạy `GiaDungThuyTuanApplication`, rồi mở **Environment variables**.
2. Thêm `DATABASE_PASSWORD` với mật khẩu thật của tài khoản SQL Server. Mặc định backend dùng `ankhoi_app` và database `QuanLyCuaHangDB` trên cổng `1433`. Nếu dùng tài khoản khác, thêm `DATABASE_USERNAME`. Nếu tên database, máy chủ hoặc cổng khác, thêm `DATABASE_URL` với JDBC URL tương ứng.
3. Kiểm tra trong SSMS bằng **SQL Server Authentication**, cùng máy chủ, tài khoản và database. Nếu SSMS cũng báo lỗi, kiểm tra tài khoản đã được bật, chế độ SQL Server Authentication được cho phép và tài khoản có quyền vào database.
4. Bấm **Apply → OK → Run**. Khi log hiện `Started GiaDungThuyTuanApplication`, mở frontend và đăng nhập bằng tài khoản ứng dụng.

Giữ mật khẩu trong cấu hình chạy cá nhân hoặc biến môi trường, tránh lưu trong tệp theo dõi bởi Git.

## Mở website từ thiết bị khác trong cùng mạng

1. Cập nhật nhánh `master`, sau đó chạy backend như bình thường. Nếu dùng IntelliJ, tải lại dự án Maven để IDE chép thư mục frontend khi build. Có thể chạy `mvn -f backend/pom.xml spring-boot:run` từ thư mục gốc.
2. Trên máy chạy backend, mở PowerShell và chạy `ipconfig`. Tìm **IPv4 Address** của adapter Wi-Fi hoặc Ethernet đang dùng, ví dụ `192.168.1.25`.
3. Gửi cho nhân viên đường dẫn dạng `http://192.168.1.25:8080/`, thay IP ví dụ bằng IP của máy bạn. Dùng cổng backend thực tế nếu đã đổi. Giữ backend hoạt động trong lúc nhân viên sử dụng.
4. Trên điện thoại hoặc laptop cùng mạng, mở link và đăng nhập bằng tài khoản nhân viên. Nếu thiết bị không kết nối được, kiểm tra Windows Firewall trên máy chủ, cho phép cổng backend trên mạng **Private**, và kiểm tra Wi-Fi có chặn kết nối giữa thiết bị hay không.

Địa chỉ LAN dùng HTTP. Dùng trong mạng nội bộ tin cậy và dùng tài khoản riêng cho từng nhân viên. Để truy cập qua Internet, dùng địa chỉ HTTPS của bản triển khai, ví dụ trên Render.


## Ảnh sản phẩm

Chép ảnh vào `frontend/images/products/`. Trong **Sản phẩm → Sửa**, điền đường dẫn như `products/noi-com.webp` vào ô ảnh và lưu. Nếu ảnh nằm trực tiếp trong `frontend/images/`, có thể nhập riêng tên tệp. Bạn cũng có thể dán URL HTTP(S) trực tiếp của ảnh hoặc link tệp ảnh dạng `github.com/.../blob/...` của kho công khai. URL phải cho phép trình duyệt tải ảnh. Với tệp trên ổ C: hoặc đường dẫn `file:///`, dùng nút **Chọn ảnh từ thiết bị**.

Khi dùng backend để mở web, dừng ứng dụng rồi chạy `mvn -f backend/pom.xml clean spring-boot:run` từ thư mục gốc để chép lại ảnh và JavaScript vào ứng dụng. Mở `http://localhost:8080/` và nhấn **Ctrl + F5**. Để kiểm tra tài nguyên được phục vụ, mở `http://localhost:8080/app/images/products/rice-cooker.webp`. Thay cổng nếu backend dùng cổng khác.

Trong **Sản phẩm → Thêm/Sửa**, bạn có thể chọn ảnh từ thiết bị (tệp gốc tối đa 20 MB). Trình duyệt chuyển các ảnh đọc được, chẳng hạn JPG, PNG, WebP, GIF hoặc BMP, thành ảnh JPEG tĩnh với cạnh dài tối đa 2048 pixel và nền trắng. Khi lưu, backend lưu ảnh trong `uploads/product-images` và lưu đường dẫn ảnh cùng sản phẩm. Ảnh có thể được mở qua URL; không dùng tính năng này cho ảnh riêng tư.

Khi triển khai Docker, gắn ổ lưu trữ bền vững và đặt `APP_PRODUCT_IMAGES_DIRECTORY` đến thư mục trên ổ đó. Nếu dịch vụ dùng ổ tạm, ảnh tải lên có thể mất khi triển khai lại.

## Mã nhà cung cấp trong bảng sản phẩm

Cột **Mã NCC** hiển thị **Chưa gán** nếu sản phẩm chưa có nhà cung cấp. Với dữ liệu cũ, mở **Sản phẩm → Sửa → Nhà cung cấp**, chọn nhà cung cấp thực tế rồi lưu.

Nếu IntelliJ báo thiếu `setNhaCungCap` trong `DataSeeder.java`, kiểm tra `SanPham.java` và `DataSeeder.java` đã được cập nhật cùng phiên bản từ `master`. Sao lưu chỉnh sửa riêng trước khi cập nhật, tải lại Maven rồi chạy **clean → compile**.
