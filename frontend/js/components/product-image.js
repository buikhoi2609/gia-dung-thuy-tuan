const sampleImages = {
    SP001: "rice-cooker",
    SP003: "fan",
    SP005: "blender",
    SP006: "induction-hob",
    SP007: "kettle",
    SP009: "water-purifier",
    SP010: "cookware",
    SP0100: "rice-cooker"
};

function imageSource(value) {
    // Product images in the frontend images directory may be saved as a filename.
    if (/^[^\/\\:?#]+\.(?:avif|gif|ico|jpe?g|png|svg|webp)$/i.test(value)) {
        return "./images/" + encodeURIComponent(value);
    }
    if (/^(?:frontend\/)?images\/[^/]/i.test(value)) {
        return "./" + value.replace(/^frontend\//i, "");
    }
    if (/^(https?:\/\/|\.{1,2}\/|\/(?!\/))/i.test(value)) return value;
    return "";
}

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

    const sample = Object.hasOwn(sampleImages, product.maSP) ? sampleImages[product.maSP] : null;
    const source = imageSource(value) || (sample ? "./images/products/" + sample + ".webp" : "");
    if (!source) return thumbnail;

    const image = document.createElement("img");
    image.alt = name;
    image.loading = "lazy";
    image.decoding = "async";
    image.referrerPolicy = "no-referrer";
    image.addEventListener("error", () => image.replaceWith(fallback), { once: true });
    thumbnail.replaceChildren(image);
    image.src = source;
    return thumbnail;
}
