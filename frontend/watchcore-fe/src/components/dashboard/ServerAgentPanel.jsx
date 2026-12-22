import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Check, Clipboard, Download, KeyRound, LoaderCircle, RadioTower, ShieldOff } from "lucide-react";
import { API_BASE_URL, parseApiResponse } from "../../api/client";
import { useI18n } from "../../i18n-context";
import { formatDateTime } from "./dashboard-utils";

export default function ServerAgentPanel({ getAuthHeaders, monitor, token }) {
  const { language, t } = useI18n();
  const queryClient = useQueryClient();
  const [issuedToken, setIssuedToken] = useState("");
  const [copied, setCopied] = useState(false);
  const statusQuery = useQuery({
    enabled: monitor.monitorType === "SERVER",
    queryKey: ["server-agent", token, monitor.id],
    queryFn: async () => {
      const response = await fetch(`${API_BASE_URL}/monitors/${monitor.id}/agent`, {
        headers: getAuthHeaders(),
      });
      return parseApiResponse(response, t("agent.statusFailed"));
    },
    refetchInterval: 15_000,
  });
  const provisionMutation = useMutation({
    mutationFn: async () => {
      const response = await fetch(`${API_BASE_URL}/monitors/${monitor.id}/agent-token`, {
        method: "POST",
        headers: getAuthHeaders(),
      });
      return parseApiResponse(response, t("agent.provisionFailed"));
    },
    onSuccess: (data) => {
      setIssuedToken(data.token);
      queryClient.invalidateQueries({ queryKey: ["server-agent", token, monitor.id] });
    },
  });
  const revokeMutation = useMutation({
    mutationFn: async () => {
      const response = await fetch(`${API_BASE_URL}/monitors/${monitor.id}/agent-token`, {
        method: "DELETE",
        headers: getAuthHeaders(),
      });
      if (!response.ok) throw new Error(t("agent.revokeFailed"));
    },
    onSuccess: () => {
      setIssuedToken("");
      queryClient.setQueryData(["server-agent", token, monitor.id], {
        monitorId: monitor.id,
        configured: false,
        lastSeenAt: null,
        lastStatus: null,
      });
    },
  });
  const backendOrigin = API_BASE_URL.replace(/\/api\/v1$/, "");
  const installCommand = useMemo(() => [
    `export WATCHCORE_AGENT_URL="${backendOrigin}"`,
    `export WATCHCORE_AGENT_TOKEN="${issuedToken || "<AGENT_TOKEN>"}"`,
    'export WATCHCORE_AGENT_INTERVAL="60"',
    "python3 watchcore_agent.py",
  ].join("\n"), [backendOrigin, issuedToken]);

  async function copyCommand() {
    await navigator.clipboard.writeText(installCommand);
    setCopied(true);
    window.setTimeout(() => setCopied(false), 1800);
  }

  async function downloadAgent() {
    const response = await fetch(`${API_BASE_URL}/agent/download`, { headers: getAuthHeaders() });
    const blob = await parseDownload(response);
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.download = "watchcore_agent.py";
    anchor.click();
    URL.revokeObjectURL(url);
  }

  const status = statusQuery.data;
  return (
    <section className="server-agent-panel">
      <div className="server-agent-heading">
        <div><span className="eyebrow">{t("agent.eyebrow")}</span><h3>{t("agent.title")}</h3><p>{t("agent.description")}</p></div>
        <span className={`agent-state ${status?.configured ? "configured" : ""}`}><RadioTower size={14} />{status?.configured ? t("agent.configured") : t("agent.notConfigured")}</span>
      </div>

      {statusQuery.isPending ? <div className="agent-loading"><LoaderCircle className="loading-spinner" size={18} />{t("common.loading")}</div> : (
        <>
          <div className="agent-status-grid">
            <div><span>{t("agent.lastSeen")}</span><strong>{formatDateTime(status?.lastSeenAt, language)}</strong></div>
            <div><span>{t("agent.lastStatus")}</span><strong>{status?.lastStatus ? t(`status.${status.lastStatus}`) : "—"}</strong></div>
          </div>
          <pre className="agent-command"><code>{installCommand}</code></pre>
          {issuedToken && <p className="agent-token-warning"><KeyRound size={15} />{t("agent.tokenWarning")}</p>}
          {(statusQuery.error || provisionMutation.error || revokeMutation.error) && <p className="agent-error">{statusQuery.error?.message || provisionMutation.error?.message || revokeMutation.error?.message}</p>}
          <div className="agent-actions">
            <button onClick={() => provisionMutation.mutate()} disabled={provisionMutation.isPending} type="button">{provisionMutation.isPending ? <LoaderCircle className="loading-spinner" size={16} /> : <KeyRound size={16} />}{status?.configured ? t("agent.rotateToken") : t("agent.generateToken")}</button>
            <button onClick={copyCommand} type="button">{copied ? <Check size={16} /> : <Clipboard size={16} />}{copied ? t("agent.copied") : t("agent.copyCommand")}</button>
            <button onClick={downloadAgent} type="button"><Download size={16} />{t("agent.download")}</button>
            {status?.configured && <button className="agent-revoke" onClick={() => revokeMutation.mutate()} disabled={revokeMutation.isPending} type="button"><ShieldOff size={16} />{t("agent.revoke")}</button>}
          </div>
        </>
      )}
    </section>
  );
}

async function parseDownload(response) {
  if (!response.ok) {
    const data = await response.json().catch(() => ({}));
    throw new Error(data.message || "Agent download failed.");
  }
  return response.blob();
}
