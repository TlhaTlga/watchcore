import { useEffect, useMemo, useState } from "react";
import {
  Bell,
  CirclePlus,
  LayoutDashboard,
  LoaderCircle,
  LogOut,
  Monitor as MonitorIcon,
  RefreshCw,
  Search,
  Settings,
  Trash2,
  TriangleAlert,
} from "lucide-react";
import LanguageSelector from "../LanguageSelector";
import { useI18n } from "../../i18n-context";
import coreOrbitLogo from "../../assets/watchcore-core-orbit.svg";
import AddMonitorPanel from "./AddMonitorPanel";
import CommandPalette from "./CommandPalette";
import DashboardOverview from "./DashboardOverview";
import MonitorWorkspace from "./MonitorWorkspace";
import NotificationsCenter, {
  OperationsCenter,
  SettingsPanel,
} from "./OperationsCenter";
import { formatUpdateTime } from "./dashboard-utils";

//dashboard app.jsxten gelen veri ve fonksiyonları alıyor.
export default function DashboardPage({
  monitors,
  alerts,
  incidents,
  notifications,
  settings,
  monitorStats,
  latestResults,
  manualScreenshot,
  selectedMonitor,
  message,
  messageTone,
  loadingState,
  queryState,
  token,
  getAuthHeaders,
  name,
  url,
  expectedStatusCode,
  host,
  timeout,
  checkInterval,
  monitorType,
  port,
  setName,
  setHost,
  setMonitorType,
  setPort,
  setUrl,
  setExpectedStatusCode,
  setTimeoutValue,
  setCheckInterval,
  refreshMonitors,
  createMonitor,
  updateMonitor,
  checkMonitor,
  fetchLatestResults,
  exportMonitorResults,
  deleteMonitor,
  acknowledgeAlert,
  acknowledgeIncident,
  saveSettings,
  logout,
}) {
  const { language, t } = useI18n(); //çoklu dil desteği
  //dashboardın kendi stateleri
  const [activeView, setActiveView] = useState("dashboard");
  const [selectedCategory, setSelectedCategory] = useState(null);
  const [focusedMonitorId, setFocusedMonitorId] = useState(null);
  const [pendingDeleteMonitor, setPendingDeleteMonitor] = useState(null);
  const [commandPaletteOpen, setCommandPaletteOpen] = useState(false);

  const focusedMonitor = useMemo(
    () => monitors.find((monitor) => monitor.id === focusedMonitorId) || null,
    [focusedMonitorId, monitors],
  );

  //side bar menu butonlarını veri olarak tanımlar.
  const navigationItems = [
    { icon: LayoutDashboard, id: "dashboard", label: t("dashboard.dashboard") },
    { icon: MonitorIcon, id: "monitors", label: t("dashboard.monitors") },
    { icon: CirclePlus, id: "add-monitor", label: t("dashboard.addMonitor") },
    { icon: TriangleAlert, id: "alerts", label: t("dashboard.alerts") },
    { icon: Bell, id: "notifications", label: t("dashboard.notifications") },
    { icon: Settings, id: "settings", label: t("dashboard.settings") },
  ];

  const viewCopy = {
    dashboard: {
      eyebrow: t("view.dashboard.eyebrow"),
      title: t("view.dashboard.title"),
      description: t("view.dashboard.description"),
    },
    monitors: {
      eyebrow: t("view.monitors.eyebrow"),
      title: t("view.monitors.title"),
      description: t("view.monitors.description"),
    },
    "add-monitor": {
      eyebrow: t("view.add.eyebrow"),
      title: t("view.add.title"),
      description: t("view.add.description"),
    },
    alerts: {
      eyebrow: t("view.alerts.eyebrow"),
      title: t("view.alerts.title"),
      description: t("view.alerts.description"),
    },
    notifications: {
      eyebrow: t("view.notifications.eyebrow"),
      title: t("view.notifications.title"),
      description: t("view.notifications.description"),
    },
    settings: {
      eyebrow: t("view.settings.eyebrow"),
      title: t("view.settings.title"),
      description: t("view.settings.description"),
    },
  };

  function navigate(view) {
    setActiveView(view);
    setSelectedCategory(null);
    setFocusedMonitorId(null);
  }

  function selectCategory(status) {
    setActiveView("dashboard");
    setSelectedCategory(status);
    setFocusedMonitorId(null);
  }

  function selectMonitor(monitorId) {
    setFocusedMonitorId(monitorId);
  }

  function selectMonitorFromCommand(monitorId) {
    setActiveView("monitors");
    setSelectedCategory(null);
    setFocusedMonitorId(monitorId);
  }

  function clearFocusedMonitor() {
    setFocusedMonitorId(null);
  }

  function requestDelete(monitor) {
    setPendingDeleteMonitor(monitor);
  }

  async function confirmDelete() {
    if (!pendingDeleteMonitor) {
      return;
    }

    const deleted = await deleteMonitor(pendingDeleteMonitor.id);

    if (deleted) {
      setFocusedMonitorId(null);
      setPendingDeleteMonitor(null);
    }
  }

  const currentCopy = viewCopy[activeView];

  useEffect(() => {
    if (!pendingDeleteMonitor) {
      return undefined;
    }

    function handleEscape(event) {
      if (event.key === "Escape") {
        setPendingDeleteMonitor(null);
      }
    }

    window.addEventListener("keydown", handleEscape);
    return () => window.removeEventListener("keydown", handleEscape);
  }, [pendingDeleteMonitor]);

  useEffect(() => {
    function handleCommandShortcut(event) {
      if (
        (event.metaKey || event.ctrlKey) &&
        event.key.toLowerCase() === "k" &&
        !pendingDeleteMonitor
      ) {
        event.preventDefault();
        setCommandPaletteOpen((current) => !current);
      }
    }

    window.addEventListener("keydown", handleCommandShortcut);
    return () => window.removeEventListener("keydown", handleCommandShortcut);
  }, [pendingDeleteMonitor]);
  //dashboard açıkken klavye kısa yollarını dinler
  useEffect(() => {
    function handleDashboardShortcut(event) {
      const target = event.target;
      const isTyping =
        target instanceof HTMLElement &&
        (target.isContentEditable ||
          ["INPUT", "SELECT", "TEXTAREA"].includes(target.tagName));

      if (
        commandPaletteOpen ||
        isTyping ||
        event.metaKey ||
        event.ctrlKey ||
        event.altKey
      ) {
        return;
      }

      if (event.key === "Escape" && focusedMonitorId && !pendingDeleteMonitor) {
        setFocusedMonitorId(null);
        return;
      }

      if (
        event.key.toLowerCase() === "r" &&
        focusedMonitor &&
        loadingState.checkingId !== focusedMonitor.id &&
        !pendingDeleteMonitor
      ) {
        event.preventDefault();
        checkMonitor(focusedMonitor.id);
      }
    }

    window.addEventListener("keydown", handleDashboardShortcut);
    return () => window.removeEventListener("keydown", handleDashboardShortcut);
  }, [
    checkMonitor,
    commandPaletteOpen,
    focusedMonitor,
    focusedMonitorId,
    loadingState.checkingId,
    pendingDeleteMonitor,
  ]);

  return (
    <main className="dashboard-shell">
      <aside className="sidebar">
        <div className="brand-mark dashboard-brand">
          <img alt="" aria-hidden="true" src={coreOrbitLogo} />
          <span>WATCHCORE</span>
        </div>
        <LanguageSelector />

        <nav aria-label={t("dashboard.navigation")}>
          {navigationItems.map(({ icon: Icon, id, label }) => (
            <button
              aria-current={activeView === id ? "page" : undefined}
              className={`sidebar-link${activeView === id ? " active" : ""}`}
              key={id}
              onClick={() => navigate(id)}
              type="button"
            >
              <Icon size={18} />
              <span>{label}</span>
            </button>
          ))}
        </nav>

        <button className="logout-button" onClick={logout}>
          <LogOut size={17} /> {t("dashboard.logout")}
        </button>
      </aside>

      <section className="dashboard-content">
        <header className="dashboard-header">
          <div>
            <span className="eyebrow">{currentCopy.eyebrow}</span>
            <h1>{currentCopy.title}</h1>
            <p>{currentCopy.description}</p>
          </div>

          <div className="dashboard-header-actions">
            <button
              aria-keyshortcuts="Meta+K Control+K"
              className="command-trigger"
              onClick={() => setCommandPaletteOpen(true)}
              type="button"
            >
              <Search size={15} />
              <span>{t("command.quickSearch")}</span>
              <kbd>⌘K</kbd>
            </button>

            <div
              className={`freshness-indicator${
                queryState.isError
                  ? " error"
                  : queryState.isFetching
                    ? " syncing"
                    : ""
              }`}
              role="status"
            >
              <span />
              {queryState.isError
                ? t("common.syncError")
                : queryState.isFetching
                  ? t("common.syncing")
                  : formatUpdateTime(queryState.dataUpdatedAt, language, t)}
            </div>

            <button
              className="refresh-button"
              disabled={loadingState.monitorsFetching}
              onClick={refreshMonitors}
            >
              {loadingState.monitorsFetching ? (
                <LoaderCircle className="loading-spinner" size={18} />
              ) : (
                <RefreshCw size={18} />
              )}
              {loadingState.monitorsFetching
                ? t("common.loading")
                : t("common.refresh")}
            </button>
          </div>
        </header>

        {message && (
          <div
            aria-live="polite"
            className={`dashboard-message ${messageTone}`}
            role="status"
          >
            <span />
            {message}
          </div>
        )}

        {activeView === "dashboard" && (
          <DashboardOverview
            focusedMonitor={focusedMonitor}
            latestResults={latestResults}
            manualScreenshot={manualScreenshot}
            monitorStats={monitorStats}
            monitors={monitors}
            loadingState={loadingState}
            onCategorySelect={selectCategory}
            onCheck={checkMonitor}
            onDelete={requestDelete}
            onExport={exportMonitorResults}
            onMonitorClear={clearFocusedMonitor}
            onMonitorSelect={selectMonitor}
            onResults={fetchLatestResults}
            onUpdate={updateMonitor}
            resultsMonitorId={selectedMonitor}
            selectedCategory={selectedCategory}
            token={token}
            getAuthHeaders={getAuthHeaders}
          />
        )}

        {activeView === "monitors" && (
          <MonitorWorkspace
            focusedMonitor={focusedMonitor}
            latestResults={latestResults}
            manualScreenshot={manualScreenshot}
            loadingState={loadingState}
            monitors={monitors}
            onCheck={checkMonitor}
            onDelete={requestDelete}
            onExport={exportMonitorResults}
            onMonitorClear={clearFocusedMonitor}
            onMonitorSelect={selectMonitor}
            onResults={fetchLatestResults}
            onUpdate={updateMonitor}
            resultsMonitorId={selectedMonitor}
            title={t("monitor.all")}
            token={token}
            getAuthHeaders={getAuthHeaders}
          />
        )}

        {activeView === "add-monitor" && (
          <AddMonitorPanel
            checkInterval={checkInterval}
            createMonitor={createMonitor}
            expectedStatusCode={expectedStatusCode}
            host={host}
            name={name}
            monitorType={monitorType}
            port={port}
            setCheckInterval={setCheckInterval}
            setExpectedStatusCode={setExpectedStatusCode}
            setHost={setHost}
            setMonitorType={setMonitorType}
            setName={setName}
            setPort={setPort}
            setTimeoutValue={setTimeoutValue}
            setUrl={setUrl}
            timeout={timeout}
            url={url}
            submitting={loadingState.create}
          />
        )}

        {activeView === "alerts" && (
          <OperationsCenter
            alerts={alerts}
            incidents={incidents}
            loading={queryState.alertsLoading || queryState.incidentsLoading}
            loadingState={loadingState}
            onAcknowledgeAlert={acknowledgeAlert}
            onAcknowledgeIncident={acknowledgeIncident}
            token={token}
            getAuthHeaders={getAuthHeaders}
          />
        )}

        {activeView === "notifications" && (
          <NotificationsCenter
            loading={queryState.notificationsLoading}
            notifications={notifications}
          />
        )}

        {activeView === "settings" && (
          <SettingsPanel
            key={
              settings
                ? `${settings.notificationEmail}-${settings.alertThreshold}-${settings.emailNotificationsEnabled}-${settings.dailyReportEnabled}-${settings.timezone}`
                : "settings-loading"
            }
            loading={queryState.settingsLoading}
            onSave={saveSettings}
            saving={loadingState.savingSettings}
            settings={settings}
          />
        )}
      </section>

      {commandPaletteOpen && (
        <CommandPalette
          navigationItems={navigationItems}
          monitors={monitors}
          onClose={() => setCommandPaletteOpen(false)}
          onMonitorSelect={selectMonitorFromCommand}
          onNavigate={navigate}
        />
      )}

      {pendingDeleteMonitor && (
        <div
          aria-labelledby="delete-dialog-title"
          aria-modal="true"
          className="dialog-backdrop"
          role="dialog"
        >
          <section className="confirmation-dialog">
            <span className="eyebrow">{t("delete.eyebrow")}</span>
            <h2 id="delete-dialog-title">{t("delete.title")}</h2>
            <p>
              {t("delete.description", { name: pendingDeleteMonitor.name })}
            </p>
            <div className="confirmation-actions">
              <button
                disabled={loadingState.deletingId === pendingDeleteMonitor.id}
                onClick={() => setPendingDeleteMonitor(null)}
                type="button"
              >
                {t("common.cancel")}
              </button>
              <button
                className="confirm-delete-button"
                disabled={loadingState.deletingId === pendingDeleteMonitor.id}
                onClick={confirmDelete}
                type="button"
              >
                {loadingState.deletingId === pendingDeleteMonitor.id ? (
                  <LoaderCircle className="loading-spinner" size={16} />
                ) : (
                  <Trash2 size={16} />
                )}
                {t("detail.deleteMonitor")}
              </button>
            </div>
          </section>
        </div>
      )}
    </main>
  );
}
