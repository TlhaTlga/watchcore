import { useMemo, useState } from "react";
import {
  ChevronRight,
  Download,
  History,
  LoaderCircle,
  Monitor as MonitorIcon,
  Pencil,
  PlayCircle,
  Search,
  Trash2,
  TriangleAlert,
  X,
} from "lucide-react";
import { useI18n } from "../../i18n-context";
import ResultsTable from "./ResultsTable";
import UpdateMonitorDialog from "./UpdateMonitorDialog";
import ServerAgentPanel from "./ServerAgentPanel";
import {
  MonitorListSkeleton,
  ResultsSkeleton,
  StatusBadge,
} from "./DashboardUi";
import {
  formatDateTime,
  formatValue,
  normalizeStatus,
} from "./dashboard-utils";

export default function MonitorWorkspace({
  emptyText,
  focusedMonitor,
  latestResults,
  manualScreenshot,
  loadingState,
  monitors,
  onCheck,
  onDelete,
  onExport,
  onMonitorClear,
  onMonitorSelect,
  onResults,
  onUpdate,
  resultsMonitorId,
  title,
  token,
  getAuthHeaders,
}) {
  const { language, t } = useI18n();
  const [protocolFilter, setProtocolFilter] = useState("ALL");
  const [searchQuery, setSearchQuery] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [editingMonitor, setEditingMonitor] = useState(null);
  const protocolOptions = useMemo(
    () =>
      [
        ...new Set( //tekrar eden değerleri tekilleştirir
          monitors
            .map((monitor) =>
              monitor.monitorType
                ? String(monitor.monitorType).toUpperCase()
                : null,
            )
            .filter(Boolean), //olumsuz ve boş değerleri listeden çıkartır.
        ),
      ].sort(),
    [monitors],
  );
  //monitor listelerini 3 kritere göre filtreler. Durum, protokol ve arma kelimesine göre.
  const filteredMonitors = useMemo(() => {
    const normalizedQuery = searchQuery.trim().toLowerCase();

    return monitors.filter((monitor) => {
      const statusMatches =
        statusFilter === "ALL" ||
        normalizeStatus(monitor.status) === statusFilter;
      const protocolMatches =
        protocolFilter === "ALL" ||
        String(monitor.monitorType || "").toUpperCase() === protocolFilter;
      const searchMatches =
        normalizedQuery.length === 0 ||
        [monitor.name, monitor.url, monitor.host]
          .filter(Boolean)
          .some((value) =>
            String(value).toLowerCase().includes(normalizedQuery),
          );

      return statusMatches && protocolMatches && searchMatches;
    });
  }, [monitors, protocolFilter, searchQuery, statusFilter]);
  const filtersActive =
    searchQuery.trim().length > 0 || //arama kutusunda gerçekten metin var mı?
    statusFilter !== "ALL" || //all status filtresi yok
    protocolFilter !== "ALL"; //all protocol filtresi yok
  const monitorScreenshot =
    manualScreenshot?.monitorId === focusedMonitor?.id
      ? manualScreenshot
      : null;

  function clearFilters() {
    setSearchQuery("");
    setStatusFilter("ALL");
    setProtocolFilter("ALL");
  }

  return (
    <section className="monitor-workspace">
      <div className="monitor-workspace-grid">
        <section className="panel monitors-panel">
          <div className="panel-title">
            <div>
              <span className="eyebrow">{t("monitor.liveTargets")}</span>
              <h2>{title}</h2>
            </div>
            <MonitorIcon size={21} />
          </div>

          <div className="monitor-toolbar">
            <label className="monitor-search">
              <Search size={15} />
              <input
                aria-label={t("monitor.searchLabel")}
                onChange={(event) => setSearchQuery(event.target.value)}
                placeholder={t("monitor.search")}
                type="search"
                value={searchQuery}
              />
            </label>

            <div className="monitor-filters">
              <label>
                <span>{t("monitor.status")}</span>
                <select
                  onChange={(event) => setStatusFilter(event.target.value)}
                  value={statusFilter}
                >
                  <option value="ALL">{t("monitor.allOption")}</option>
                  <option value="UP">{t("status.UP")}</option>
                  <option value="DOWN">{t("status.DOWN")}</option>
                  <option value="DEGRADED">{t("status.DEGRADED")}</option>
                  <option value="UNKNOWN">{t("status.UNKNOWN")}</option>
                </select>
              </label>

              <label>
                <span>{t("monitor.protocol")}</span>
                <select
                  disabled={protocolOptions.length === 0}
                  onChange={(event) => setProtocolFilter(event.target.value)}
                  value={protocolFilter}
                >
                  <option value="ALL">{t("monitor.allOption")}</option>
                  {protocolOptions.map((protocol) => (
                    <option key={protocol} value={protocol}>
                      {protocol}
                    </option>
                  ))}
                </select>
              </label>
            </div>

            <div className="monitor-toolbar-meta">
              <span>
                {t("monitor.targets", {
                  total: monitors.length,
                  visible: filteredMonitors.length,
                })}
              </span>
              {filtersActive && (
                <button onClick={clearFilters} type="button">
                  {t("monitor.clearFilters")}
                </button>
              )}
            </div>
          </div>

          {loadingState.monitors ? (
            <MonitorListSkeleton />
          ) : monitors.length === 0 ? (
            <p className="empty-state">{emptyText || t("monitor.none")}</p>
          ) : filteredMonitors.length === 0 ? (
            <div className="empty-filter-state">
              <Search size={22} />
              <h3>{t("monitor.noMatch")}</h3>
              <p>{t("monitor.noMatchHint")}</p>
              <button onClick={clearFilters} type="button">
                {t("monitor.clearFilters")}
              </button>
            </div>
          ) : (
            <div className="monitor-table">
              {filteredMonitors.map((monitor) => (
                <button
                  className={`monitor-row${focusedMonitor?.id === monitor.id ? " selected" : ""}`}
                  key={monitor.id}
                  onClick={() => onMonitorSelect(monitor.id)}
                  type="button"
                >
                  <div className="monitor-main">
                    <StatusBadge status={monitor.status} />
                    <div>
                      <h3>{monitor.name}</h3>
                      <p>
                        {monitor.url ||
                          monitor.host ||
                          t("monitor.targetMissing")}
                      </p>
                      <small>
                        {t("monitor.lastChecked", {
                          value: formatDateTime(
                            monitor.lastCheckedAt,
                            language,
                          ),
                        })}
                      </small>
                    </div>
                  </div>
                  <ChevronRight size={18} />
                </button>
              ))}
            </div>
          )}
        </section>

        <MonitorDetailPanel
          loadingState={loadingState}
          monitor={focusedMonitor}
          onCheck={onCheck}
          onDelete={onDelete}
          onExport={onExport}
          onClose={onMonitorClear}
          onResults={onResults}
          onUpdate={() => setEditingMonitor(focusedMonitor)}
          token={token}
          getAuthHeaders={getAuthHeaders}
        />
      </div>

      {loadingState.resultsId === focusedMonitor?.id ? (
        <ResultsSkeleton />
      ) : resultsMonitorId === focusedMonitor?.id ? (
        <ResultsTable latestResults={latestResults} />
      ) : null}

      {focusedMonitor && monitorScreenshot && (
        <section
          aria-live="polite"
          className={`manual-screenshot ${String(
            monitorScreenshot.status,
          ).toLowerCase()}`}
        >
          <div className="manual-screenshot-heading">
            <div>
              <span className="eyebrow">{t("screenshot.eyebrow")}</span>
              <h3>{t("screenshot.title")}</h3>
            </div>
            <span>{t(`screenshot.status.${monitorScreenshot.status}`)}</span>
          </div>

          {monitorScreenshot.status === "PROCESSING" && (
            <div className="manual-screenshot-state">
              <LoaderCircle className="loading-spinner" size={21} />
              <p>{t("screenshot.processing")}</p>
            </div>
          )}

          {monitorScreenshot.status === "READY" &&
            (monitorScreenshot.imageUrl ? (
              <figure>
                <a
                  href={monitorScreenshot.imageUrl}
                  rel="noreferrer"
                  target="_blank"
                >
                  <img
                    alt={t("screenshot.alt", { name: focusedMonitor.name })}
                    src={monitorScreenshot.imageUrl}
                  />
                </a>
                <figcaption>
                  {t("screenshot.capturedAt", {
                    value: formatDateTime(
                      monitorScreenshot.capturedAt,
                      language,
                    ),
                  })}
                </figcaption>
              </figure>
            ) : (
              <div className="manual-screenshot-state">
                <LoaderCircle className="loading-spinner" size={21} />
                <p>{t("screenshot.loadingImage")}</p>
              </div>
            ))}

          {monitorScreenshot.status === "FAILED" && (
            <div className="manual-screenshot-state error">
              <TriangleAlert size={21} />
              <p>
                {monitorScreenshot.errorMessage ||
                  t("screenshot.captureFailed")}
              </p>
            </div>
          )}
        </section>
      )}

      {editingMonitor && (
        <UpdateMonitorDialog
          key={editingMonitor.id}
          monitor={editingMonitor}
          onClose={() => setEditingMonitor(null)}
          onSave={onUpdate}
          saving={loadingState.updatingId === editingMonitor.id}
        />
      )}
    </section>
  );
}

