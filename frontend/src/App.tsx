import { useEffect, useRef, useState, type FormEvent, type ReactNode } from "react";
import {
  BrowserRouter,
  Link,
  Navigate,
  Route,
  Routes,
  useLocation,
  useNavigate,
} from "react-router-dom";
import { ApiRequestError, authApi } from "./api";
import { AuthProvider, useAuth } from "./auth";

function Brand({ compact = false }: { compact?: boolean }) {
  return (
    <Link className={`brand${compact ? " brand--compact" : ""}`} to="/" aria-label="Vaultline home">
      <span className="brand__mark" aria-hidden="true">
        <span />
        <span />
        <span />
      </span>
      <span className="brand__name">vaultline</span>
    </Link>
  );
}

function SidebarIcon() {
  return (
    <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <rect x="3" y="4" width="18" height="16" rx="3" />
      <path d="M9 4v16" />
    </svg>
  );
}

type IconName = "overview" | "folder" | "user" | "profile" | "mail" | "badge" | "calendar";

function Icon({ name }: { name: IconName }) {
  const paths: Record<IconName, ReactNode> = {
    overview: <><rect x="3" y="3" width="7" height="7" rx="1.5" /><rect x="14" y="3" width="7" height="7" rx="1.5" /><rect x="3" y="14" width="7" height="7" rx="1.5" /><rect x="14" y="14" width="7" height="7" rx="1.5" /></>,
    folder: <path d="M3 7a2 2 0 0 1 2-2h5l2 2h7a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" />,
    user: <><circle cx="12" cy="8" r="3.5" /><path d="M5 20a7 7 0 0 1 14 0" /></>,
    profile: <><rect x="2.5" y="5" width="19" height="14" rx="2.5" /><circle cx="8" cy="10" r="2" /><path d="M5 16a3 3 0 0 1 6 0m3-6h4m-4 4h4" /></>,
    mail: <><rect x="3" y="5" width="18" height="14" rx="2" /><path d="m4 7 8 6 8-6" /></>,
    badge: <><path d="m12 3 7 3v5c0 5-3 8-7 10-4-2-7-5-7-10V6z" /><path d="m9 12 2 2 4-4" /></>,
    calendar: <><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M7 3v4m10-4v4M3 10h18" /></>,
  };
  return (
    <svg className="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor"
      strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      {paths[name]}
    </svg>
  );
}

function WorkspaceIllustration() {
  function point(u: number, v: number, level = 0) {
    return [64 + 116 * u + 116 * v, 92 - 50 * u + 50 * v + level];
  }
  function line(u1: number, v1: number, u2: number, v2: number, level = 0) {
    return `M${point(u1, v1, level).join(" ")} L${point(u2, v2, level).join(" ")}`;
  }
  function tile(u: number, v: number, level = 0) {
    return [point(u, v, level), point(u + .2, v, level), point(u + .2, v + .2, level), point(u, v + .2, level)]
      .map((p) => p.join(",")).join(" ");
  }
  return (
    <svg className="workspace-illustration" viewBox="0 0 360 240" fill="none" aria-hidden="true">
      <defs>
        <linearGradient id="plane-glass" x1="65" y1="40" x2="290" y2="145" gradientUnits="userSpaceOnUse">
          <stop stopColor="#53c8ff" stopOpacity=".92" />
          <stop offset=".48" stopColor="#227bd4" stopOpacity=".9" />
          <stop offset="1" stopColor="#134b9e" stopOpacity=".95" />
        </linearGradient>
        <linearGradient id="plane-edge" x1="64" y1="90" x2="296" y2="170" gradientUnits="userSpaceOnUse">
          <stop stopColor="#49b8ff" />
          <stop offset="1" stopColor="#164b9c" />
        </linearGradient>
      </defs>
      <g className="plane-guides" stroke="#8ddaff" strokeWidth="1" strokeDasharray="3 5">
        <path d="M34 157 180 221 326 157M49 150 180 208 311 150M64 92v48M180 42v48M296 92v48M180 142v48" />
        <path d="M28 82h16m-8-8v16M316 109h16m-8-8v16" strokeDasharray="none" />
      </g>
      {[48, 24, 0].map((level, index) => (
        <g key={level} className={`glass-plane glass-plane--${index}`} strokeLinejoin="round">
          <polygon points={[point(0, 0, level), point(1, 0, level), point(1, 1, level), point(0, 1, level)].map((p) => p.join(",")).join(" ")}
            fill="url(#plane-glass)" stroke="#a6e7ff" strokeWidth="1.8" />
          <path d={`M${point(0, 0, level).join(" ")} L${point(0, 1, level).join(" ")} L${point(1, 1, level).join(" ")} l0 5 -116 50 -116 -50 Z`}
            fill="url(#plane-edge)" stroke="#80ceff" strokeWidth="1.2" />
          {index === 2 && (
            <g>
              {Array.from({ length: 4 }, (_, i) => (i + 1) / 5).map((n) => (
                <path key={n} d={`${line(n, 0, n, 1)} ${line(0, n, 1, n)}`} stroke="#b4eaff" strokeOpacity=".55" strokeWidth="1" />
              ))}
              <polygon points={tile(.2, .2)} fill="#81e5ff" fillOpacity=".8" stroke="#c9f5ff" />
              <polygon points={tile(.6, .4)} fill="#58caff" fillOpacity=".85" stroke="#c9f5ff" />
              <polygon points={tile(.4, .6)} fill="#4ab8fa" fillOpacity=".75" stroke="#c9f5ff" />
            </g>
          )}
        </g>
      ))}
    </svg>
  );
}

