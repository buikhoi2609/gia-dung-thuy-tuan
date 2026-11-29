export function productImage(product) {
    const thumbnail = document.createElement("span");
    thumbnail.className = "product-thumbnail";

    const value = product.hinhAnh?.trim() || "";
    const name = product.tenSP || "sản phẩm";
    const fallback = document.createElement("span");
    fallback.setAttribute("role", "img");
    fallback.setAttribute("aria-label", "Chưa có ảnh cho " + name);
    // Dữ liệu mẫu trước đây lưu biểu tượng trong trường ảnh.
    fallback.textContent = /^\p{Extended_Pictographic}[\uFE0F]?$/u.test(value) ? value : "📦";
    thumbnail.append(fallback);

    if (!/^(https?:\/\/|\.{1,2}\/|\/(?!\/))/i.test(value)) return thumbnail;

    const image = document.createElement("img");
    image.alt = name;
    image.loading = "lazy";
    image.decoding = "async";
    image.referrerPolicy = "no-referrer";
    image.addEventListener("error", () => image.replaceWith(fallback), { once: true });
    thumbnail.replaceChildren(image);
    image.src = value;
    return thumbnail;
}
