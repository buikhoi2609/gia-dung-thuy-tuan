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

    if (/^(?:https?:)?\/\//i.test(value)) {
        try {
            const url = new URL(value, document.baseURI);
            if (!["http:", "https:"].includes(url.protocol)) return "";
            if (url.hostname === "github.com" && /^\/[^/]+\/[^/]+\/blob\/[^/]+\/.+/.test(url.pathname)) {
                url.searchParams.set("raw", "true");
            }
            return url.href;
        } catch {
            return "";
        }
    }

    const path = value.replaceAll("\\", "/");
    const bundledPath = path.match(/^(?:\.\/|\/)?(?:frontend\/|app\/)?images\/([^/].*)$/i);
    if (bundledPath) return new URL("./" + bundledPath[1], imageDirectory).href;
    if (/^(?:\.\/)?products\/[^/]/i.test(path)) return new URL(path, imageDirectory).href;

    // A filename can contain spaces or already be URL-encoded.
    if (/^[^/\\:?#]+\.(?:avif|gif|ico|jpe?g|png|svg|webp|bmp|apng)(?:[?#].*)?$/i.test(path)) {
        return new URL("./" + path, imageDirectory).href;
    }
    if (/^(?:\.{1,2}\/|\/(?!\/))/.test(path) && !path.startsWith("//")) {
        return new URL(path, document.baseURI).href;
    }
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
