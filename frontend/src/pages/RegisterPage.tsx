import { AuthLayout, Field, ErrorBanner, SubmitButton } from "../components/ui";
import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ApiRequestError, authApi } from "../api";

export function RegisterPage() {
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
      title="Create an account"
      description="Set up your Vaultline account to get started."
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
      </form>
    </AuthLayout>
  );
}

