import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { BellRing, CheckCircle2, Clock3, Inbox, LoaderCircle, MailCheck, ShieldAlert, TriangleAlert } from "lucide-react";
import { API_BASE_URL, parseApiResponse } from "../../api/client";
import { useI18n } from "../../i18n-context";
import { EmptyDashboardView } from "./DashboardUi";
import { formatDateTime, formatReason, normalizeStatus } from "./dashboard-utils";

export function OperationsCenter({
  alerts,
  incidents,
  loading,
  loadingState,
  onAcknowledgeAlert,
  onAcknowledgeIncident,
  token,
  getAuthHeaders,
}) {
  const { language, t } = useI18n();
  const [signalType, setSignalType] = useState("incidents");
  const [selectedId, setSelectedId] = useState(null);
  const records = signalType === "incidents" ? incidents : alerts;
  const selectedRecord =
    records.find((record) => record.id === selectedId) || records[0] || null;
  const selectedIncidentId =
    signalType === "incidents" ? selectedRecord?.id : null;

  const incidentEventsQuery = useQuery({
    enabled: Boolean(token && selectedIncidentId),
    queryKey: ["incident-events", token, selectedIncidentId],
    queryFn: async () => {
      const response = await fetch(
        `${API_BASE_URL}/incidents/${selectedIncidentId}/events`,
        {
          headers: getAuthHeaders(),
        },
      );

      return parseApiResponse(response, t("notice.incidentEventsFailed"));
    },
    staleTime: 10 * 1000,
  });

  const openIncidents = incidents.filter(
    (incident) => incident.status === "OPEN",
  ).length;
  const openAlerts = alerts.filter((alert) => alert.status === "OPEN").length;
  const criticalSignals =
    incidents.filter(
      (incident) =>
        incident.status === "OPEN" && incident.severity === "CRITICAL",
    ).length +
    alerts.filter(
      (alert) => alert.status === "OPEN" && alert.severity === "CRITICAL",
    ).length;

  function switchSignalType(type) {
    setSignalType(type);
    setSelectedId(null);
  }

  if (loading) {
    return <OperationsSkeleton />;
  }

  return (
    <section className="operations-center">
      <div className="operations-summary" aria-label={t("operations.summary")}>
        <article>
          <span>{t("operations.openIncidents")}</span>
          <strong>{openIncidents}</strong>
        </article>
        <article>
          <span>{t("operations.openAlerts")}</span>
          <strong>{openAlerts}</strong>
        </article>
        <article>
          <span>{t("operations.critical")}</span>
          <strong>{criticalSignals}</strong>
        </article>
        <article>
          <span>{t("operations.totalHistory")}</span>
          <strong>{incidents.length + alerts.length}</strong>
        </article>
      </div>

      <div className="operations-toolbar">
        <div className="signal-tabs" role="tablist">
          <button
            aria-selected={signalType === "incidents"}
            className={signalType === "incidents" ? "active" : ""}
            onClick={() => switchSignalType("incidents")}
            role="tab"
            type="button"
          >
            <ShieldAlert size={15} />
            {t("operations.incidents")}
            <span>{incidents.length}</span>
          </button>
          <button
            aria-selected={signalType === "alerts"}
            className={signalType === "alerts" ? "active" : ""}
            onClick={() => switchSignalType("alerts")}
            role="tab"
            type="button"
          >
            <TriangleAlert size={15} />
            {t("operations.alerts")}
            <span>{alerts.length}</span>
          </button>
        </div>
        <p>{t(`operations.${signalType}Hint`)}</p>
      </div>

      {records.length === 0 ? (
        <EmptyDashboardView
          icon={CheckCircle2}
          text={t(`operations.empty.${signalType}Text`)}
          title={t(`operations.empty.${signalType}`)}
        />
      ) : (
        <div className="operations-grid">
          <div className="signal-list" role="list">
            {records.map((record) => (
              <button
                className={`signal-row${
                  selectedRecord?.id === record.id ? " active" : ""
                }`}
                key={record.id}
                onClick={() => setSelectedId(record.id)}
                role="listitem"
                type="button"
              >
                <span
                  className={`severity-marker ${String(
                    record.severity || "LOW",
                  ).toLowerCase()}`}
                />
                <span className="signal-row-copy">
                  <strong>{record.monitorName}</strong>
                  <span>{record.title || record.summary || record.incidentType}</span>
                  <small>
                    {formatDateTime(
                      record.lastSeenAt || record.openedAt,
                      language,
                    )}
                  </small>
                </span>
                <span className={`signal-state ${record.status.toLowerCase()}`}>
                  {t(`operations.status.${record.status}`)}
                </span>
              </button>
            ))}
          </div>

          {signalType === "incidents" ? (
            <IncidentDetail
              events={incidentEventsQuery.data || []}
              eventsLoading={incidentEventsQuery.isPending}
              incident={selectedRecord}
              loading={
                loadingState.acknowledgingIncidentId === selectedRecord?.id
              }
              onAcknowledge={onAcknowledgeIncident}
            />
          ) : (
            <AlertDetail
              alert={selectedRecord}
              loading={loadingState.acknowledgingAlertId === selectedRecord?.id}
              onAcknowledge={onAcknowledgeAlert}
            />
          )}
        </div>
      )}
    </section>
  );
}

