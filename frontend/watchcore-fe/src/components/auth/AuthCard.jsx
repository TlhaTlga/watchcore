import {
  ArrowRight,
  LoaderCircle,
  LockKeyhole,
  Mail,
  UserRound,
} from "lucide-react";
import { useI18n } from "../../i18n-context";

export default function AuthCard({
  authMode,
  confirmPassword,
  email,
  firstName,
  lastName,
  login,
  loginLoading,
  message,
  onForgotPassword,
  password,
  register,
  registerLoading,
  setConfirmPassword,
  setEmail,
  setFirstName,
  setLastName,
  setPassword,
  setAuthMode,
}) {
  const { t } = useI18n();
  const isLogin = authMode === "login";

  async function submitRegistration(event) {
    const registered = await register(event);

    if (registered) {
      setAuthMode("login");
    }
  }

  return (
    <>
      <div className="auth-mode-tabs" role="tablist">
        <button
          aria-selected={isLogin}
          className={isLogin ? "active" : ""}
          onClick={() => setAuthMode("login")}
          role="tab"
          type="button"
        >
          {t("auth.signIn")}
        </button>
        <button
          aria-selected={!isLogin}
          className={!isLogin ? "active" : ""}
          onClick={() => setAuthMode("register")}
          role="tab"
          type="button"
        >
          {t("auth.createAccount")}
        </button>
      </div>

      {message && <div className="scroll-login-message">{message}</div>}

      {isLogin ? (
        <form className="scroll-login-form" onSubmit={login}>
          <label>
            {t("auth.email")}
            <span className="scroll-input-shell">
              <Mail size={17} />
              <input
                autoComplete="email"
                onChange={(event) => setEmail(event.target.value)}
                placeholder="you@example.com"
                required
                type="email"
                value={email}
              />
            </span>
          </label>

          <label>
            {t("auth.password")}
            <span className="scroll-input-shell">
              <LockKeyhole size={17} />
              <input
                autoComplete="current-password"
                onChange={(event) => setPassword(event.target.value)}
                placeholder={t("auth.passwordPlaceholder")}
                required
                type="password"
                value={password}
              />
            </span>
          </label>

          <div className="scroll-login-options">
            <label className="remember-option">
              <input type="checkbox" />
              <span />
              {t("auth.remember")}
            </label>
            <button onClick={onForgotPassword} type="button">{t("auth.forgot")}</button>
          </div>

          <button
            className="scroll-login-button"
            disabled={loginLoading}
            type="submit"
          >
            {loginLoading ? (
              <LoaderCircle className="loading-spinner" size={17} />
            ) : (
              <>
                {t("auth.signIn")} <ArrowRight size={17} />
              </>
            )}
            {loginLoading && t("auth.signingIn")}
          </button>
        </form>
      ) : (
        <form
          className="scroll-login-form register-form"
          onSubmit={submitRegistration}
        >
          <div className="register-name-grid">
            <label>
              {t("auth.firstName")}
              <span className="scroll-input-shell">
                <UserRound size={17} />
                <input
                  autoComplete="given-name"
                  maxLength="100"
                  onChange={(event) => setFirstName(event.target.value)}
                  placeholder={t("auth.firstNamePlaceholder")}
                  required
                  value={firstName}
                />
              </span>
            </label>

            <label>
              {t("auth.lastName")}
              <span className="scroll-input-shell">
                <UserRound size={17} />
                <input
                  autoComplete="family-name"
                  maxLength="100"
                  onChange={(event) => setLastName(event.target.value)}
                  placeholder={t("auth.lastNamePlaceholder")}
                  required
                  value={lastName}
                />
              </span>
            </label>
          </div>

          <label>
            {t("auth.email")}
            <span className="scroll-input-shell">
              <Mail size={17} />
              <input
                autoComplete="email"
                maxLength="255"
                onChange={(event) => setEmail(event.target.value)}
                placeholder="you@example.com"
                required
                type="email"
                value={email}
              />
            </span>
          </label>

          <div className="register-password-grid">
            <label>
              {t("auth.password")}
              <span className="scroll-input-shell">
                <LockKeyhole size={17} />
                <input
                  autoComplete="new-password"
                  maxLength="20"
                  minLength="8"
                  onChange={(event) => setPassword(event.target.value)}
                  placeholder={t("auth.registerPasswordPlaceholder")}
                  required
                  type="password"
                  value={password}
                />
              </span>
            </label>

            <label>
              {t("auth.confirmPassword")}
              <span className="scroll-input-shell">
                <LockKeyhole size={17} />
                <input
                  autoComplete="new-password"
                  maxLength="20"
                  minLength="8"
                  onChange={(event) => setConfirmPassword(event.target.value)}
                  placeholder={t("auth.confirmPasswordPlaceholder")}
                  required
                  type="password"
                  value={confirmPassword}
                />
              </span>
            </label>
          </div>

          <p className="register-hint">{t("auth.registerHint")}</p>

          <button
            className="scroll-login-button"
            disabled={registerLoading}
            type="submit"
          >
            {registerLoading ? (
              <LoaderCircle className="loading-spinner" size={17} />
            ) : (
              <>
                {t("auth.createAccount")} <ArrowRight size={17} />
              </>
            )}
            {registerLoading && t("auth.creatingAccount")}
          </button>
        </form>
      )}
    </>
  );
}
