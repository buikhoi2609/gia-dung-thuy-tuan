export const demoMode = new URLSearchParams(location.search).get("demo") === "1";

const kitchen = { maDM: "DM01", tenDM: "Đồ dùng nhà bếp" };
const household = { maDM: "DM02", tenDM: "Thiết bị gia dụng" };
const categories = [kitchen, household];
const products = [
    { maSP: "SP01", tenSP: "Nồi cơm điện 1,8 lít", danhMuc: kitchen, giaBan: 890000, soLuongTon: 8, hinhAnh: "🍚" },
    { maSP: "SP02", tenSP: "Ấm siêu tốc 1,8 lít", danhMuc: kitchen, giaBan: 390000, soLuongTon: 25, hinhAnh: "🫖" },
    { maSP: "SP03", tenSP: "Quạt đứng 65 W", danhMuc: household, giaBan: 590000, soLuongTon: 12, hinhAnh: "🌀" }
].map(product => ({ ...product, trangThai: "Đang kinh doanh" }));
const now = new Date();
const date = [now.getFullYear(), String(now.getMonth() + 1).padStart(2, "0"), "01"].join("-");
const sale = { maDH: "DH01", ngayDatHang: date, tongTien: 890000, trangThai: "Hoàn tất" };

export function demoApi(path, method = "GET") {
    if (method.toUpperCase() !== "GET") throw new Error("Bản xem thử chỉ cho phép xem dữ liệu mẫu");
    const { pathname, searchParams } = new URL(path, location.origin);
    const q = (searchParams.get("q") || "").toLocaleLowerCase("vi");
    const matches = (...fields) => fields.some(field => field.toLocaleLowerCase("vi").includes(q));
    const category = searchParams.get("maDM");
    const year = Number(searchParams.get("nam"));
    const month = Number(searchParams.get("thang"));
    const revenue = (y, m) => y === now.getFullYear() && m === now.getMonth() + 1 ? sale.tongTien : 0;
    switch (pathname) {
        case "/api/san-pham":
            return products.filter(p => matches(p.maSP, p.tenSP) && (!category || category === p.danhMuc.maDM));
        case "/api/danh-muc":
            return categories.filter(c => matches(c.maDM, c.tenDM));
        case "/api/don-hang": {
            const status = searchParams.get("trangThai");
            return matches(sale.maDH) && (!status || status === sale.trangThai) ? [sale] : [];
        }
        case "/api/nha-cung-cap":
        case "/api/khach-hang":
        case "/api/kho/so":
            return [];
        case "/api/kho/ton-kho":
            return products.map(p => ({ ...p, ton: p.soLuongTon, muc: p.soLuongTon < 15 ? "Sắp hết" : "Ổn định" }));
        case "/api/thong-ke/tong-quan":
            return { doanhThu: sale.tongTien, tongDon: 1, tongSanPham: products.length, sapHetHang: 2 };
        case "/api/thong-ke/ban-chay":
            return [{ tenSP: products[0].tenSP, soLuong: 1 }];
        case "/api/thong-ke/doanh-thu-thang":
            return Array.from({ length: 12 }, (_, i) => ({ thang: i + 1, doanhThu: revenue(year, i + 1) }));
        case "/api/thong-ke/doanh-thu-ngay":
            return Array.from({ length: new Date(year, month, 0).getDate() }, (_, i) => ({
                ngay: String(i + 1).padStart(2, "0"),
                doanhThu: i === 0 ? revenue(year, month) : 0
            }));
        default:
            throw new Error("Mục này chưa có dữ liệu mẫu");
    }
}
