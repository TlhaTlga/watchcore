const HEALTH_CATEGORIES = [
  { color: "#789b83", key: "up", labelKey: "status.UP", status: "UP" },
  { color: "#c15f58", key: "down", labelKey: "status.DOWN", status: "DOWN" },
  { color: "#c49a58", key: "degraded", labelKey: "status.DEGRADED", status: "DEGRADED" },
  { color: "#747a80", key: "unknown", labelKey: "status.UNKNOWN", status: "UNKNOWN" },
];

function formatValue(value) {
  if (value === null || value === undefined || value === "") {
    return "-";
  }

  return String(value);
}

function formatPercentage(value) {
  return value == null ? "-" : `${Number(value).toFixed(1)}%`;
}

function metricTone(value) {
  if (value == null) {
    return "";
  }

  return Number(value) >= 90 ? "warning" : "";
}

function formatBytes(value) {
  if (value == null || !Number.isFinite(Number(value))) {
    return "-";
  }

  const units = ["B", "KB", "MB", "GB", "TB"];
  let amount = Number(value);
  let unitIndex = 0;

  while (amount >= 1024 && unitIndex < units.length - 1) {
    amount /= 1024;
    unitIndex += 1;
  }

  return `${amount.toFixed(unitIndex === 0 ? 0 : 1)} ${units[unitIndex]}`;
}

function formatDuration(value, t) {
  if (value == null || !Number.isFinite(Number(value))) {
    return "-";
  }

  const totalSeconds = Number(value);
  const days = Math.floor(totalSeconds / 86400);
  const hours = Math.floor((totalSeconds % 86400) / 3600);
  const minutes = Math.floor((totalSeconds % 3600) / 60);

  return days > 0
    ? t("server.durationDays", { days, hours })
    : t("server.durationHours", { hours, minutes });
}

function formatReason(value, t) {
  const translationKey = `reason.${value}`;
  const translatedReason = t(translationKey);

  if (translatedReason !== translationKey) {
    return translatedReason;
  }

  return String(value || "")
    .toLocaleLowerCase()
    .replaceAll("_", " ")
    .replace(/(^|\s)\S/g, (letter) => letter.toLocaleUpperCase());
}

const RESULT_EXPORT_FIELDS = [
  "id",
  "status",
  "statusCode",
  "responseTime",
  "responseSize",
  "dnsLookupTime",
  "sslValid",
  "sslExpireDate",
  "errorType",
  "errorMessage",
  "checkedAt",
];

function createResultsCsv(results) {
  const rows = [
    RESULT_EXPORT_FIELDS,
    ...results.map((result) =>
      RESULT_EXPORT_FIELDS.map((field) => result[field] ?? ""),
    ),
  ];

  return `\uFEFF${rows
    .map((row) => row.map(escapeCsvValue).join(","))
    .join("\n")}`;
}

function escapeCsvValue(value) {
  const stringValue = String(value);

  if (
    stringValue.includes(",") ||
    stringValue.includes('"') ||
    stringValue.includes("\n")
  ) {
    return `"${stringValue.replaceAll('"', '""')}"`;
  }

  return stringValue;
}

function sanitizeFileName(value) {
  const sanitizedValue = String(value)
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9-_]+/g, "-")
    .replace(/^-+|-+$/g, "");

  return sanitizedValue || "monitor";
}

function downloadTextFile(content, fileName, mimeType) {
  const fileBlob = new Blob([content], { type: mimeType });
  const fileUrl = URL.createObjectURL(fileBlob);
  const downloadLink = document.createElement("a");

  downloadLink.href = fileUrl;
  downloadLink.download = fileName;
  document.body.appendChild(downloadLink);
  downloadLink.click();
  downloadLink.remove();
  window.setTimeout(() => URL.revokeObjectURL(fileUrl), 0);
}

function formatDateTime(value, language = "tr") {
  if (!value) {
    return "-";
  }

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return String(value);
  }

  return date.toLocaleString(language, {
    dateStyle: "short",
    timeStyle: "medium",
  });
}

function formatChartTime(value, language) {
  if (!value) {
    return "-";
  }

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return "-";
  }

  return date.toLocaleTimeString(language, {
    hour: "2-digit",
    minute: "2-digit",
  });
}

function formatCompactNumber(value, language) {
  return new Intl.NumberFormat(language, {
    maximumFractionDigits: 0,
    notation: value >= 10_000 ? "compact" : "standard",
  }).format(value);
}

function getNiceChartStep(maximumValue) {
  const roughStep = Math.max(maximumValue * 1.12, 1) / 3;
  const magnitude = 10 ** Math.floor(Math.log10(roughStep));
  const normalizedStep = roughStep / magnitude;
  const niceMultiplier =
    normalizedStep <= 1
      ? 1
      : normalizedStep <= 2
        ? 2
        : normalizedStep <= 2.5
          ? 2.5
          : normalizedStep <= 5
            ? 5
            : 10;

  return niceMultiplier * magnitude;
}

function formatUpdateTime(timestamp, language, t) {
  if (!timestamp) {
    return t("common.waitingData");
  }

  const time = new Date(timestamp).toLocaleTimeString(language, {
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
  });

  return t("common.updated", { time });
}

function normalizeStatus(status) {
  const normalizedStatus = String(status || "UNKNOWN").toUpperCase();

  return ["UP", "DOWN", "DEGRADED"].includes(normalizedStatus)
    ? normalizedStatus
    : "UNKNOWN";
}

export {
  HEALTH_CATEGORIES,
  createResultsCsv,
  downloadTextFile,
  formatBytes,
  formatChartTime,
  formatCompactNumber,
  formatDateTime,
  formatDuration,
  formatPercentage,
  formatReason,
  formatUpdateTime,
  formatValue,
  getNiceChartStep,
  metricTone,
  normalizeStatus,
  sanitizeFileName,
};


