// Run against a disposable local instance with the default demo accounts.
// Install Playwright and its Chromium browser before running this script.
const assert = require("node:assert/strict");
const { randomUUID } = require("node:crypto");
const { chromium } = require("playwright");

const origin = "http://127.0.0.1:8765";
const employeeId = "UITEST" + randomUUID().slice(0, 8);

async function login(browser, username) {
    const page = await browser.newPage();
    page.setDefaultTimeout(8000);
    await page.goto(origin + "/");
    await page.locator("#l_u").fill(username);
    await page.locator("#l_p").fill("123456");
    await page.locator("#btnLogin").click();
    await page.locator("#app").waitFor();
    return page;
}

async function run() {
    const browser = await chromium.launch({
        executablePath: process.env.CHROMIUM_EXECUTABLE || undefined
    });
    try {
        const page = await login(browser, "admin");
        await page.locator("#niNV").click();
        const table = page.locator("#p-nv table");
        for (const name of ["Mã NV", "SĐT", "Email", "Địa chỉ", "Trạng thái"]) {
            await table.getByRole("columnheader", { name, exact: true }).waitFor();
        }

        await page.locator("#btnAddNv").click();
        const values = {
            maNV: employeeId,
            hoTen: "Nhân viên kiểm thử",
            soDienThoai: "0900000000",
            email: "staff-test@example.com",
            diaChi: "Địa chỉ kiểm thử"
        };
        for (const [name, value] of Object.entries(values)) {
            await page.locator(`#mb [name="${name}"]`).fill(value);
        }
        await page.locator("#btnSave").click();
        const row = table.getByRole("row").filter({ hasText: employeeId });
        for (const value of Object.values(values)) {
            await row.getByRole("cell", { name: value, exact: true }).waitFor();
        }

        const statusFilter = page.locator("#fNV");
        for (const status of ["Đang làm", "Tạm nghỉ", "Nghỉ hẳn"]) {
            await statusFilter.selectOption("");
            await row.getByRole("button", { name: "Sửa", exact: true }).click();
            await page.locator("#mb [name=trangThai]").selectOption(status);
            await page.locator("#btnSave").click();
            await page.locator("#ov").waitFor({ state: "hidden" });
            await row.getByRole("cell", { name: status, exact: true }).waitFor();

            const otherStatus = status === "Đang làm" ? "Tạm nghỉ" : "Đang làm";
            await statusFilter.selectOption(otherStatus);
            await row.waitFor({ state: "detached" });
            await statusFilter.selectOption(status);
            await row.waitFor();
        }

        await row.getByRole("button", { name: "Xóa", exact: true }).click();
        await page.locator("#btnSave").click();
        await row.waitFor({ state: "detached" });

        const employee = await login(browser, "nhanvien");
        assert.equal(await employee.locator("#niNV").isVisible(), false);
        const token = await employee.evaluate(() => localStorage.getItem("ankhang_token"));
        const response = await employee.request.get(origin + "/api/nhan-vien", {
            headers: { "X-Auth-Token": token }
        });
        assert.equal(response.status(), 403);
        console.log("PASS: cột thông tin, thêm/sửa/xóa, ba bộ lọc trạng thái và phân quyền");
    } finally {
        await browser.close();
    }
}

run().catch(error => {
    console.error(error);
    process.exitCode = 1;
});
