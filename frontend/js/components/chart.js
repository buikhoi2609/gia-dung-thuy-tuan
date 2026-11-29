
export function bars(canvas, labels, values) {
    if (!canvas) return;

    const context = canvas.getContext("2d");

    const width = canvas.width = canvas.offsetWidth || 600;
    const height = canvas.height = 220;

    context.clearRect(0, 0, width, height);

    const max = Math.max(...values, 1);
    const barWidth = width / Math.max(labels.length, 1);

    context.font = "10px sans-serif";

    values.forEach((value, index) => {
        const h = (height - 50) * value / max;

        const x = index * barWidth + 8;
        const w = barWidth - 16;
        const y = height - 30 - h;

        const gradient = context.createLinearGradient(
            0, y, 0, height - 30
        );

        gradient.addColorStop(0, "#0d9488");
        gradient.addColorStop(1, "#99f6e4");

        context.fillStyle = gradient;
        context.fillRect(x, y, w, h);

        context.fillStyle = "#334155";
        context.fillText(labels[index], x, height - 14);

        if (value) {
            const text = value >= 1e6
                ? (value / 1e6).toFixed(1) + "tr"
                : Math.round(value / 1e3) + "k";

            context.fillText(text, x, y - 4);
        }
    });
}
