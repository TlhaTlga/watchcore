import { useState } from "react";
import { Monitor as MonitorIcon, Search } from "lucide-react";
import { useI18n } from "../../i18n-context";
import { normalizeStatus } from "./dashboard-utils";

export default function CommandPalette({
  navigationItems,
  monitors,
  onClose,
  onMonitorSelect,
  onNavigate,
}) {
  const { t } = useI18n();
  const [highlightedIndex, setHighlightedIndex] = useState(0);
  const [query, setQuery] = useState("");
  const normalizedQuery = query.trim().toLowerCase();
  const commands = [
    ...navigationItems
      .filter(({ label }) => label.toLowerCase().includes(normalizedQuery))
      .map(({ icon, id, label }) => ({
        icon,
        id: `navigation-${id}`,
        kind: t("command.navigation"),
        label,
        run: () => onNavigate(id),
        searchValue: label,
      })),
    ...monitors
      .filter((monitor) =>
        [monitor.name, monitor.url, monitor.host, monitor.status]
          .filter(Boolean)
          .some((value) =>
            String(value).toLowerCase().includes(normalizedQuery),
          ),
      )
      .map((monitor) => ({
        icon: MonitorIcon,
        id: `monitor-${monitor.id}`,
        kind: normalizeStatus(monitor.status),
        label: monitor.name,
        run: () => onMonitorSelect(monitor.id),
        searchValue: monitor.url || monitor.host || t("command.monitorDetail"),
      })),
  ];
  const activeIndex =
    commands.length === 0
      ? -1
      : Math.min(highlightedIndex, commands.length - 1);

  function runCommand(command) {
    command.run();
    onClose();
  }

  function handleKeyDown(event) {
    if (event.key === "Escape") {
      event.preventDefault();
      onClose();
      return;
    }

    if (event.key === "ArrowDown" && commands.length > 0) {
      event.preventDefault();
      setHighlightedIndex((current) => (current + 1) % commands.length);
      return;
    }

    if (event.key === "ArrowUp" && commands.length > 0) {
      event.preventDefault();
      setHighlightedIndex(
        (current) => (current - 1 + commands.length) % commands.length,
      );
      return;
    }

    if (event.key === "Enter" && activeIndex >= 0) {
      event.preventDefault();
      runCommand(commands[activeIndex]);
    }
  }

  return (
    <div
      aria-labelledby="command-palette-title"
      aria-modal="true"
      className="command-palette-backdrop"
      onKeyDown={handleKeyDown}
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
      role="dialog"
    >
      <section className="command-palette">
        <h2 className="sr-only" id="command-palette-title">
          {t("command.title")}
        </h2>
        <div className="command-search">
          <Search size={18} />
          <input
            aria-label="Komut veya monitor ara"
            autoFocus
            onChange={(event) => {
              setQuery(event.target.value);
              setHighlightedIndex(0);
            }}
            placeholder={t("command.placeholder")}
            value={query}
          />
          <kbd>ESC</kbd>
        </div>

        <div className="command-results" role="listbox">
          {commands.length === 0 ? (
            <div className="command-empty">
              <Search size={22} />
              <span>{t("command.noResults")}</span>
            </div>
          ) : (
            commands.map((command, index) => {
              const Icon = command.icon;

              return (
                <button
                  aria-selected={activeIndex === index}
                  className={`command-item${activeIndex === index ? " active" : ""}`}
                  key={command.id}
                  onClick={() => runCommand(command)}
                  onMouseEnter={() => setHighlightedIndex(index)}
                  role="option"
                  type="button"
                >
                  <Icon size={17} />
                  <span>
                    <strong>{command.label}</strong>
                    <small>{command.searchValue}</small>
                  </span>
                  <em>{command.kind}</em>
                </button>
              );
            })
          )}
        </div>

        <footer className="command-footer">
          <span><kbd>↑</kbd><kbd>↓</kbd> {t("command.navigate")}</span>
          <span><kbd>↵</kbd> {t("command.open")}</span>
        </footer>
      </section>
    </div>
  );
}