function IncidentDetail({
  events,
  eventsLoading,
  incident,
  loading,
  onAcknowledge,
}) {
  const { language, t } = useI18n();
  if (!incident) {
    return null;
  }

  return (
    <article className="signal-detail">
      <div className="signal-detail-heading">
        <div>
          <span className="eyebrow">{t("incident.detail")}</span>
          <h2>{incident.monitorName}</h2>
        </div>
        <span className={`signal-state ${incident.status.toLowerCase()}`}>
          {t(`operations.status.${incident.status}`)}
        </span>
      </div>

      <p className="signal-summary">
        {incident.summary || t(`incident.type.${incident.incidentType}`)}
      </p>

      <dl className="signal-metadata">
        <div>
          <dt>{t("incident.type")}</dt>
          <dd>{t(`incident.type.${incident.incidentType}`)}</dd>
        </div>
        <div>
          <dt>{t("incident.severity")}</dt>
          <dd>{t(`severity.${incident.severity}`)}</dd>
        </div>
        <div>
          <dt>{t("incident.occurrences")}</dt>
          <dd>{incident.occurrenceCount}</dd>
        </div>
        <div>
          <dt>{t("incident.startedAt")}</dt>
          <dd>{formatDateTime(incident.startedAt, language)}</dd>
        </div>
      </dl>

      {incident.reasons?.length > 0 && (
        <div className="reason-cloud">
          <span>{t("incident.detectedSignals")}</span>
          <div>
            {incident.reasons.map((reason) => (
              <code key={reason}>{formatReason(reason, t)}</code>
            ))}
          </div>
        </div>
      )}

      <div className="timeline-heading">
        <div>
          <span>{t("incident.timeline")}</span>
          <small>{t("incident.timelineHint")}</small>
        </div>
        {!incident.acknowledged && (
          <button
            disabled={loading}
            onClick={() => onAcknowledge(incident.id)}
            type="button"
          >
            {loading ? (
              <LoaderCircle className="loading-spinner" size={15} />
            ) : (
              <CheckCircle2 size={15} />
            )}
            {t("operations.acknowledge")}
          </button>
        )}
      </div>

      {eventsLoading ? (
        <div className="timeline-loading">
          <LoaderCircle className="loading-spinner" size={18} />
          {t("incident.loadingTimeline")}
        </div>
      ) : (
        <ol className="incident-timeline">
          {events.map((event) => (
            <li key={event.id}>
              <span
                className={`timeline-dot ${event.observedStatus.toLowerCase()}`}
              />
              <div>
                <strong>{t(`incident.event.${event.eventType}`)}</strong>
                <p>
                  {t(`status.${normalizeStatus(event.observedStatus)}`)}
                  {event.anomalyScore != null
                    ? ` · ${t("incident.score", {
                        value: Number(event.anomalyScore).toFixed(1),
                      })}`
                    : ""}
                </p>
                <time>{formatDateTime(event.observedAt, language)}</time>
              </div>
            </li>
          ))}
        </ol>
      )}
    </article>
  );
}