function WorkspaceDrawing() {
  return (
    <svg className="workspace-drawing" viewBox="0 0 440 280" fill="none" aria-hidden="true">
      <g className="drawing-guides" stroke="currentColor" strokeWidth="1" strokeDasharray="4 5">
        <path d="M32 224 239 105 408 202M75 249 281 130M116 268 322 150M35 196 202 292" />
        <path d="M63 108 242 5M378 81 378 205M58 111 58 219M228 14 228 132" />
      </g>
      <g className="drawing-object" stroke="currentColor" strokeWidth="1.5" strokeLinejoin="round">
        <path d="m91 135 139-80 121 70-139 80z" fill="#174a86" />
        <path d="M91 135v38l121 70v-38z" fill="#10396e" />
        <path d="m212 205 139-80v38l-139 80z" fill="#123e78" />
        <path d="m103 119 126-73 109 63-126 73z" fill="#225ca0" />
        <path d="m103 119 109 63v13l-109-63z" fill="#17477f" />
        <path d="m212 182 126-73v13l-126 73z" fill="#16457e" />
        <path d="m118 114 37-21 18 10 64-37 85 49-110 64z" fill="#2869b0" />
        <path d="m118 114 94 54 110-64M212 168v11" />
        <path d="m175 111 57-33 61 35-57 33z" />
        <path d="m191 110 39-22 46 26-39 23zM200 115l39-23M212 122l39-23M224 129l39-23" />
        <path d="m230 200 31-18v13l-31 18zM270 177l57-33M270 185l43-25" />
      </g>
      <g className="drawing-measure" stroke="currentColor" strokeWidth="1">
        <path d="M74 137 74 175M67 140l14-8M67 179l14-8M80 195l124 72M78 187l-5 15M208 259l-8 15" />
        <path d="m222 259 141-81M218 252l8 15M358 170l9 15M353 105l30-18h35" />
        <path d="M34 82h14m-7-7v14M389 230h14m-7-7v14" />
      </g>
    </svg>
  );
}

function AuthLayout({
  title,
  description,
  children,
  footer,
}: {
  title: string;
  description: string;
  children: ReactNode;
  footer: ReactNode;
}) {
  return (
    <main className="auth-page">
      <section className="auth-story" aria-label="About Vaultline">
        <div className="auth-story__top">
          <Brand />
        </div>
        <div className="auth-story__content">
          <div className="blueprint-story">
            <div className="blueprint-story__index">VL / 001 <span>WORKSPACE PLAN</span></div>
            <div className="blueprint-story__figure">
              <WorkspaceDrawing />
            </div>
            <div className="blueprint-story__copy">
              <div className="story-card__label">YOUR DIGITAL SPACE</div>
              <div className="story-card__title">Everything in its right place.</div>
              <div className="story-card__description">A clear, private workspace for your files.</div>
            </div>
          </div>
        </div>
      </section>

      <section className="auth-panel">
        <div className="auth-panel__mobile-brand"><Brand compact /></div>
        <div className="auth-card">
          <div className="auth-card__eyebrow">
            <span className="auth-card__eyebrow-line" />
            ACCOUNT ACCESS
          </div>
          <h1>{title}</h1>
          <p className="auth-card__description">{description}</p>
          {children}
          <div className="auth-card__footer">{footer}</div>
        </div>
        <div className="auth-panel__legal">
          <span>© 2026 Vaultline</span>
          <span>Secure file workspace</span>
        </div>
      </section>
    </main>
  );
}

