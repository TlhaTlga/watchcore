import { useEffect, useMemo, useState } from "react";
import { I18nContext } from "./i18n-context";
import { translations } from "./i18n-data";

export default function I18nProvider({ children }) {
  const [language, setLanguageState] = useState(
    () => localStorage.getItem("watchcore_language") || "tr",
  );

  useEffect(() => {
    document.documentElement.lang = language;
  }, [language]);

  const value = useMemo(() => {
    function setLanguage(nextLanguage) {
      if (!translations[nextLanguage]) {
        return;
      }

      localStorage.setItem("watchcore_language", nextLanguage);
      setLanguageState(nextLanguage);
    }

    function t(key, replacements = {}) {
      const template =
        translations[language]?.[key] ?? translations.en[key] ?? key;

      return Object.entries(replacements).reduce(
        (text, [replacementKey, replacementValue]) =>
          text.replaceAll(`{${replacementKey}}`, String(replacementValue)),
        template,
      );
    }

    return { language, setLanguage, t };
  }, [language]);

  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}
