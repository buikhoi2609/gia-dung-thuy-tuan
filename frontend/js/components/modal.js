
import { $ } from "../utils/helpers.js";

export function openModal(title, subtitle, html) {
    $("mt").textContent = title;
    $("ms2").textContent = subtitle || "";
    $("mb").innerHTML = html;

    $("ov").classList.add("o");
    $("btnSave").style.display = "inline-block";
}

export function closeModal() {
    $("ov").classList.remove("o");
}

export function initModal() {
    $("btnCancel").onclick = closeModal;

    $("ov").addEventListener("click", event => {
        if (event.target.id === "ov" && !$("ov").dataset.saving) {
            closeModal();
        }
    });
}