function MonitorDetailPanel({
  loadingState,
  monitor,
  onCheck,
  onDelete,
  onExport,
  onClose,
  onResults,
  onUpdate,
  token,
  getAuthHeaders,
}) {
  const { language, t } = useI18n();
  if (!monitor) {
    return (
      <section className="panel monitor-detail-panel empty-detail">
        <MonitorIcon size={30} />
        <h2>{t("detail.select")}</h2>
        <p>{t("detail.selectHint")}</p>
      </section>
    );
  }

  const details = [
    [t("detail.id"), monitor.id],
    [t("detail.type"), monitor.monitorType],
    [t("detail.url"), monitor.url],
    [t("detail.host"), monitor.host],
    [t("detail.port"), monitor.port],
    [t("detail.method"), monitor.requestMethod],
    [t("detail.expectedStatus"), monitor.expectedStatusCode],
    [t("detail.timeout"), monitor.timeout],
    [t("detail.interval"), monitor.checkInterval],
    [t("detail.lastChecked"), formatDateTime(monitor.lastCheckedAt, language)],
    [t("detail.description"), monitor.description],
  ].filter(
    ([, value]) => value !== null && value !== undefined && value !== "",
  );

  return (
    <section className="panel monitor-detail-panel">
      <div className="detail-heading">
        <div>
          <span className="eyebrow">{t("detail.title")}</span>
          <h2>{monitor.name}</h2>
        </div>
        <div className="detail-heading-actions">
          <StatusBadge status={monitor.status} compact />
          <button
            aria-label={t("common.close")}
            aria-keyshortcuts="Escape"
            className="close-detail-button"
            onClick={onClose}
            title={`${t("common.close")} (Esc)`}
            type="button"
          >
            <X size={16} />
          </button>
        </div>
      </div>

      <dl className="monitor-detail-list">
        {details.map(([label, value]) => (
          <div key={label}>
            <dt>{label}</dt>
            <dd>{formatValue(value)}</dd>
          </div>
        ))}
      </dl>

      {monitor.monitorType === "SERVER" && (
        <ServerAgentPanel
          getAuthHeaders={getAuthHeaders}
          monitor={monitor}
          token={token}
        />
      )}

      <div className="detail-actions">
        <div className="detail-action-group">
          <button
            aria-keyshortcuts="R"
            className="primary-detail-action"
            disabled={loadingState.checkingId === monitor.id}
            onClick={() => onCheck(monitor.id)}
          >
            {loadingState.checkingId === monitor.id ? (
              <LoaderCircle className="loading-spinner" size={17} />
            ) : (
              <PlayCircle size={17} />
            )}
            {loadingState.checkingId === monitor.id
              ? t("detail.checking")
              : t("detail.manualCheck")}
            <kbd>R</kbd>
          </button>
          <button
            disabled={loadingState.updatingId === monitor.id}
            onClick={onUpdate}
          >
            <Pencil size={17} /> {t("detail.update")}
          </button>
          <button
            disabled={loadingState.resultsId === monitor.id}
            onClick={() => onResults(monitor.id)}
          >
            {loadingState.resultsId === monitor.id ? (
              <LoaderCircle className="loading-spinner" size={17} />
            ) : (
              <History size={17} />
            )}
            {loadingState.resultsId === monitor.id
              ? t("detail.loadingResults")
              : t("detail.viewResults")}
          </button>
        </div>

        <div className="detail-action-group detail-export-group">
          <button
            className="export-detail-action"
            disabled={loadingState.exportingId === monitor.id}
            onClick={() => onExport(monitor, "csv")}
          >
            {loadingState.exportingId === monitor.id &&
            loadingState.exportFormat === "csv" ? (
              <LoaderCircle className="loading-spinner" size={17} />
            ) : (
              <Download size={17} />
            )}
            {t("detail.exportCsv")}
          </button>
          <button
            className="export-detail-action"
            disabled={loadingState.exportingId === monitor.id}
            onClick={() => onExport(monitor, "json")}
          >
            {loadingState.exportingId === monitor.id &&
            loadingState.exportFormat === "json" ? (
              <LoaderCircle className="loading-spinner" size={17} />
            ) : (
              <Download size={17} />
            )}
            {t("detail.exportJson")}
          </button>
        </div>

        <button
          className="delete-detail-action"
          disabled={loadingState.deletingId === monitor.id}
          onClick={() => onDelete(monitor)}
        >
          <Trash2 size={17} /> {t("common.delete")}
        </button>
      </div>
    </section>
  );
}
