import { Globe2, Info, LoaderCircle, Plus, RadioTower, Server } from "lucide-react";
import { useI18n } from "../../i18n-context";

export default function AddMonitorPanel({
  checkInterval,
  createMonitor,
  expectedStatusCode,
  host,
  monitorType,
  name,
  port,
  setCheckInterval,
  setExpectedStatusCode,
  setHost,
  setMonitorType,
  setName,
  setPort,
  setTimeoutValue,
  setUrl,
  timeout,
  url,
  submitting,
}) {
  const { t } = useI18n();
  const isHttpMonitor = monitorType === "HTTP";
  const isServerMonitor = monitorType === "SERVER";
  const isPingMonitor = monitorType === "PING";

  return (
    <section className="panel add-monitor-panel">
      <div className="panel-title add-monitor-heading">
        <div>
          <span className="eyebrow">{t("view.add.eyebrow")}</span>
          <h2>{t("add.title")}</h2>
          <p>{t("add.description")}</p>
        </div>
        <Plus size={21} />
      </div>

      <form onSubmit={createMonitor} className="dashboard-form">
        <fieldset className="monitor-type-fieldset">
          <legend>{t("add.type")}</legend>
          <div className="monitor-type-selector">
            <button
              aria-pressed={isHttpMonitor}
              className={isHttpMonitor ? "active" : ""}
              onClick={() => setMonitorType("HTTP")}
              type="button"
            >
              <Globe2 size={20} />
              <span>
                <strong>{t("add.type.http")}</strong>
                <small>{t("add.type.httpHint")}</small>
              </span>
            </button>
            <button
              aria-pressed={isServerMonitor}
              className={isServerMonitor ? "active" : ""}
              onClick={() => setMonitorType("SERVER")}
              type="button"
            >
              <Server size={20} />
              <span>
                <strong>{t("add.type.server")}</strong>
                <small>{t("add.type.serverHint")}</small>
              </span>
            </button>
            <button
              aria-pressed={isPingMonitor}
              className={isPingMonitor ? "active" : ""}
              onClick={() => setMonitorType("PING")}
              type="button"
            >
              <RadioTower size={20} />
              <span>
                <strong>{t("add.type.ping")}</strong>
                <small>{t("add.type.pingHint")}</small>
              </span>
            </button>
          </div>
        </fieldset>

        <label>
          {t("add.name")}
          <input
            maxLength="150"
            placeholder={
              isHttpMonitor
                ? t("add.namePlaceholder.http")
                : isServerMonitor
                  ? t("add.namePlaceholder.server")
                  : t("add.namePlaceholder.ping")
            }
            required
            value={name}
            onChange={(event) => setName(event.target.value)}
          />
        </label>

        {isHttpMonitor ? (
          <>
            <label>
              {t("add.url")}
              <input
                placeholder="https://example.com"
                required
                type="url"
                value={url}
                onChange={(event) => setUrl(event.target.value)}
              />
            </label>
            <label>
              {t("add.expected")}
              <input
                max="599"
                min="100"
                required
                type="number"
                value={expectedStatusCode}
                onChange={(event) => setExpectedStatusCode(event.target.value)}
              />
            </label>
          </>
        ) : isServerMonitor ? (
          <>
            <div className="form-row server-address-row">
              <label>
                {t("add.host")}
                <input
                  maxLength="255"
                  placeholder="server.example.com"
                  required
                  value={host}
                  onChange={(event) => setHost(event.target.value)}
                />
              </label>
              <label>
                {t("add.port")}
                <input
                  max="65535"
                  min="1"
                  required
                  type="number"
                  value={port}
                  onChange={(event) => setPort(event.target.value)}
                />
              </label>
            </div>
            <div className="server-monitor-note">
              <Info size={17} />
              <p>
                <strong>{t("add.serverNoteTitle")}</strong>
                <span>{t("add.serverNote")}</span>
              </p>
            </div>
          </>
        ) : (
          <>
            <label>
              {t("add.host")}
              <input
                maxLength="255"
                placeholder="example.com"
                required
                value={host}
                onChange={(event) => setHost(event.target.value)}
              />
            </label>
            <div className="server-monitor-note">
              <RadioTower size={17} />
              <p>
                <strong>{t("add.pingNoteTitle")}</strong>
                <span>{t("add.pingNote")}</span>
              </p>
            </div>
          </>
        )}

        <div className="form-row shared-monitor-settings">
          <label>
            {t("add.timeout")}
            <input
              max="60000"
              min="1000"
              required
              type="number"
              value={timeout}
              onChange={(event) => setTimeoutValue(event.target.value)}
            />
            <small>{t("add.timeoutHint")}</small>
          </label>
          <label>
            {t("add.interval")}
            <input
              min="30"
              required
              type="number"
              value={checkInterval}
              onChange={(event) => setCheckInterval(event.target.value)}
            />
            <small>{t("add.intervalHint")}</small>
          </label>
        </div>

        <button className="create-button" disabled={submitting} type="submit">
          {submitting ? (
            <LoaderCircle className="loading-spinner" size={17} />
          ) : isHttpMonitor ? (
            <Globe2 size={17} />
          ) : isPingMonitor ? (
            <RadioTower size={17} />
          ) : (
            <Server size={17} />
          )}
          {submitting
            ? t("add.creating")
            : t(
                isHttpMonitor
                  ? "add.create.http"
                  : isServerMonitor
                    ? "add.create.server"
                    : "add.create.ping",
              )}
        </button>
      </form>
    </section>
  );
}

