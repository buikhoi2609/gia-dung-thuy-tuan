export const hosted = location.pathname === "/app/index.html" ||
    Boolean(document.querySelector('meta[name="app-hosted"]'));


export let API = hosted ? location.origin :
    localStorage.getItem("ankhang_api") ||
    "http://localhost:8080";

export let TOKEN =
    localStorage.getItem("ankhang_token") || "";

export let ME = null;

try {
    ME = JSON.parse(
        localStorage.getItem("ankhang_me") || "null"
    );
} catch {
    ME = null;
}

export let MODE = null;
export let EDIT = null;

export let cacheSP = [];
export let cacheDM = [];

export function setAPI(value) {
    API = value;
    localStorage.setItem("ankhang_api", value);
}

export function setUser(user) {
    ME = user;
    TOKEN = user?.token || "";

    if (user) {
        localStorage.setItem("ankhang_me", JSON.stringify(user));
        localStorage.setItem("ankhang_token", TOKEN);
    } else {
        localStorage.removeItem("ankhang_me");
        localStorage.removeItem("ankhang_token");
    }
}

export function setMode(mode, edit = null) {
    MODE = mode;
    EDIT = edit;
}

export function setCacheSP(data) {
    cacheSP = data;
}

export function setCacheDM(data) {
    cacheDM = data;
}

export function isAdmin() {
    return ME && ME.vaiTro === "Quản lý";
}