function Field({
  id,
  label,
  type = "text",
  autoComplete,
  value,
  onChange,
  error,
  maxLength,
  minLength,
}: {
  id: string;
  label: string;
  type?: string;
  autoComplete?: string;
  value: string;
  onChange: (value: string) => void;
  error?: string;
  maxLength?: number;
  minLength?: number;
}) {
  return (
    <div className={`form-field${error ? " form-field--error" : ""}`}>
      <label htmlFor={id}>{label}</label>
      <input
        id={id}
        name={id}
        type={type}
        autoComplete={autoComplete}
        value={value}
        onChange={(event) => onChange(event.target.value)}
        required
        maxLength={maxLength}
        minLength={minLength}
        aria-invalid={Boolean(error)}
        aria-describedby={error ? `${id}-error` : undefined}
      />
      {error && <span className="field-error" id={`${id}-error`}>{error}</span>}
    </div>
  );
}

function ErrorBanner({ children }: { children: ReactNode }) {
  return (
    <div className="error-banner" role="alert">
      <span className="error-banner__icon" aria-hidden="true">!</span>
      <span>{children}</span>
    </div>
  );
}

function SubmitButton({
  loading,
  children,
}: {
  loading: boolean;
  children: ReactNode;
}) {
  return (
    <button className="button button--primary" type="submit" disabled={loading}>
      <span>{loading ? "Please wait" : children}</span>
      {loading && <span className="button__spinner" aria-hidden="true" />}
    </button>
  );
}

function LoginPage() {
  const { signIn } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    if (new TextEncoder().encode(password).length > 72) {
      setError("Password must be no more than 72 UTF-8 bytes.");
      return;
    }

    setLoading(true);
    try {
      await signIn(email.trim(), password);
      const returnTo = location.state?.from?.pathname;
      navigate(typeof returnTo === "string" ? returnTo : "/dashboard", { replace: true });
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Sign in failed. Try again.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <AuthLayout
      title="Welcome back."
      description="Sign in to your workspace and get back to what matters."
      footer={<>New to Vaultline? <Link to="/register">Create an account</Link></>}
    >
      <form className="auth-form" onSubmit={handleSubmit}>
        {error && <ErrorBanner>{error}</ErrorBanner>}
        <Field
          id="email"
          label="Email address"
          type="email"
          autoComplete="email"
          value={email}
          onChange={setEmail}
          maxLength={254}
        />
        <Field
          id="password"
          label="Password"
          type="password"
          autoComplete="current-password"
          value={password}
          onChange={setPassword}
          maxLength={128}
        />
        <SubmitButton loading={loading}>Sign in to workspace</SubmitButton>
      </form>
    </AuthLayout>
  );
}

function RegisterPage() {
  const navigate = useNavigate();
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [created, setCreated] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setFieldErrors({});

    if (password.length < 12) {
      setFieldErrors({ password: "Use at least 12 characters." });
      return;
    }
    if (new TextEncoder().encode(password).length > 72) {
      setFieldErrors({ password: "Password must be no more than 72 UTF-8 bytes." });
      return;
    }

    setLoading(true);
    try {
      await authApi.register({ name: name.trim(), email: email.trim(), password });
      setCreated(true);
    } catch (reason) {
      if (reason instanceof ApiRequestError && reason.fieldErrors) {
        setFieldErrors(reason.fieldErrors);
      }
      setError(
        reason instanceof ApiRequestError && reason.code === "EMAIL_EXISTS"
          ? "An account with this email already exists. Sign in instead."
          : reason instanceof Error
            ? reason.message
            : "Account creation failed. Try again.",
      );
    } finally {
      setLoading(false);
    }
  }

  if (created) {
    return (
      <AuthLayout
        title="You're all set."
        description="Your account has been created. Sign in to open your workspace."
        footer={<>Already have an account? <Link to="/login">Sign in</Link></>}
      >
        <div className="success-panel" role="status">
          <span className="success-panel__icon" aria-hidden="true">✓</span>
          <div>
            <strong>Account created</strong>
            <p>We've saved your details securely. Your next step is to sign in.</p>
          </div>
        </div>
        <button className="button button--primary" onClick={() => navigate("/login", { replace: true })}>
          <span>Continue to sign in</span>
        </button>
      </AuthLayout>
    );
  }

  return (
    <AuthLayout
      title="Make room for more."
      description="Create your account and set up your private workspace."
      footer={<>Already have an account? <Link to="/login">Sign in</Link></>}
    >
      <form className="auth-form auth-form--register" onSubmit={handleSubmit}>
        {error && <ErrorBanner>{error}</ErrorBanner>}
        <Field
          id="name"
          label="Your name"
          autoComplete="name"
          value={name}
          onChange={setName}
          maxLength={255}
          error={fieldErrors.name}
        />
        <Field
          id="email"
          label="Email address"
          type="email"
          autoComplete="email"
          value={email}
          onChange={setEmail}
          maxLength={254}
          error={fieldErrors.email}
        />
        <Field
          id="password"
          label="Create a password"
          type="password"
          autoComplete="new-password"
          value={password}
          onChange={setPassword}
          minLength={12}
          maxLength={128}
          error={fieldErrors.password}
        />
        <p className="password-hint">12 characters minimum · up to 72 UTF-8 bytes</p>
        <SubmitButton loading={loading}>Create your account</SubmitButton>
        <p className="terms-note">By continuing, you agree to keep your account credentials private.</p>
      </form>
    </AuthLayout>
  );
}

