import { lazy, Suspense, useCallback, useRef, useState } from "react";
import {
  motion,
  useMotionValue,
  useReducedMotion,
  useScroll,
  useSpring,
  useTransform,
} from "framer-motion";
import {
  ArrowRight,
  BellRing,
  Check,
  ChevronDown,
  Database,
  Globe2,
  Radar,
  ShieldCheck,
  Zap,
} from "lucide-react";
import forestBackgroundUrl from "../../assets/hero-forest.webp";
import fallbackEarthUrl from "../../assets/earth/fallback.webp";
import coreOrbitLogo from "../../assets/watchcore-core-orbit.svg";
import AuthCard from "../auth/AuthCard";
import RegistrationDialog from "../auth/RegistrationDialog";
import AuthRecoveryDialog from "../auth/AuthRecoveryDialog";
import LanguageSelector from "../LanguageSelector";
import { useI18n } from "../../i18n-context";

const EarthScene = lazy(() => import("./EarthScene"));

const statusNodeDefinitions = [
  { className: "status-api", labelKey: "service.apiGateway" },
  { className: "status-database", labelKey: "service.database" },
  { className: "status-server", labelKey: "service.server" },
  { className: "status-web", labelKey: "service.web" },
];

const featureDefinitions = [
  {
    icon: Radar,
    textKey: "feature.realtime.text",
    titleKey: "feature.realtime.title",
  },
  {
    icon: BellRing,
    textKey: "feature.alerts.text",
    titleKey: "feature.alerts.title",
  },
  {
    icon: ShieldCheck,
    textKey: "feature.recovery.text",
    titleKey: "feature.recovery.title",
  },
];

function ScrollFeatureCard({ feature, index, progress }) {
  const start = 0.4 + index * 0.018;
  const opacity = useTransform(
    progress,
    [start, start + 0.04, 0.73, 0.79],
    [0, 1, 1, 0],
  );
  const scale = useTransform(progress, [start, start + 0.045], [0.97, 1]);
  const y = useTransform(progress, [start, start + 0.045], [28, 0]);
  const { icon: Icon, text, title } = feature;

  return (
    <motion.article
      className="support-card"
      style={{ opacity, scale, y }}
      whileHover={{ y: -2 }}
    >
      <span>
        <Icon size={23} />
      </span>
      <h3>{title}</h3>
      <p>{text}</p>
    </motion.article>
  );
}

