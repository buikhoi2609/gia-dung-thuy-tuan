const maxInputBytes = 20 * 1024 * 1024;
const maxSide = 2048;

export async function prepareProductPhoto(file) {
    if (file.size > maxInputBytes) throw new Error("Ảnh gốc tối đa 20 MB");

    let bitmap;
    try {
        bitmap = await createImageBitmap(file);
    } catch {
        throw new Error("Trình duyệt không đọc được ảnh này. Hãy chọn ảnh khác hoặc đổi sang JPG/PNG");
    }

    try {
        const ratio = Math.min(1, maxSide / Math.max(bitmap.width, bitmap.height));
        const canvas = document.createElement("canvas");
        canvas.width = Math.max(1, Math.round(bitmap.width * ratio));
        canvas.height = Math.max(1, Math.round(bitmap.height * ratio));
        const context = canvas.getContext("2d", { alpha: false });
        context.fillStyle = "#fff";
        context.fillRect(0, 0, canvas.width, canvas.height);
        context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
        const blob = await new Promise(resolve => canvas.toBlob(resolve, "image/jpeg", 0.85));
        if (!blob || blob.size > 5 * 1024 * 1024) throw new Error("Không thể lưu ảnh trong giới hạn 5 MB");
        return blob;
    } finally {
        bitmap.close();
    }
}
