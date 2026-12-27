import { type ReactNode } from "react";
import { Link } from "react-router-dom";
import { WorkspaceDrawing } from "./BlueprintArt";

export function Brand({ compact = false }: { compact?: boolean }) {
  return (
    <Link className={`brand${compact ? " brand--compact" : ""}`} to="/" aria-label="Vaultline home">
      <svg className="brand__mark" viewBox="0 0 40 40" aria-hidden="true">
        <rect width="40" height="40" rx="12" fill="currentColor" />
        <path d="M8 11h7l5 13 5-13h7L22.5 30h-5z" fill="#fff" />
        <path d="m20 24 3-8 3 5-4 9h-4z" fill="#95d8ff" />
      </svg>
      <span className="brand__name">vaultline</span>
    </Link>
  );
}

export function AuthLayout({ title, description, children, footer }: {
  title: string; description: string; children: ReactNode; footer: ReactNode;
}) {
  return (
    <main className="access-page">
      <header className="access-header">
        <Brand />
      </header>
      <div className="access-layout">
        <section className="access-form">
          <div className="access-form__inner">
            <h1>{title}</h1>
            <p className="access-description">{description}</p>
            {children}
            <div className="access-footer">{footer}</div>
          </div>
        </section>
        <aside className="access-visual" aria-label="About Vaultline">
          <div className="access-visual__grid" aria-hidden="true" />
          <div className="access-visual__heading"><span className="visual-dot" /> Vaultline workspace</div>
          <div className="access-visual__art"><WorkspaceDrawing /></div>
          <div className="access-visual__caption">
            <p>Space for your files.</p>
            <span>A private workspace, designed to stay organized.</span>
          </div>
        </aside>
      </div>
    </main>
  );
}

export function Field({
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

export function ErrorBanner({ children }: { children: ReactNode }) {
  return (
    <div className="error-banner" role="alert">
      <span className="error-banner__icon" aria-hidden="true">!</span>
      <span>{children}</span>
    </div>
  );
}

export function SubmitButton({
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