function AuthLoading() {
  return (
    <main className="center-state">
      <span className="loader" aria-hidden="true" />
      <p>Restoring your secure session…</p>
    </main>
  );
}

function SessionProblem() {
  const { restoreError, retryRestore, signOut } = useAuth();
  return (
    <main className="center-state">
      <div className="state-card">
        <span className="state-card__mark" aria-hidden="true">!</span>
        <p className="eyebrow">SESSION CHECK</p>
        <h1>We couldn't verify your session.</h1>
        <p>{restoreError}</p>
        <div className="state-card__actions">
          <button className="button button--primary" onClick={retryRestore}>Try again</button>
          <button className="button button--quiet" onClick={signOut}>Return to sign in</button>
        </div>
      </div>
    </main>
  );
}

function ProtectedRoute({ children }: { children: ReactNode }) {
  const { user, isRestoring, restoreError } = useAuth();
  const location = useLocation();
  if (isRestoring) return <AuthLoading />;
  if (restoreError) return <SessionProblem />;
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />;
  return children;
}

function GuestRoute({ children }: { children: ReactNode }) {
  const { user, isRestoring, restoreError } = useAuth();
  if (isRestoring) return <AuthLoading />;
  if (restoreError) return <SessionProblem />;
  if (user) return <Navigate to="/dashboard" replace />;
  return children;
}

