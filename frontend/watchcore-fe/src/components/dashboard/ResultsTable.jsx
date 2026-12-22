//seçili monitörün son kontrol sonuçlarını ekranda gösteren parçadır.
//özet metrik, status geçmişi, rsponse-time grafiği, server telemetry, fingerprint ve AI analizi de burda gösteriliyor.

import { useState } from "react";
import { Activity, Sparkles } from "lucide-react";
import { useI18n } from "../../i18n-context";
import { StatusBadge } from "./DashboardUi";
import {
  HEALTH_CATEGORIES,
  formatBytes,
  formatChartTime,
  formatCompactNumber,
  formatDateTime,
  formatDuration,
  formatPercentage,
  formatReason,
  formatValue,
  getNiceChartStep,
  metricTone,
  normalizeStatus,
} from "./dashboard-utils";

export default function ResultsTable({ latestResults }) {
  const { language, t } = useI18n();
  if (latestResults.length === 0) {
    return <p className="empty-state results-empty">{t("results.none")}</p>;
  }

  return (
    <div className="results-block">
      <div className="results-heading">
        <span className="eyebrow">{t("results.history")}</span>
        <h3>{t("results.last10")}</h3>
      </div>
      <ResultAnalytics latestResults={latestResults} />
      <ServerTelemetry result={latestResults[0]} />
      <ResultIntelligence result={latestResults[0]} />
      <div className="results-table-wrap">
        <table>
          <thead>
            <tr>
              <th>{t("monitor.status")}</th>
              <th>{t("results.statusCode")}</th>
              <th>{t("results.responseTime")}</th>
              <th>{t("results.error")}</th>
              <th>{t("results.checkedAt")}</th>
            </tr>
          </thead>
          <tbody>
            {latestResults.map((result) => {
              const normalizedStatus = normalizeStatus(result.status);
              const numericStatusCode = Number(result.statusCode);
              const hasStatusCode = Number.isFinite(numericStatusCode);
              const isFailed =
                normalizedStatus === "DOWN" ||
                (hasStatusCode && numericStatusCode >= 400);
              const isWarning =
                !isFailed &&
                (normalizedStatus === "DEGRADED" ||
                  (hasStatusCode && numericStatusCode >= 300));
              const codeTone = isFailed
                ? "error"
                : isWarning
                  ? "warning"
                  : hasStatusCode && numericStatusCode >= 200
                    ? "success"
                    : "unknown";

              return (
                <tr
                  className={`result-row${isFailed ? " failed" : isWarning ? " warning" : ""}`}
                  key={result.id}
                >
                  <td>
                    <StatusBadge status={result.status} compact />
                  </td>
                  <td>
                    <span className={`http-code ${codeTone}`}>
                      {formatValue(result.statusCode)}
                    </span>
                  </td>
                  <td>
                    {result.responseTime == null
                      ? "-"
                      : `${result.responseTime} ms`}
                  </td>
                  <td>
                    {formatValue(result.errorMessage || result.errorType)}
                  </td>
                  <td>{formatDateTime(result.checkedAt, language)}</td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </div>
  );
}

function ServerTelemetry({ result }) {
  const { t } = useI18n();
  const metrics = result?.serverMetrics;
  const reachability = result?.serverReachability;

  if (!metrics && !reachability) {
    return null;
  }

  const telemetry = [
    [
      t("server.cpu"),
      formatPercentage(metrics?.cpuUsage),
      metricTone(metrics?.cpuUsage),
    ],
    [
      t("server.memory"),
      formatPercentage(metrics?.memoryUsage),
      metricTone(metrics?.memoryUsage),
    ],
    [
      t("server.disk"),
      formatPercentage(metrics?.diskUsage),
      metricTone(metrics?.diskUsage),
    ],
    [t("server.load"), formatValue(metrics?.loadAverage)],
    [t("server.processes"), formatValue(metrics?.processCount)],
    [t("server.uptime"), formatDuration(metrics?.uptime, t)],
    [t("server.networkIn"), formatBytes(metrics?.networkIn)],
    [t("server.networkOut"), formatBytes(metrics?.networkOut)],
  ];

  return (
    <section className="server-telemetry">
      <div className="server-telemetry-heading">
        <div>
          <span className="eyebrow">{t("server.eyebrow")}</span>
          <h4>{t("server.title")}</h4>
        </div>
        {reachability && (
          <span>
            {reachability.resolvedIp}:{reachability.port}
            {" · "}
            {t("server.tcp", { value: reachability.connectionTime })}
          </span>
        )}
      </div>
      <div className="server-telemetry-grid">
        {telemetry.map(([label, value, tone]) => (
          <div className={tone || ""} key={label}>
            <span>{label}</span>
            <strong>{value}</strong>
          </div>
        ))}
      </div>
      {!metrics && (
        <p className="server-agent-missing">{t("server.agentMissing")}</p>
      )}
    </section>
  );
}

function ResultIntelligence({ result }) {
  const { t } = useI18n();
  const fingerprint = result?.fingerprint;
  const analysis = result?.aiAnalysis;

  if (!fingerprint) {
    return null;
  }

  return (
    <section className="result-intelligence">
      <div className="fingerprint-summary">
        <div className="intelligence-heading">
          <span>
            <Activity size={15} />
            {t("intelligence.fingerprint")}
          </span>
          <strong className={fingerprint.anomalous ? "anomalous" : "normal"}>
            {fingerprint.baselineReady
              ? t(
                  fingerprint.anomalous
                    ? "intelligence.anomaly"
                    : "intelligence.normal",
                )
              : t("intelligence.learning")}
          </strong>
        </div>
        <dl>
          <div>
            <dt>{t("intelligence.score")}</dt>
            <dd>
              {fingerprint.anomalyScore == null
                ? "-"
                : Number(fingerprint.anomalyScore).toFixed(1)}
            </dd>
          </div>
          <div>
            <dt>{t("intelligence.baseline")}</dt>
            <dd>{fingerprint.baselineSampleSize ?? 0}</dd>
          </div>
        </dl>
        {fingerprint.reasons?.length > 0 && (
          <div className="reason-cloud">
            <span>{t("intelligence.reasons")}</span>
            <div>
              {fingerprint.reasons.map((reason) => (
                <code key={reason}>{formatReason(reason, t)}</code>
              ))}
            </div>
          </div>
        )}
      </div>

      {analysis && (
        <div className={`ai-explanation ${analysis.status.toLowerCase()}`}>
          <div className="intelligence-heading">
            <span>
              <Sparkles size={15} />
              {t("intelligence.aiExplanation")}
            </span>
            <strong>{t(`intelligence.aiStatus.${analysis.status}`)}</strong>
          </div>
          {analysis.status === "READY" ? (
            <dl>
              <div>
                <dt>{t("intelligence.problem")}</dt>
                <dd>{analysis.problem}</dd>
              </div>
              <div>
                <dt>{t("intelligence.possibleReason")}</dt>
                <dd>{analysis.possibleReason}</dd>
              </div>
              <div>
                <dt>{t("intelligence.recommendation")}</dt>
                <dd>{analysis.recommendation}</dd>
              </div>
            </dl>
          ) : (
            <p>{t(`intelligence.aiMessage.${analysis.status}`)}</p>
          )}
        </div>
      )}
    </section>
  );
}

function ResultAnalytics({ latestResults }) {
  const { language, t } = useI18n();
  const chronologicalResults = [...latestResults].reverse();
  const responseResults = chronologicalResults.filter(
    (result) =>
      result.responseTime !== null &&
      result.responseTime !== undefined &&
      Number.isFinite(Number(result.responseTime)),
  );
  const responseTimes = responseResults.map((result) =>
    Number(result.responseTime),
  );
  const upChecks = latestResults.filter(
    (result) => normalizeStatus(result.status) === "UP",
  ).length;
  const availability = Math.round((upChecks / latestResults.length) * 100);
  const averageResponse =
    responseTimes.length > 0
      ? Math.round(
          responseTimes.reduce(
            (total, responseTime) => total + responseTime,
            0,
          ) / responseTimes.length,
        )
      : null;
  const peakResponse =
    responseTimes.length > 0 ? Math.max(...responseTimes) : null;

  return (
    <section className="result-analytics" aria-label="Son 10 kontrol analizi">
      <div className="result-metrics">
        <div>
          <span>{t("analytics.sampleHealth")}</span>
          <strong>{availability}%</strong>
        </div>
        <div>
          <span>{t("analytics.average")}</span>
          <strong>
            {averageResponse === null ? "-" : `${averageResponse} ms`}
          </strong>
        </div>
        <div>
          <span>{t("analytics.peak")}</span>
          <strong>{peakResponse === null ? "-" : `${peakResponse} ms`}</strong>
        </div>
        <div>
          <span>{t("analytics.loaded")}</span>
          <strong>{latestResults.length}</strong>
        </div>
      </div>

      <div className="status-history">
        <div className="analytics-heading">
          <div>
            <span>{t("analytics.statusHistory")}</span>
            <small>{t("analytics.oldestNewest")}</small>
          </div>
          <small>{t("analytics.sample")}</small>
        </div>
        <div className="status-history-track">
          {chronologicalResults.map((result) => {
            const normalizedStatus = normalizeStatus(result.status);

            return (
              <span
                className={normalizedStatus.toLowerCase()}
                key={result.id}
                title={`${t(`status.${normalizedStatus}`)} · ${formatDateTime(result.checkedAt, language)}`}
              />
            );
          })}
        </div>
      </div>

      <ProfessionalResponseChart latestResults={latestResults} />
    </section>
  );
}

function ProfessionalResponseChart({ latestResults }) {
  const { language, t } = useI18n();
  const [activePointIndex, setActivePointIndex] = useState(null);
  const chronologicalResults = [...latestResults].reverse();
  const numericResults = chronologicalResults.filter(
    (result) =>
      result.responseTime !== null &&
      result.responseTime !== undefined &&
      Number.isFinite(Number(result.responseTime)),
  );
  const responseTimes = numericResults.map((result) =>
    Number(result.responseTime),
  );

  if (numericResults.length === 0) {
    return (
      <div className="response-chart">
        <div className="chart-panel-heading">
          <div>
            <span>{t("analytics.responseTrend")}</span>
            <small>{t("analytics.milliseconds")}</small>
          </div>
        </div>
        <p className="chart-empty">{t("analytics.noResponse")}</p>
      </div>
    );
  }

  const chartWidth = 1040;
  const chartHeight = 270;
  const plotLeft = 68;
  const plotRight = chartWidth - 22;
  const plotTop = 26;
  const plotBottom = chartHeight - 42;
  const averageResponse = Math.round(
    responseTimes.reduce((total, value) => total + value, 0) /
      responseTimes.length,
  );
  const peakResponse = Math.max(...responseTimes);
  const chartStep = getNiceChartStep(peakResponse);
  const chartMaximum = chartStep * 3;
  const yTicks = [0, chartStep, chartStep * 2, chartMaximum];
  const chartPoints = chronologicalResults
    .map((result, index) => {
      if (
        result.responseTime === null ||
        result.responseTime === undefined ||
        !Number.isFinite(Number(result.responseTime))
      ) {
        return null;
      }

      const x =
        chronologicalResults.length === 1
          ? (plotLeft + plotRight) / 2
          : plotLeft +
            (index / (chronologicalResults.length - 1)) *
              (plotRight - plotLeft);
      const y =
        plotBottom -
        (Number(result.responseTime) / chartMaximum) * (plotBottom - plotTop);

      return { result, sourceIndex: index, x, y };
    })
    .filter(Boolean);
  const lineSegments = [];
  let currentSegment = [];

  chronologicalResults.forEach((result, index) => {
    const point = chartPoints.find((item) => item.sourceIndex === index);

    if (point) {
      currentSegment.push(point);
      return;
    }

    if (currentSegment.length > 0) {
      lineSegments.push(currentSegment);
      currentSegment = [];
    }
  });

  if (currentSegment.length > 0) {
    lineSegments.push(currentSegment);
  }

  const averageY =
    plotBottom - (averageResponse / chartMaximum) * (plotBottom - plotTop);
  const peakPoint = chartPoints.find(
    (point) => Number(point.result.responseTime) === peakResponse,
  );
  const latestPoint = chartPoints.at(-1);
  const activePoint =
    activePointIndex === null ? null : chartPoints[activePointIndex];
  const xTickIndexes = [
    0,
    Math.round((chronologicalResults.length - 1) / 3),
    Math.round(((chronologicalResults.length - 1) * 2) / 3),
    chronologicalResults.length - 1,
  ].filter((value, index, values) => values.indexOf(value) === index);

  function handlePointerMove(event) {
    const bounds = event.currentTarget.getBoundingClientRect();
    const pointerX =
      ((event.clientX - bounds.left) / bounds.width) * chartWidth;
    let nearestIndex = 0;
    let nearestDistance = Number.POSITIVE_INFINITY;

    chartPoints.forEach((point, index) => {
      const distance = Math.abs(point.x - pointerX);

      if (distance < nearestDistance) {
        nearestDistance = distance;
        nearestIndex = index;
      }
    });

    setActivePointIndex(nearestIndex);
  }

  function handleKeyDown(event) {
    if (event.key === "Escape") {
      setActivePointIndex(null);
      return;
    }

    if (!["ArrowLeft", "ArrowRight"].includes(event.key)) {
      return;
    }

    event.preventDefault();
    const direction = event.key === "ArrowRight" ? 1 : -1;

    setActivePointIndex((current) => {
      const startIndex = current ?? (direction > 0 ? -1 : 0);
      return (startIndex + direction + chartPoints.length) % chartPoints.length;
    });
  }

  return (
    <div className="response-chart">
      <div className="chart-panel-heading">
        <div>
          <span>{t("analytics.responseTrend")}</span>
          <small>{t("analytics.milliseconds")}</small>
        </div>
        <div className="chart-current-value">
          <span>{t("analytics.latest")}</span>
          <strong>{latestPoint.result.responseTime} ms</strong>
          <small>
            {t("analytics.measured", { count: responseTimes.length })}
          </small>
        </div>
      </div>

      <div className="chart-plot">
        <svg
          aria-label={t("analytics.chartLabel")}
          onKeyDown={handleKeyDown}
          onPointerLeave={() => setActivePointIndex(null)}
          onPointerMove={handlePointerMove}
          preserveAspectRatio="none"
          role="img"
          tabIndex="0"
          viewBox={`0 0 ${chartWidth} ${chartHeight}`}
        >
          {yTicks.map((tick) => {
            const y =
              plotBottom - (tick / chartMaximum) * (plotBottom - plotTop);

            return (
              <g key={tick}>
                <line
                  className="chart-guide"
                  x1={plotLeft}
                  x2={plotRight}
                  y1={y}
                  y2={y}
                />
                <text
                  className="chart-axis-label"
                  textAnchor="end"
                  x={plotLeft - 13}
                  y={y + 4}
                >
                  {formatCompactNumber(tick, language)} ms
                </text>
              </g>
            );
          })}

          {xTickIndexes.map((index) => {
            const x =
              chronologicalResults.length === 1
                ? (plotLeft + plotRight) / 2
                : plotLeft +
                  (index / (chronologicalResults.length - 1)) *
                    (plotRight - plotLeft);

            return (
              <text
                className="chart-axis-label chart-time-label"
                key={index}
                textAnchor={
                  index === 0
                    ? "start"
                    : index === chronologicalResults.length - 1
                      ? "end"
                      : "middle"
                }
                x={x}
                y={chartHeight - 13}
              >
                {formatChartTime(
                  chronologicalResults[index]?.checkedAt,
                  language,
                )}
              </text>
            );
          })}

          {lineSegments.map((segment, index) => (
            <g key={segment[0]?.result.id || index}>
              {segment.length > 1 && (
                <polygon
                  className="response-area"
                  points={`${segment[0].x},${plotBottom} ${segment
                    .map((point) => `${point.x},${point.y}`)
                    .join(" ")} ${segment.at(-1).x},${plotBottom}`}
                />
              )}
              {segment.length > 1 && (
                <polyline
                  className="response-line"
                  points={segment
                    .map((point) => `${point.x},${point.y}`)
                    .join(" ")}
                />
              )}
            </g>
          ))}

          <line
            className="average-line"
            x1={plotLeft}
            x2={plotRight}
            y1={averageY}
            y2={averageY}
          />
          <text
            className="average-label"
            textAnchor="end"
            x={plotRight}
            y={averageY - 7}
          >
            {t("analytics.average")} · {averageResponse} ms
          </text>

          {activePoint && (
            <line
              className="chart-crosshair"
              x1={activePoint.x}
              x2={activePoint.x}
              y1={plotTop}
              y2={plotBottom}
            />
          )}

          {chartPoints.map((point, index) => {
            const normalizedStatus = normalizeStatus(point.result.status);

            return (
              <circle
                className={`response-point ${normalizedStatus.toLowerCase()}${
                  activePointIndex === index ? " active" : ""
                }`}
                cx={point.x}
                cy={point.y}
                key={point.result.id}
                r={activePointIndex === index ? "5.5" : "2.8"}
              />
            );
          })}

          {peakPoint && peakPoint !== activePoint && (
            <g className="peak-annotation">
              <line
                x1={peakPoint.x}
                x2={peakPoint.x}
                y1={peakPoint.y - 8}
                y2={peakPoint.y - 20}
              />
              <text
                textAnchor={peakPoint.x > chartWidth * 0.8 ? "end" : "middle"}
                x={peakPoint.x}
                y={peakPoint.y - 27}
              >
                {formatCompactNumber(peakResponse, language)} ms
              </text>
            </g>
          )}
        </svg>

        {activePoint && (
          <div
            className={`response-tooltip${
              activePoint.x > chartWidth * 0.72 ? " align-right" : ""
            }${activePoint.y < 90 ? " align-below" : ""}`}
            style={{
              left: `${(activePoint.x / chartWidth) * 100}%`,
              top: `${(activePoint.y / chartHeight) * 100}%`,
            }}
          >
            <time>
              {formatDateTime(activePoint.result.checkedAt, language)}
            </time>
            <dl>
              <div>
                <dt>{t("results.responseTime")}</dt>
                <dd>{activePoint.result.responseTime} ms</dd>
              </div>
              <div>
                <dt>{t("monitor.status")}</dt>
                <dd>
                  {t(`status.${normalizeStatus(activePoint.result.status)}`)}
                </dd>
              </div>
              <div>
                <dt>{t("results.statusCode")}</dt>
                <dd>{formatValue(activePoint.result.statusCode)}</dd>
              </div>
            </dl>
          </div>
        )}
      </div>

      <div className="chart-legend" aria-hidden="true">
        {HEALTH_CATEGORIES.map((category) => (
          <span key={category.status}>
            <i className={category.status.toLowerCase()} />
            {t(category.labelKey)}
          </span>
        ))}
      </div>
    </div>
  );
}
