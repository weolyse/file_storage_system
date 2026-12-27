import { type ReactNode } from "react";
import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "./auth";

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

export function ProtectedRoute({ children }: { children: ReactNode }) {
  const { user, isRestoring, restoreError } = useAuth();
  const location = useLocation();
  if (isRestoring) return <AuthLoading />;
  if (restoreError) return <SessionProblem />;
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />;
  return children;
}

export function GuestRoute({ children }: { children: ReactNode }) {
  const { user, isRestoring, restoreError } = useAuth();
  if (isRestoring) return <AuthLoading />;
  if (restoreError) return <SessionProblem />;
  if (user) return <Navigate to="/dashboard" replace />;
  return children;
}

export function LandingRedirect() {
  const { user, isRestoring, restoreError } = useAuth();
  if (isRestoring) return <AuthLoading />;
  if (restoreError) return <SessionProblem />;
  return <Navigate to={user ? "/dashboard" : "/login"} replace />;
}