function AlertDetail({ alert, loading, onAcknowledge }) {
  const { language, t } = useI18n();
  if (!alert) {
    return null;
  }

  return (
    <article className="signal-detail">
      <div className="signal-detail-heading">
        <div>
          <span className="eyebrow">{t("alert.detail")}</span>
          <h2>{alert.title}</h2>
        </div>
        <span className={`signal-state ${alert.status.toLowerCase()}`}>
          {t(`operations.status.${alert.status}`)}
        </span>
      </div>
      <p className="signal-summary">{alert.message}</p>
      <dl className="signal-metadata">
        <div>
          <dt>{t("alert.monitor")}</dt>
          <dd>{alert.monitorName}</dd>
        </div>
        <div>
          <dt>{t("alert.type")}</dt>
          <dd>{t(`alert.type.${alert.alertType}`)}</dd>
        </div>
        <div>
          <dt>{t("incident.severity")}</dt>
          <dd>{t(`severity.${alert.severity}`)}</dd>
        </div>
        <div>
          <dt>{t("alert.openedAt")}</dt>
          <dd>{formatDateTime(alert.openedAt, language)}</dd>
        </div>
      </dl>
      <div className="alert-resolution">
        <span>
          {alert.acknowledged
            ? t("operations.acknowledged")
            : t("operations.awaitingAcknowledgement")}
        </span>
        {!alert.acknowledged && (
          <button
            disabled={loading}
            onClick={() => onAcknowledge(alert.id)}
            type="button"
          >
            {loading ? (
              <LoaderCircle className="loading-spinner" size={15} />
            ) : (
              <CheckCircle2 size={15} />
            )}
            {t("operations.acknowledge")}
          </button>
        )}
      </div>
    </article>
  );
}

function NotificationsCenter({ loading, notifications }) {
  const { language, t } = useI18n();
  const sentCount = notifications.filter(
    (notification) => notification.status === "SENT",
  ).length;
  const pendingCount = notifications.filter((notification) =>
    ["PENDING", "PROCESSING", "RETRY_SCHEDULED"].includes(notification.status),
  ).length;
  const failedCount = notifications.filter(
    (notification) => notification.status === "FAILED",
  ).length;

  if (loading) {
    return <OperationsSkeleton />;
  }

  return (
    <section className="notifications-center">
      <div className="delivery-summary">
        <article>
          <MailCheck size={18} />
          <span>{t("notifications.delivered")}</span>
          <strong>{sentCount}</strong>
        </article>
        <article>
          <Clock3 size={18} />
          <span>{t("notifications.inQueue")}</span>
          <strong>{pendingCount}</strong>
        </article>
        <article>
          <TriangleAlert size={18} />
          <span>{t("notifications.failed")}</span>
          <strong>{failedCount}</strong>
        </article>
      </div>

      {notifications.length === 0 ? (
        <EmptyDashboardView
          icon={Inbox}
          text={t("notifications.emptyText")}
          title={t("notifications.empty")}
        />
      ) : (
        <div className="delivery-list">
          <div className="delivery-list-heading">
            <span>{t("notifications.history")}</span>
            <small>
              {t("notifications.records", { count: notifications.length })}
            </small>
          </div>
          {notifications.map((notification) => (
            <article className="delivery-row" key={notification.id}>
              <span
                className={`delivery-icon ${notification.status.toLowerCase()}`}
              >
                <BellRing size={16} />
              </span>
              <div>
                <strong>{notification.monitorName}</strong>
                <span>
                  {t(`notification.type.${notification.notificationType}`)}
                </span>
                <small>{notification.recipient}</small>
              </div>
              <div className="delivery-attempt">
                <span>
                  {t("notifications.attempt", {
                    current: notification.attemptCount,
                    total: notification.maxAttempts,
                  })}
                </span>
                <time>
                  {formatDateTime(
                    notification.sentAt || notification.createdAt,
                    language,
                  )}
                </time>
              </div>
              <span
                className={`delivery-status ${notification.status.toLowerCase()}`}
              >
                {t(`notification.status.${notification.status}`)}
              </span>
              {notification.errorMessage && (
                <p className="delivery-error">{notification.errorMessage}</p>
              )}
            </article>
          ))}
        </div>
      )}
    </section>
  );
}

