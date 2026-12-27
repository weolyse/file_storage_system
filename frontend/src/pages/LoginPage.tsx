import { AuthLayout, Field, ErrorBanner, SubmitButton } from "../components/ui";
import { useState, type FormEvent } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../auth";

export function LoginPage() {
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
      title="Sign in to Vaultline"
      description="Enter your account details to open your file workspace."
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

