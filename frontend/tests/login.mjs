import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";

test("login form submits once and requires a token before opening the app", async () => {
    const html = await readFile(new URL("../index.html", import.meta.url), "utf8");
    const form = html.match(/<form id="fL"[^>]*>([\s\S]*?)<\/form>/)?.[1];
    assert.match(form, /<button type="submit"[^>]*id="btnLogin"/);
    const elements = new Map([...html.matchAll(/\bid="([^"]+)"/g)].map(match =>
        [match[1], { value: "", style: {} }]));
    const events = [];
    const storage = new Map();
    globalThis.document = {
        getElementById: id => elements.get(id),
        dispatchEvent: event => events.push(event.type)
    };
    globalThis.location = { pathname: "/app/index.html", origin: "http://localhost:8080" };
    globalThis.localStorage = {
        getItem: key => storage.get(key),
        setItem: (key, value) => storage.set(key, value)
    };
    const { initAuth } = await import("../js/modules/auth.js");
    initAuth();
    elements.get("l_u").value = " user ";
    elements.get("l_p").value = "password";
    let calls = 0;
    globalThis.fetch = async (url, options) => {
        assert.equal(url, location.origin + "/api/auth/login");
        assert.deepEqual(JSON.parse(options.body), { tenDangNhap: "user", matKhau: "password" });
        return ++calls === 1 ? new Response("<html></html>") : Response.json({ token: "test-token" });
    };
    const submit = () => elements.get("fL").onsubmit({ preventDefault() {} });
    await submit();
    assert.match(elements.get("ae").textContent, /địa chỉ backend/);
    assert.deepEqual(events, []);
    await submit();
    assert.equal(calls, 2);
    assert.equal(storage.get("ankhang_token"), "test-token");
    assert.deepEqual(events, ["auth:success"]);
});