export function SettingsPanel({ loading, onSave, saving, settings }) {
  const { t } = useI18n();
  const [form, setForm] = useState(() => ({
    emailNotificationsEnabled: settings?.emailNotificationsEnabled ?? true,
    dailyReportEnabled: settings?.dailyReportEnabled ?? false,
    alertThreshold: settings?.alertThreshold || "MEDIUM",
    notificationEmail: settings?.notificationEmail || "",
    timezone: settings?.timezone || "Europe/Istanbul",
  }));

  function updateField(field, value) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  async function submit(event) {
    event.preventDefault();
    await onSave(form);
  }

  if (loading) {
    return <OperationsSkeleton />;
  }

  return (
    <form className="settings-panel" onSubmit={submit}>
      <section className="settings-section">
        <div>
          <span className="eyebrow">{t("settings.deliveryEyebrow")}</span>
          <h2>{t("settings.deliveryTitle")}</h2>
          <p>{t("settings.deliveryText")}</p>
        </div>
        <div className="settings-controls">
          <label className="toggle-row">
            <span>
              <strong>{t("settings.emailNotifications")}</strong>
              <small>{t("settings.emailNotificationsText")}</small>
            </span>
            <input
              checked={form.emailNotificationsEnabled}
              onChange={(event) =>
                updateField("emailNotificationsEnabled", event.target.checked)
              }
              type="checkbox"
            />
          </label>
          <label className="toggle-row">
            <span>
              <strong>{t("settings.dailyReport")}</strong>
              <small>{t("settings.dailyReportText")}</small>
            </span>
            <input
              checked={form.dailyReportEnabled}
              onChange={(event) =>
                updateField("dailyReportEnabled", event.target.checked)
              }
              type="checkbox"
            />
          </label>
        </div>
      </section>

      <section className="settings-section settings-fields-section">
        <div>
          <span className="eyebrow">{t("settings.routingEyebrow")}</span>
          <h2>{t("settings.routingTitle")}</h2>
          <p>{t("settings.routingText")}</p>
        </div>
        <div className="settings-field-grid">
          <label>
            {t("settings.notificationEmail")}
            <input
              onChange={(event) =>
                updateField("notificationEmail", event.target.value)
              }
              type="email"
              value={form.notificationEmail}
            />
          </label>
          <label>
            {t("settings.alertThreshold")}
            <select
              onChange={(event) =>
                updateField("alertThreshold", event.target.value)
              }
              value={form.alertThreshold}
            >
              {["LOW", "MEDIUM", "HIGH", "CRITICAL"].map((severity) => (
                <option key={severity} value={severity}>
                  {t(`severity.${severity}`)}
                </option>
              ))}
            </select>
          </label>
          <label>
            {t("settings.timezone")}
            <input
              onChange={(event) => updateField("timezone", event.target.value)}
              value={form.timezone}
            />
          </label>
        </div>
      </section>

      <div className="settings-actions">
        <span>{t("settings.savedOnServer")}</span>
        <button disabled={saving} type="submit">
          {saving ? (
            <LoaderCircle className="loading-spinner" size={16} />
          ) : (
            <CheckCircle2 size={16} />
          )}
          {saving ? t("settings.saving") : t("settings.save")}
        </button>
      </div>
    </form>
  );
}

function OperationsSkeleton() {
  return (
    <div className="operations-skeleton" aria-hidden="true">
      <div className="skeleton skeleton-heading" />
      <div className="skeleton skeleton-operation-row" />
      <div className="skeleton skeleton-operation-row" />
      <div className="skeleton skeleton-operation-row" />
    </div>
  );
}

export default NotificationsCenter;


