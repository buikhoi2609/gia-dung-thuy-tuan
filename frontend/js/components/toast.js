
export function toast(message) {
    const container = document.getElementById("tst");

    if (!container) return;

    const element = document.createElement("div");

    element.textContent = message;
    container.appendChild(element);

    setTimeout(() => {
        element.remove();
    }, 2600);
}
