import { useEffect, useState } from "react";
import { X } from "lucide-react";
import { useI18n } from "../../i18n-context";
import AuthCard from "./AuthCard";

export default function RegistrationDialog({
  message,
  onClose,
  register,
  ...authProps
}) {
  const { t } = useI18n();
  const [submissionStarted, setSubmissionStarted] = useState(false);

  useEffect(() => {
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";

    function handleEscape(event) {
      if (event.key === "Escape") {
        onClose();
      }
    }

    window.addEventListener("keydown", handleEscape);
    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener("keydown", handleEscape);
    };
  }, [onClose]);

  async function submitRegistration(event) {
    setSubmissionStarted(true);
    return register(event);
  }

  return (
    <div
      aria-labelledby="registration-dialog-title"
      aria-modal="true"
      className="registration-dialog-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
      role="dialog"
    >
      <section className="registration-dialog-card">
        <div className="registration-dialog-heading">
          <div>
            <span>{t("auth.newAccountEyebrow")}</span>
            <h2 id="registration-dialog-title">{t("auth.createAccount")}</h2>
            <p>{t("auth.createAccountDescription")}</p>
          </div>
          <button
            aria-label={t("common.close")}
            className="registration-dialog-close"
            onClick={onClose}
            type="button"
          >
            <X size={18} />
          </button>
        </div>

        <AuthCard
          {...authProps}
          authMode="register"
          message={submissionStarted ? message : ""}
          register={submitRegistration}
          setAuthMode={(mode) => {
            if (mode === "login") {
              onClose();
            }
          }}
        />
      </section>
    </div>
  );
}
