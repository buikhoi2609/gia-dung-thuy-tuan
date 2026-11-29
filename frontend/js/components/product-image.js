import { API } from "../config/config.js";

const imageDirectory = new URL("../../images/", import.meta.url);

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
    if (/^\/product-images\/[a-f0-9-]{36}\.(jpg|png)$/.test(value)) return API + value;
    // Product images in the frontend images directory may be saved as a filename.
    if (/^[^\/\\:?#]+\.(?:avif|gif|ico|jpe?g|png|svg|webp)$/i.test(value)) {
        return new URL(encodeURIComponent(value), imageDirectory).href;
    }
    const localPath = value.replaceAll("\\", "/");
    if (/^products\/[^/]/i.test(localPath)) return new URL("./" + localPath, imageDirectory).href;
    const bundledPath = localPath.match(/^(?:\.\/|\/)?(?:frontend\/)?images\/([^/].*)$/i);
    if (bundledPath) return new URL("./" + bundledPath[1], imageDirectory).href;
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

    const code = String(product.maSP ?? "").trim().toUpperCase();
    const sample = Object.hasOwn(sampleImages, code)
        ? new URL("products/" + sampleImages[code] + ".webp", imageDirectory).href
        : "";
    const source = imageSource(value) || sample;
    if (!source) return thumbnail;

    const image = document.createElement("img");
    image.alt = name;
    image.loading = "lazy";
    image.decoding = "async";
    image.referrerPolicy = "no-referrer";
    image.addEventListener("error", () => {
        if (sample && image.src !== sample) image.src = sample;
        else image.replaceWith(fallback);
    });
    thumbnail.replaceChildren(image);
    image.src = source;
    return thumbnail;
}
