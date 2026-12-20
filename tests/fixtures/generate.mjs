// Deterministic, original test images (no third-party artwork). Run: node tests/fixtures/generate.mjs
import { mkdir, writeFile } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import sharp from "sharp";

const out = fileURLToPath(new URL("./images/", import.meta.url));
await mkdir(out, { recursive: true });
const svg = (w, h, a, b, label) =>
  Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}">
<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${a}"/><stop offset="1" stop-color="${b}"/></linearGradient></defs>
<rect width="100%" height="100%" fill="url(#g)"/><circle cx="${w / 2}" cy="${h / 2}" r="${Math.min(w, h) / 4}" fill="#fff" fill-opacity=".85"/>
<text x="50%" y="${h - 24}" font-family="sans-serif" font-size="${Math.round(h / 14)}" fill="#fff" text-anchor="middle">${label}</text></svg>`);
const files = {
  "poster.png": sharp(
    svg(800, 1200, "#7a1fa2", "#ff5e62", "TEST POSTER"),
  ).png(),
  "thumbnail.jpg": sharp(
    svg(640, 360, "#0f9b8e", "#243b55", "TEST THUMBNAIL"),
  ).jpeg({ quality: 88 }),
  "banner.webp": sharp(
    svg(2400, 900, "#1d4350", "#a43931", "TEST BANNER"),
  ).webp({ quality: 85 }),
  "advertisement.png": sharp(
    svg(728, 90, "#f7971e", "#ffd200", "TEST ADVERTISEMENT"),
  ).png(),
  "transparent.png": sharp({
    create: {
      width: 200,
      height: 200,
      channels: 4,
      background: { r: 0, g: 0, b: 0, alpha: 0 },
    },
  })
    .composite([
      {
        input: svg(120, 120, "#ff0000", "#0000ff", "ALPHA"),
        left: 40,
        top: 40,
      },
    ])
    .png(),
};
for (const [name, image] of Object.entries(files))
  await writeFile(out + name, await image.toBuffer());
console.log("generated", Object.keys(files).join(", "));
