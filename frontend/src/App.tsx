import { BrowserRouter, Navigate, Route, Routes, useLocation } from "react-router-dom";
import { useRef, type ReactNode } from "react";
import { AuthProvider } from "./auth";
import { DashboardPage } from "./pages/DashboardPage";
import { LoginPage } from "./pages/LoginPage";
import { RegisterPage } from "./pages/RegisterPage";
import { GuestRoute, LandingRedirect, ProtectedRoute } from "./routes";

function RouteMotion({ children }: { children: ReactNode }) {
  const { pathname } = useLocation();
  const initialMotion = useRef(true);
  return (
    <div className="route-stage" key={pathname}>
      <div
        className={`route-transition${initialMotion.current ? " route-transition--initial" : ""}`}
        aria-hidden="true"
        onAnimationEnd={(event) => {
          if (event.target === event.currentTarget) initialMotion.current = false;
        }}
      >
        <span className="route-transition__mark">
          <svg viewBox="0 0 40 40" aria-hidden="true">
            <rect width="40" height="40" rx="12" fill="currentColor" />
            <path d="M8 11h7l5 13 5-13h7L22.5 30h-5z" fill="#fff" />
          </svg>
        </span>
      </div>
      {children}
    </div>
  );
}

export function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <RouteMotion><Routes>
          <Route path="/" element={<LandingRedirect />} />
          <Route path="/login" element={<GuestRoute><LoginPage /></GuestRoute>} />
          <Route path="/register" element={<GuestRoute><RegisterPage /></GuestRoute>} />
          <Route path="/dashboard" element={<ProtectedRoute><DashboardPage /></ProtectedRoute>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes></RouteMotion>
      </AuthProvider>
    </BrowserRouter>
  );
}
