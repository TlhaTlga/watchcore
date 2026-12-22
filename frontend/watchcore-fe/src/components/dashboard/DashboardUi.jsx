import { motion } from "framer-motion";
import { useI18n } from "../../i18n-context";
import { normalizeStatus } from "./dashboard-utils";

export function MonitorListSkeleton() {
  const { t } = useI18n();
  return (
    <div aria-label={t("common.loading")} className="monitor-skeleton-list">
      {[0, 1, 2].map((item) => (
        <div className="monitor-skeleton-row" key={item}>
          <span className="skeleton skeleton-badge" />
          <div>
            <span className="skeleton skeleton-title" />
            <span className="skeleton skeleton-copy" />
          </div>
        </div>
      ))}
    </div>
  );
}

export function ResultsSkeleton() {
  const { t } = useI18n();
  return (
    <div aria-label={t("detail.loadingResults")} className="results-skeleton">
      <span className="skeleton skeleton-heading" />
      {[0, 1, 2].map((item) => (
        <span className="skeleton skeleton-result-row" key={item} />
      ))}
    </div>
  );
}

export function EmptyDashboardView({ icon: Icon, text, title }) {
  return (
    <section className="panel empty-dashboard-view">
      <Icon size={30} />
      <h2>{title}</h2>
      <p>{text}</p>
    </section>
  );
}

export function StatCard({ title, value, tone }) {
  return (
    <motion.article
      className={`stat-card ${tone}`}
      initial={{ opacity: 0, y: 18 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.45 }}
    >
      <span>{title}</span>
      <strong>{value}</strong>
    </motion.article>
  );
}

export function StatusBadge({ status, compact = false }) {
  const { t } = useI18n();
  const normalizedStatus = normalizeStatus(status);

  return (
    <span
      className={`status-badge ${normalizedStatus.toLowerCase()} ${compact ? "compact" : ""}`}
    >
      <span />
      {t(`status.${normalizedStatus}`)}
    </span>
  );
}


