import { StrictMode, useState } from "react";
import { createRoot } from "react-dom/client";
import { MemoryRouter } from "react-router-dom";
import { DashboardView } from "./pages/DashboardPage";
import "./styles.css";

function Preview() {
  const [signedOut, setSignedOut] = useState(false);
  if (signedOut) {
    return <main className="preview-ended"><p>Dashboard preview ended</p><button className="button button--primary" onClick={() => setSignedOut(false)}>Show preview again</button></main>;
  }
  return (
    <MemoryRouter>
      <DashboardView
        user={{ name: "Alex Morgan", email: "alex@example.com", role: "USER", createdAt: "2026-01-15T00:00:00Z" }}
        onSignOut={() => setSignedOut(true)}
      />
    </MemoryRouter>
  );
}

createRoot(document.getElementById("root")!).render(<StrictMode><Preview /></StrictMode>);
