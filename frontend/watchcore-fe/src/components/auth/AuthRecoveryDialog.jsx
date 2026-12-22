import { useEffect, useState } from "react";
import { ArrowRight, LoaderCircle, LockKeyhole, Mail, X } from "lucide-react";
import { useI18n } from "../../i18n-context";

export default function AuthRecoveryDialog({
  initialMode = "forgot",
  onClose,
  onForgotPassword,
  onResetPassword,
  onVerifyEmail,
  token = "",
}) {
  const { t } = useI18n();
  const [mode, setMode] = useState(initialMode);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [status, setStatus] = useState(() => ({
    loading: initialMode === "verify",
    message: "",
    error: false,
  }));

  useEffect(() => {
    if (mode !== "verify" || !token) return;

    let active = true;
    onVerifyEmail(token)
      .then((message) => {
        if (active) setStatus({ loading: false, message, error: false });
      })
      .catch((error) => {
        if (active) setStatus({ loading: false, message: error.message, error: true });
      });
    return () => {
      active = false;
    };
  }, [mode, onVerifyEmail, token]);

  async function submit(event) {
    event.preventDefault();
    if (mode === "reset" && password !== confirmPassword) {
      setStatus({ loading: false, message: t("auth.passwordMismatch"), error: true });
      return;
    }

    setStatus({ loading: true, message: "", error: false });
    try {
      const message = mode === "forgot"
        ? await onForgotPassword(email)
        : await onResetPassword(token, password);
      setStatus({ loading: false, message, error: false });
      if (mode === "reset") setMode("complete");
    } catch (error) {
      setStatus({ loading: false, message: error.message, error: true });
    }
  }

  const title = mode === "forgot"
    ? t("auth.recoveryTitle")
    : mode === "reset"
      ? t("auth.resetTitle")
      : mode === "verify"
        ? t("auth.verifyTitle")
        : t("auth.resetCompleteTitle");

  return (
    <div className="registration-dialog-backdrop" role="presentation" onMouseDown={(event) => event.target === event.currentTarget && onClose()}>
      <section aria-labelledby="auth-recovery-title" aria-modal="true" className="registration-dialog-card auth-recovery-card" role="dialog">
        <div className="registration-dialog-heading">
          <div>
            <span>{t("auth.securityEyebrow")}</span>
            <h2 id="auth-recovery-title">{title}</h2>
            <p>{mode === "forgot" ? t("auth.recoveryDescription") : mode === "reset" ? t("auth.resetDescription") : t("auth.verifyDescription")}</p>
          </div>
          <button aria-label={t("common.close")} className="registration-dialog-close" onClick={onClose} type="button"><X size={18} /></button>
        </div>

        {(mode === "verify" || mode === "complete") ? (
          <div className={`auth-recovery-status${status.error ? " error" : ""}`}>
            {status.loading && <LoaderCircle className="loading-spinner" size={22} />}
            <p>{status.message || t("auth.verifying")}</p>
            {!status.loading && <button className="scroll-login-button" onClick={onClose} type="button">{t("auth.returnToLogin")} <ArrowRight size={17} /></button>}
          </div>
        ) : (
          <form className="scroll-login-form" onSubmit={submit}>
            {mode === "forgot" ? (
              <label>{t("auth.email")}<span className="scroll-input-shell"><Mail size={17} /><input autoComplete="email" onChange={(event) => setEmail(event.target.value)} required type="email" value={email} /></span></label>
            ) : (
              <>
                <label>{t("auth.newPassword")}<span className="scroll-input-shell"><LockKeyhole size={17} /><input minLength="8" maxLength="20" onChange={(event) => setPassword(event.target.value)} required type="password" value={password} /></span></label>
                <label>{t("auth.confirmPassword")}<span className="scroll-input-shell"><LockKeyhole size={17} /><input minLength="8" maxLength="20" onChange={(event) => setConfirmPassword(event.target.value)} required type="password" value={confirmPassword} /></span></label>
              </>
            )}
            {status.message && <div className={`scroll-login-message${status.error ? " error" : ""}`}>{status.message}</div>}
            <button className="scroll-login-button" disabled={status.loading} type="submit">{status.loading ? <LoaderCircle className="loading-spinner" size={17} /> : <>{mode === "forgot" ? t("auth.sendReset") : t("auth.savePassword")} <ArrowRight size={17} /></>}</button>
          </form>
        )}
      </section>
    </div>
  );
}