function DashboardPage() {
  const { user, signOut } = useAuth();
  const [sidebarCollapsed, setSidebarCollapsed] = useState(() => window.matchMedia("(max-width: 760px)").matches);
  const sidebarToggleRef = useRef<HTMLButtonElement>(null);
  useEffect(() => {
    const mobile = window.matchMedia("(max-width: 760px)");
    function handleBreakpoint(event: MediaQueryListEvent) {
      if (event.matches) setSidebarCollapsed(true);
    }
    function handleEscape(event: KeyboardEvent) {
      if (event.key === "Escape" && mobile.matches && !sidebarCollapsed) {
        setSidebarCollapsed(true);
        sidebarToggleRef.current?.focus();
      }
    }
    mobile.addEventListener("change", handleBreakpoint);
    document.addEventListener("keydown", handleEscape);
    return () => {
      mobile.removeEventListener("change", handleBreakpoint);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [sidebarCollapsed]);
  const [accountMenuOpen, setAccountMenuOpen] = useState(false);
  const accountMenuRef = useRef<HTMLDivElement>(null);
  const accountButtonRef = useRef<HTMLButtonElement>(null);
  useEffect(() => {
    if (!accountMenuOpen) return;
    function handlePointer(event: PointerEvent) {
      if (!accountMenuRef.current?.contains(event.target as Node)) setAccountMenuOpen(false);
    }
    function handleKey(event: KeyboardEvent) {
      if (event.key === "Escape") {
        setAccountMenuOpen(false);
        accountButtonRef.current?.focus();
      }
    }
    document.addEventListener("pointerdown", handlePointer);
    document.addEventListener("keydown", handleKey);
    return () => {
      document.removeEventListener("pointerdown", handlePointer);
      document.removeEventListener("keydown", handleKey);
    };
  }, [accountMenuOpen]);
  if (!user) return null;
  const initials = user.name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase())
    .join("");
  const joined = new Intl.DateTimeFormat(undefined, {
    month: "long",
    year: "numeric",
  }).format(new Date(user.createdAt));

  return (
    <main className={`dashboard${sidebarCollapsed ? " dashboard--collapsed" : ""}`}>
      {!sidebarCollapsed && (
        <button className="sidebar-backdrop" aria-label="Close sidebar" onClick={() => setSidebarCollapsed(true)} />
      )}
      <aside className="sidebar" id="workspace-sidebar">
        <div className="sidebar__header">
          <div className="sidebar__brand"><Brand /></div>
          <button
            ref={sidebarToggleRef}
            className="sidebar-toggle"
            aria-label={sidebarCollapsed ? "Expand sidebar" : "Collapse sidebar"}
            aria-expanded={!sidebarCollapsed}
            aria-controls="workspace-sidebar"
            onClick={() => setSidebarCollapsed((collapsed) => !collapsed)}
          >
            <SidebarIcon />
          </button>
        </div>
        <div className="sidebar__section-label">WORKSPACE</div>
        <nav className="sidebar-nav" aria-label="Workspace navigation">
          <a className="sidebar-nav__item sidebar-nav__item--active" href="#overview" aria-current="page" aria-label="Overview" title="Overview"
            onClick={() => { if (window.matchMedia("(max-width: 760px)").matches) setSidebarCollapsed(true); }}>
            <Icon name="overview" />
            <span className="sidebar-nav__label">Overview</span>
          </a>
          <span className="sidebar-nav__item sidebar-nav__item--disabled" aria-disabled="true" aria-label="Files, coming soon">
            <Icon name="folder" />
            <span className="sidebar-nav__label">Files</span>
            <span className="nav-soon">SOON</span>
          </span>
        </nav>
        <div className="sidebar__bottom">
          <div className="storage-note">
            <span className="storage-note__icon"><Icon name="folder" /></span>
            <strong>Your space is ready</strong>
            <span>File uploads are coming in a future update.</span>
          </div>
          <div className="account-menu" ref={accountMenuRef}>
            <button
              ref={accountButtonRef}
              className="sidebar-account"
              aria-label={`Account menu for ${user.name}`}
              aria-expanded={accountMenuOpen}
              aria-controls={accountMenuOpen ? "account-menu" : undefined}
              onClick={() => setAccountMenuOpen((open) => !open)}
            >
              <span className="avatar">{initials || "U"}</span>
              <span className="sidebar-account__details">
                <strong>{user.name}</strong>
                <span>{user.email}</span>
              </span>
            </button>
            {accountMenuOpen && (
              <div className="account-menu__popover" id="account-menu">
                <div className="account-menu__identity">
                  <strong>{user.name}</strong>
                  <span>{user.email}</span>
                </div>
                <button className="account-menu__action" onClick={signOut}>Sign out</button>
              </div>
            )}
          </div>
        </div>
      </aside>

      <section className="dashboard-main" id="overview">
        <header className="topbar">
          <div className="breadcrumb"><span>Workspace</span><span>/</span><strong>Overview</strong></div>
        </header>

        <div className="dashboard-content">
          <div className="welcome-row">
            <div>
              <h1>Good to see you, {user.name.split(/\s+/)[0]}<span className="welcome-period">.</span></h1>
              <p className="welcome-subtitle">Your workspace overview</p>
            </div>
          </div>

          <section className="workspace-card">
            <div className="workspace-card__art" aria-hidden="true">
              <WorkspaceIllustration />
            </div>
            <div className="workspace-card__copy">
              <h2>Your workspace is ready.</h2>
              <p>
                Your files and folders will appear here when uploads are available.
              </p>
            </div>
          </section>

          <div className="dashboard-grid">
            <section className="info-card">
              <div className="info-card__heading">
                <div className="profile-heading">
                  <span className="profile-heading__icon"><Icon name="profile" /></span>
                  <h2>Your profile</h2>
                </div>
              </div>
              <dl className="profile-list">
                <div><dt><span className="profile-field-icon"><Icon name="user" /></span>Full name</dt><dd>{user.name}</dd></div>
                <div><dt><span className="profile-field-icon"><Icon name="mail" /></span>Email address</dt><dd>{user.email}</dd></div>
                <div><dt><span className="profile-field-icon"><Icon name="badge" /></span>Account type</dt><dd><span className="role-pill">{user.role}</span></dd></div>
                <div><dt><span className="profile-field-icon"><Icon name="calendar" /></span>Member since</dt><dd>{joined}</dd></div>
              </dl>
            </section>
          </div>
        </div>
      </section>
    </main>
  );
}

function LandingRedirect() {
  const { user, isRestoring, restoreError } = useAuth();
  if (isRestoring) return <AuthLoading />;
  if (restoreError) return <SessionProblem />;
  return <Navigate to={user ? "/dashboard" : "/login"} replace />;
}

export function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/" element={<LandingRedirect />} />
          <Route path="/login" element={<GuestRoute><LoginPage /></GuestRoute>} />
          <Route path="/register" element={<GuestRoute><RegisterPage /></GuestRoute>} />
          <Route path="/dashboard" element={<ProtectedRoute><DashboardPage /></ProtectedRoute>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  );
}
