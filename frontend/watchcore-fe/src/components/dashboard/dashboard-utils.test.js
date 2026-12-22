import test from "node:test";
import assert from "node:assert/strict";
import {
  createResultsCsv,
  formatBytes,
  formatDuration,
  getNiceChartStep,
  normalizeStatus,
  sanitizeFileName,
} from "./dashboard-utils.js";

test("normalizeStatus maps unsupported values to UNKNOWN", () => {
  assert.equal(normalizeStatus("up"), "UP");
  assert.equal(normalizeStatus("maintenance"), "UNKNOWN");
  assert.equal(normalizeStatus(null), "UNKNOWN");
});

test("createResultsCsv escapes commas, quotes, and new lines", () => {
  const csv = createResultsCsv([{ status: "DOWN", errorMessage: 'Failed, "again"\nretry' }]);
  assert.match(csv, /^\uFEFFid,status,/);
  assert.match(csv, /"Failed, ""again""\nretry"/);
});

test("formatters produce deterministic operational values", () => {
  const translate = (key, values) => `${key}:${values.days ?? values.hours}:${values.minutes ?? values.hours}`;
  assert.equal(formatBytes(1536), "1.5 KB");
  assert.equal(formatDuration(90061, translate), "server.durationDays:1:1");
  assert.equal(sanitizeFileName("  Main API / EU  "), "main-api-eu");
  assert.equal(getNiceChartStep(245), 100);
});
