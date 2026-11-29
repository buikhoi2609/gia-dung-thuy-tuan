
export const fmt = value =>
    Number(value || 0).toLocaleString("vi-VN") + "đ";

export const today = () =>
    new Date().toISOString().slice(0, 10);

export const formatDate = value => {
    if (!value) return "";

    return new Date(value).toLocaleDateString("vi-VN");
};
