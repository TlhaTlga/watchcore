import { useEffect, useState } from "react";
import { ChevronDown } from "lucide-react";
import { useI18n } from "../i18n-context";
import { LANGUAGES } from "../i18n-data";

export default function LanguageSelector({ compact = false }) {
  const { language, setLanguage, t } = useI18n();
  const [open, setOpen] = useState(false);
  const currentLanguage =
    LANGUAGES.find((item) => item.code === language) || LANGUAGES[0];

  useEffect(() => {
    if (!open) {
      return undefined;
    }

    function handleEscape(event) {
      if (event.key === "Escape") {
        setOpen(false);
      }
    }

    window.addEventListener("keydown", handleEscape);
    return () => window.removeEventListener("keydown", handleEscape);
  }, [open]);

  return (
    <div className={`language-selector${compact ? " compact" : ""}`}>
      <button
        aria-expanded={open}
        aria-haspopup="listbox"
        aria-label={t("language")}
        className="language-trigger"
        onClick={() => setOpen((current) => !current)}
        type="button"
      >
        <span aria-hidden="true">{currentLanguage.flag}</span>
        {!compact && <strong>{currentLanguage.label}</strong>}
        <ChevronDown size={13} />
      </button>

      {open && (
        <div className="language-menu" role="listbox">
          {LANGUAGES.map((item) => (
            <button
              aria-selected={item.code === language}
              className={item.code === language ? "active" : ""}
              key={item.code}
              onClick={() => {
                setLanguage(item.code);
                setOpen(false);
              }}
              role="option"
              type="button"
            >
              <span aria-hidden="true">{item.flag}</span>
              <strong>{item.label}</strong>
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
