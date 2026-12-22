import { readdir, stat } from "node:fs/promises";
import path from "node:path";
import process from "node:process";

const assetsDirectory = path.resolve("dist/assets");
const maximumJavaScriptBytes = 500 * 1024;
const files = await readdir(assetsDirectory);
const oversizedChunks = [];

for (const file of files.filter((name) => name.endsWith(".js"))) {
  const filePath = path.join(assetsDirectory, file);
  const { size } = await stat(filePath);
  if (size > maximumJavaScriptBytes) {
    oversizedChunks.push(`${file}: ${(size / 1024).toFixed(1)} KB`);
  }
}

if (oversizedChunks.length > 0) {
  console.error("JavaScript bundle budget exceeded:\n" + oversizedChunks.join("\n"));
  process.exit(1);
}

console.log(`Bundle budget passed: every JavaScript chunk is below ${maximumJavaScriptBytes / 1024} KB.`);
