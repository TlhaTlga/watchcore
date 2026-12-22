import { Activity, Gauge } from "lucide-react";
import { useI18n } from "../../i18n-context";
import MonitorWorkspace from "./MonitorWorkspace";
import { StatCard } from "./DashboardUi";
import { HEALTH_CATEGORIES, normalizeStatus } from "./dashboard-utils";

export default function DashboardOverview({
  focusedMonitor,
  latestResults,
  manualScreenshot,
  monitorStats,
  monitors,
  loadingState,
  onCategorySelect,
  onCheck,
  onDelete,
  onExport,
  onMonitorClear,
  onMonitorSelect,
  onResults,
  onUpdate,
  resultsMonitorId,
  selectedCategory,
  token,
  getAuthHeaders,
}) {
  const { t } = useI18n();
  const categoryMonitors = selectedCategory
    ? monitors.filter(
        (monitor) => normalizeStatus(monitor.status) === selectedCategory,
      )
    : [];

  return (
    <>
      <section className="stats-grid">
        <StatCard
          title={t("health.total")}
          value={monitorStats.total}
          tone="cyan"
        />
        <StatCard title={t("status.UP")} value={monitorStats.up} tone="blue" />
        
        <StatCard title={t("status.DOWN")} value={monitorStats.down} tone="red" />
        <StatCard
          title={t("status.DEGRADED")}
          value={monitorStats.degraded}
          tone="amber"
        />
        <StatCard
          title={t("status.UNKNOWN")}
          value={monitorStats.unknown}
          tone="gray"
        />
      </section>

      <section className="health-overview-grid">
        <HealthDonut
          monitorStats={monitorStats}
          onCategorySelect={onCategorySelect}
          selectedCategory={selectedCategory}
        />

        <section className="panel health-summary-panel">
          <span className="eyebrow">{t("health.distribution")}</span>
          <h2>{t("health.current")}</h2>
          <p>{t("health.hint")}</p>
          <div className="health-legend">
            {HEALTH_CATEGORIES.map((category) => (
              <button
                className={selectedCategory === category.status ? "active" : ""}
                key={category.status}
                onClick={() => onCategorySelect(category.status)}
                type="button"
              >
                <span style={{ background: category.color }} />
                {t(category.labelKey)}
                <strong>{monitorStats[category.key]}</strong>
              </button>
            ))}
          </div>
        </section>
      </section>

      {selectedCategory ? (
        <MonitorWorkspace
          emptyText={t("monitor.noneStatus")}
          focusedMonitor={focusedMonitor}
          latestResults={latestResults}
          manualScreenshot={manualScreenshot}
          loadingState={loadingState}
          monitors={categoryMonitors}
          onCheck={onCheck}
          onDelete={onDelete}
          onExport={onExport}
          onMonitorClear={onMonitorClear}
          onMonitorSelect={onMonitorSelect}
          onResults={onResults}
          onUpdate={onUpdate}
          resultsMonitorId={resultsMonitorId}
          title={`${t(`status.${selectedCategory}`)} · ${t("dashboard.monitors")}`}
          token={token}
          getAuthHeaders={getAuthHeaders}
        />
      ) : (
        <section className="panel dashboard-hint-panel">
          <Gauge size={24} />
          <div>
            <h2>{t("health.explore")}</h2>
            <p>{t("health.exploreHint")}</p>
          </div>
        </section>
      )}
    </>
  );
}

function HealthDonut({ monitorStats, onCategorySelect, selectedCategory }) {
  const { t } = useI18n();
  let accumulatedPercentage = 0;

  return (
    <section className="panel health-chart-panel">
      <div className="panel-title health-chart-title">
        <div>
          <span className="eyebrow">{t("health.current")}</span>
          <h2>{t("health.distribution")}</h2>
        </div>
        <Activity size={23} />
      </div>

      <div className="health-donut-wrap">
        <svg
          aria-label={t("health.chartLabel")}
          className="health-donut"
          role="img"
          viewBox="0 0 240 240"
        >
          <circle className="donut-track" cx="120" cy="120" r="88" />
          {monitorStats.total > 0 &&
            HEALTH_CATEGORIES.map((category) => {
              const count = monitorStats[category.key];
              const percentage = (count / monitorStats.total) * 100;
              const dashOffset = -accumulatedPercentage;
              accumulatedPercentage += percentage;

              if (count === 0) {
                return null;
              }

              return (
                <circle
                  aria-label={`${t(category.labelKey)}: ${count}`}
                  className={`donut-segment${selectedCategory === category.status ? " active" : ""}`}
                  cx="120"
                  cy="120"
                  key={category.status}
                  onClick={() => onCategorySelect(category.status)}
                  onKeyDown={(event) => {
                    if (event.key === "Enter" || event.key === " ") {
                      onCategorySelect(category.status);
                    }
                  }}
                  pathLength="100"
                  r="88"
                  role="button"
                  stroke={category.color}
                  strokeDasharray={`${percentage} ${100 - percentage}`}
                  strokeDashoffset={dashOffset}
                  tabIndex="0"
                />
              );
            })}
        </svg>
        <div className="donut-center">
          <strong>{monitorStats.total}</strong>
          <span>{t("health.totalMonitors")}</span>
        </div>
      </div>
    </section>
  );
}