export default function LandingPage({
  confirmPassword,
  email,
  firstName,
  lastName,
  password,
  register,
  registerLoading,
  setConfirmPassword,
  setEmail,
  setFirstName,
  setLastName,
  setPassword,
  login,
  loginLoading,
  message,
  forgotPassword,
  resetPassword,
  verifyEmail,
}) {
  const { t } = useI18n();
  const storyRef = useRef(null);
  const pointerX = useMotionValue(0);
  const pointerY = useMotionValue(0);
  const staticProgress = useMotionValue(0.24);
  const [webGLReady, setWebGLReady] = useState(false);
  const [authMode, setAuthMode] = useState("login");
  const recoveryToken = new URLSearchParams(window.location.search).get("token") || "";
  const initialRecoveryMode = window.location.pathname.includes("reset-password")
    ? "reset"
    : window.location.pathname.includes("verify-email")
      ? "verify"
      : "";
  const [recoveryMode, setRecoveryMode] = useState(initialRecoveryMode);
  const reducedMotion = useReducedMotion();
  const { scrollYProgress } = useScroll({
    target: storyRef,
    offset: ["start start", "end end"],
  });
  const smoothProgress = useSpring(scrollYProgress, {
    stiffness: 105,
    damping: 27,
    mass: 0.2,
  });
  const sceneProgress = reducedMotion ? staticProgress : smoothProgress;

  const copyY = useTransform(sceneProgress, [0, 0.18, 0.42], [24, 0, -42]);
  const copyScale = useTransform(sceneProgress, [0, 0.18], [1.03, 1]);
  const copyOpacity = useTransform(
    sceneProgress,
    [0, 0.08, 0.3, 0.42],
    [0.82, 1, 1, 0],
  );
  const loginOpacity = useTransform(
    sceneProgress,
    [0.08, 0.15, 0.34, 0.43],
    [0, 1, 1, 0],
  );
  const loginY = useTransform(sceneProgress, [0.08, 0.17, 0.34], [42, 42, 0]);
  const loginScale = useTransform(sceneProgress, [0.1, 0.2], [0.97, 1]);
  const loginPointerEvents = useTransform(
    sceneProgress,
    [0, 0.15, 0.4, 0.43],
    ["none", "auto", "auto", "none"],
  );
  const networkOpacity = useTransform(
    sceneProgress,
    [0, 0.06, 0.3, 0.43],
    [0, 1, 1, 0],
  );
  const networkScale = useTransform(
    sceneProgress,
    [0, 0.1, 0.3, 0.43],
    [0.94, 1, 1, 0.92],
  );
  const networkX = useTransform(sceneProgress, [0.3, 0.43], ["0vw", "16vw"]);
  const headerOpacity = useTransform(sceneProgress, [0.34, 0.44], [1, 0]);
  const scrollCueOpacity = useTransform(sceneProgress, [0, 0.1], [1, 0]);
  const fallbackExitOpacity = useTransform(
    sceneProgress,
    [0.42, 0.56],
    [1, 0],
  );
  const fallbackEarthX = useTransform(
    sceneProgress,
    [0, 0.36, 0.56],
    ["6vw", "22vw", "76vw"],
  );
  const fallbackEarthY = useTransform(
    sceneProgress,
    [0, 0.36, 0.56],
    [10, -10, -54],
  );
  const fallbackEarthScale = useTransform(
    sceneProgress,
    [0, 0.36, 0.56],
    [1.15, 0.78, 0.4],
  );
  const workflowOpacity = useTransform(
    sceneProgress,
    [0.32, 0.39, 0.73, 0.79],
    [0, 1, 1, 0],
  );
  const workflowY = useTransform(sceneProgress, [0.32, 0.4], [44, 0]);
  const workflowPointerEvents = useTransform(
    sceneProgress,
    [0, 0.38, 0.4, 0.76, 0.79, 1],
    ["none", "none", "auto", "auto", "none", "none"],
  );
  const architectureOpacity = useTransform(
    sceneProgress,
    [0.75, 0.84],
    [0, 1],
  );
  const architectureY = useTransform(sceneProgress, [0.75, 0.84], [48, 0]);
  const handleWebGLReady = useCallback((ready) => {
    setWebGLReady(ready);
  }, []);
  const statusNodes = statusNodeDefinitions.map((node) => ({
    ...node,
    detail: t("service.operational"),
    label: t(node.labelKey),
  }));
  const featureCards = featureDefinitions.map((feature) => ({
    icon: feature.icon,
    text: t(feature.textKey),
    title: t(feature.titleKey),
  }));

  function handlePointerMove(event) {
    const bounds = event.currentTarget.getBoundingClientRect();
    pointerX.set(((event.clientX - bounds.left) / bounds.width) * 2 - 1);
    pointerY.set(((event.clientY - bounds.top) / bounds.height) * 2 - 1);
  }

  function resetPointer() {
    pointerX.set(0);
    pointerY.set(0);
  }

  function handleStoryLink(event) {
    if (reducedMotion) {
      return;
    }

    const targetId = event.currentTarget.getAttribute("href")?.slice(1);
    const target = targetId ? document.getElementById(targetId) : null;

    if (target) {
      event.preventDefault();
      target.scrollIntoView({ behavior: "smooth", block: "start" });
    }
  }

  return (
    <main
      className="landing-page"
      style={{ "--forest-background": `url(${forestBackgroundUrl})` }}
    >
      <section
        className={`scroll-story${reducedMotion ? " reduced-motion" : ""}${
          authMode === "register" ? " auth-register-active" : ""
        }`}
        ref={storyRef}
      >
        <span className="story-anchor anchor-sign-in" id="sign-in" />
        <span className="story-anchor anchor-features" id="features" />
        <span className="story-anchor anchor-architecture" id="architecture" />

        <div
          className="scroll-stage"
          onPointerLeave={resetPointer}
          onPointerMove={handlePointerMove}
        >
          <div className="forest-backdrop" />
          <div className="scene-color-wash" />
          <div className="scene-grain" />

          <motion.div
            className="earth-fallback-exit"
            style={{ opacity: fallbackExitOpacity }}
          >
            <motion.div
              animate={{ opacity: webGLReady ? 0 : 1 }}
              className="earth-fallback"
              style={{
                backgroundImage: `url(${fallbackEarthUrl})`,
                scale: fallbackEarthScale,
                x: fallbackEarthX,
                y: fallbackEarthY,
              }}
              transition={{ duration: 0.35 }}
            />
          </motion.div>

          <Suspense fallback={null}>
            <EarthScene
              onWebGLReady={handleWebGLReady}
              pointerX={pointerX}
              pointerY={pointerY}
              reducedMotion={reducedMotion}
              scrollProgress={sceneProgress}
            />
          </Suspense>

          <motion.header className="scene-header" style={{ opacity: headerOpacity }}>
            <div className="scene-header-left">
              <a
                aria-label="WatchCore"
                className="scene-brand"
                href="#top"
                onClick={handleStoryLink}
              >
                <img alt="" aria-hidden="true" src={coreOrbitLogo} />
                <span>WATCHCORE</span>
              </a>
              <LanguageSelector />
            </div>

            <nav className="scene-nav" aria-label={t("dashboard.navigation")}>
              <a href="#features" onClick={handleStoryLink}>{t("nav.features")}</a>
              <a href="#architecture" onClick={handleStoryLink}>{t("nav.how")}</a>
              <a href="#sign-in" onClick={handleStoryLink}>{t("nav.signIn")}</a>
              <a
                className="scene-cta"
                href="#sign-in"
                onClick={handleStoryLink}
              >
                {t("nav.getStarted")} <ArrowRight size={16} />
              </a>
            </nav>
          </motion.header>

          <motion.div
            className="scroll-copy"
            id="top"
            style={{ opacity: copyOpacity, scale: copyScale, y: copyY }}
          >
            <div className="copy-eyebrow">
              <span /> {t("landing.realtime")}
            </div>
            <h1>
              {t("landing.monitor")}
              <br />
              {t("landing.detect")}
              <br />
              <strong>{t("landing.recover")}</strong>
            </h1>
            <p>{t("landing.description")}</p>
            <a
              className="skip-intro-link"
              href="#sign-in"
              onClick={handleStoryLink}
            >
              {t("landing.goSignIn")} <ArrowRight size={14} />
            </a>
          </motion.div>

          <motion.section
            className="scroll-login-panel"
            style={{
              opacity: loginOpacity,
              pointerEvents: loginPointerEvents,
              scale: loginScale,
              y: loginY,
            }}
          >
            <AuthCard
              authMode={authMode}
              confirmPassword={confirmPassword}
              email={email}
              firstName={firstName}
              lastName={lastName}
              login={login}
              loginLoading={loginLoading}
              message={message}
              onForgotPassword={() => setRecoveryMode("forgot")}
              password={password}
              register={register}
              registerLoading={registerLoading}
              setConfirmPassword={setConfirmPassword}
              setEmail={setEmail}
              setFirstName={setFirstName}
              setLastName={setLastName}
              setPassword={setPassword}
              setAuthMode={setAuthMode}
            />
          </motion.section>

          <motion.div
            className="network-overlay"
            style={{ opacity: networkOpacity, scale: networkScale, x: networkX }}
          >
            <div className="orbit orbit-primary" />
            <div className="orbit orbit-secondary" />
            <div className="orbit orbit-tertiary" />
            <span className="signal-dot signal-one" />
            <span className="signal-dot signal-two" />
            <span className="signal-dot signal-three" />

            {statusNodes.map((node, index) => (
              <div
                className={`service-status ${node.className}`}
                key={node.label}
                style={{ "--status-delay": `${index * 110}ms` }}
              >
                <span className="status-check">
                  <Check size={14} strokeWidth={2.4} />
                </span>
                <span>
                  <strong>{node.label}</strong>
                  <small>{node.detail}</small>
                </span>
              </div>
            ))}
          </motion.div>

          <motion.section
            className="workflow-panel"
            style={{
              opacity: workflowOpacity,
              pointerEvents: workflowPointerEvents,
              y: workflowY,
            }}
          >
            <div className="workflow-shell">
              <div className="support-heading">
                <span>{t("workflow.eyebrow")}</span>
                <h2>{t("workflow.title")}</h2>
                <p>{t("workflow.description")}</p>
              </div>

              <div className="support-grid">
                {featureCards.map((feature, index) => (
                  <ScrollFeatureCard
                    feature={feature}
                    index={index}
                    key={feature.title}
                    progress={sceneProgress}
                  />
                ))}
              </div>
            </div>
          </motion.section>

          <motion.section
            className="architecture-panel"
            style={{ opacity: architectureOpacity, y: architectureY }}
          >
            <div className="architecture-shell">
              <div className="architecture-heading">
                <span>{t("architecture.eyebrow")}</span>
                <h2>{t("architecture.title")}</h2>
              </div>
              <div className="architecture-strip">
                <div>
                  <Globe2 size={28} />
                  <span>{t("architecture.monitor")}</span>
                </div>
                <ArrowRight />
                <div>
                  <Database size={28} />
                  <span>{t("architecture.measure")}</span>
                </div>
                <ArrowRight />
                <div>
                  <Zap size={28} />
                  <span>{t("architecture.notify")}</span>
                </div>
              </div>
            </div>
          </motion.section>

          <motion.div
            className="scroll-cue"
            style={{ opacity: scrollCueOpacity }}
          >
            <span className="scroll-mouse">
              <span />
            </span>
            {t("landing.scroll")}
            <ChevronDown size={16} />
          </motion.div>

          <div className="story-progress" aria-hidden="true">
            <motion.span style={{ scaleY: sceneProgress }} />
          </div>
        </div>
      </section>

      {authMode === "register" && (
        <RegistrationDialog
          confirmPassword={confirmPassword}
          email={email}
          firstName={firstName}
          lastName={lastName}
          login={login}
          loginLoading={loginLoading}
          message={message}
          onClose={() => setAuthMode("login")}
          password={password}
          register={register}
          registerLoading={registerLoading}
          setConfirmPassword={setConfirmPassword}
          setEmail={setEmail}
          setFirstName={setFirstName}
          setLastName={setLastName}
          setPassword={setPassword}
        />
      )}

      {recoveryMode && (
        <AuthRecoveryDialog
          initialMode={recoveryMode}
          onClose={() => {
            setRecoveryMode("");
            window.history.replaceState({}, "", "/");
          }}
          onForgotPassword={forgotPassword}
          onResetPassword={resetPassword}
          onVerifyEmail={verifyEmail}
          token={recoveryToken}
        />
      )}
    </main>
  );
}
