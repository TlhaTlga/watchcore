import { useEffect, useState } from "react";
import { CheckCircle2, LoaderCircle, X } from "lucide-react";
import { useI18n } from "../../i18n-context";

export default function UpdateMonitorDialog({ monitor, onClose, onSave, saving }) {
  const { t } = useI18n();
  const [form, setForm] = useState(() => ({
    checkInterval: monitor.checkInterval ?? 60,
    description: monitor.description ?? "",
    enabled: monitor.enabled ?? true,
    expectedStatusCode: monitor.expectedStatusCode ?? 200,
    host: monitor.host ?? "",
    name: monitor.name ?? "",
    port: monitor.port ?? 8080,
    timeout: monitor.timeout ?? 5000,
    url: monitor.url ?? "",
  }));
  const monitorType = String(monitor.monitorType || "HTTP").toUpperCase();

  useEffect(() => {
    function handleEscape(event) {
      if (event.key === "Escape" && !saving) {
        onClose();
      }
    }

    window.addEventListener("keydown", handleEscape);
    return () => window.removeEventListener("keydown", handleEscape);
  }, [onClose, saving]);

  function updateField(field, value) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  async function submit(event) {
    event.preventDefault();
    const payload = {
      name: form.name,
      description: form.description,
      timeout: Number(form.timeout),
      checkInterval: Number(form.checkInterval),
      enabled: form.enabled,
    };

    if (monitorType === "HTTP") {
      payload.url = form.url;
      payload.requestMethod = monitor.requestMethod || "GET";
      payload.expectedStatusCode = Number(form.expectedStatusCode);
    } else {
      payload.host = form.host;

      if (monitorType === "SERVER") {
        payload.port = Number(form.port);
      }
    }

    const updated = await onSave(monitor.id, payload);

    if (updated) {
      onClose();
    }
  }

  return (
    <div className="dialog-backdrop" role="presentation">
      <section
        aria-labelledby="update-monitor-title"
        aria-modal="true"
        className="update-monitor-dialog"
        role="dialog"
      >
        <header>
          <div>
            <span className="eyebrow">{t("update.eyebrow")}</span>
            <h2 id="update-monitor-title">{t("update.title")}</h2>
            <p>{t("update.description", { type: monitorType })}</p>
          </div>
          <button
            aria-label={t("common.close")}
            disabled={saving}
            onClick={onClose}
            type="button"
          >
            <X size={17} />
          </button>
        </header>

        <form className="dashboard-form update-monitor-form" onSubmit={submit}>
          <label>
            {t("add.name")}
            <input
              maxLength="150"
              onChange={(event) => updateField("name", event.target.value)}
              required
              value={form.name}
            />
          </label>

          <label>
            {t("detail.description")}
            <textarea
              maxLength="1000"
              onChange={(event) => updateField("description", event.target.value)}
              rows="3"
              value={form.description}
            />
          </label>

          {monitorType === "HTTP" ? (
            <div className="form-row">
              <label>
                {t("add.url")}
                <input
                  onChange={(event) => updateField("url", event.target.value)}
                  required
                  type="url"
                  value={form.url}
                />
              </label>
              <label>
                {t("add.expected")}
                <input
                  max="599"
                  min="100"
                  onChange={(event) => updateField("expectedStatusCode", event.target.value)}
                  required
                  type="number"
                  value={form.expectedStatusCode}
                />
              </label>
            </div>
          ) : (
            <div className={`form-row${monitorType === "SERVER" ? " server-address-row" : ""}`}>
              <label>
                {t("add.host")}
                <input
                  maxLength="255"
                  onChange={(event) => updateField("host", event.target.value)}
                  required
                  value={form.host}
                />
              </label>
              {monitorType === "SERVER" && (
                <label>
                  {t("add.port")}
                  <input
                    max="65535"
                    min="1"
                    onChange={(event) => updateField("port", event.target.value)}
                    required
                    type="number"
                    value={form.port}
                  />
                </label>
              )}
            </div>
          )}

          <div className="form-row">
            <label>
              {t("add.timeout")}
              <input
                max="60000"
                min="1000"
                onChange={(event) => updateField("timeout", event.target.value)}
                required
                type="number"
                value={form.timeout}
              />
            </label>
            <label>
              {t("add.interval")}
              <input
                min="30"
                onChange={(event) => updateField("checkInterval", event.target.value)}
                required
                type="number"
                value={form.checkInterval}
              />
            </label>
          </div>

          <label className="update-enabled-row">
            <span>
              <strong>{t("update.enabled")}</strong>
              <small>{t("update.enabledHint")}</small>
            </span>
            <input
              checked={form.enabled}
              onChange={(event) => updateField("enabled", event.target.checked)}
              type="checkbox"
            />
          </label>

          <div className="update-monitor-actions">
            <button disabled={saving} onClick={onClose} type="button">
              {t("common.cancel")}
            </button>
            <button className="create-button" disabled={saving} type="submit">
              {saving ? (
                <LoaderCircle className="loading-spinner" size={16} />
              ) : (
                <CheckCircle2 size={16} />
              )}
              {saving ? t("update.saving") : t("update.save")}
            </button>
          </div>
        </form>
      </section>
    </div>
  );
}
