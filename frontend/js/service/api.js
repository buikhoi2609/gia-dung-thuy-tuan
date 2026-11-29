import { demoApi, demoMode } from "./demo.js";

import { API, TOKEN } from "../config/config.js";

export async function api(path, opt = {}) {
    if (demoMode) return demoApi(path, opt.method);

    const response = await fetch(API + path, {
        ...opt,
        headers: {
            "Content-Type": "application/json",

            ...(TOKEN
                ? { "X-Auth-Token": TOKEN }
                : {}),

            ...(opt.headers || {})
        }
    });

    let data = null;

    try {
        data = await response.json();
    } catch {
        // Response không có nội dung JSON
    }

    if (!response.ok) {
        throw new Error(
            data?.error || `Lỗi ${response.status}`
        );
    }

    return data;
}
