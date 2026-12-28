import { useEffect, useRef, useState } from "react";
import { useAuth } from "../auth";
import { Brand } from "../components/ui";
import { Icon, SidebarIcon } from "../components/Icons";
import { ProfileDialog } from "../components/ProfileDialog";
import { LogOut } from "lucide-react";

export function DashboardPage() {
  const { user, signOut } = useAuth();
  return user ? <DashboardView user={user} onSignOut={signOut} /> : null;
}

type DashboardViewProps = {
  user: { name: string; email: string; role: string; createdAt: string };
  onSignOut: () => void;
};

export function DashboardView({ user, onSignOut }: DashboardViewProps) {
  const [sidebarCollapsed, setSidebarCollapsed] = useState(() => window.matchMedia("(max-width: 760px)").matches);
  const sidebarToggleRef = useRef<HTMLButtonElement>(null);
  useEffect(() => {
    const mobile = window.matchMedia("(max-width: 760px)");
    function handleBreakpoint(event: MediaQueryListEvent) {
      if (event.matches) setSidebarCollapsed(true);
    }
    function handleEscape(event: KeyboardEvent) {
      if (event.key === "Escape" && mobile.matches && !sidebarCollapsed && !document.querySelector("dialog[open]")) {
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
  const [profileOpen, setProfileOpen] = useState(false);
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
  const initials = user.name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase())
    .join("");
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
                <button className="account-menu__action" onClick={() => {
                  setAccountMenuOpen(false);
                  setProfileOpen(true);
                }}><Icon name="profile" />Your profile</button>
                <button className="account-menu__action" onClick={onSignOut}>
                  <LogOut size={20} strokeWidth={1.8} aria-hidden="true" />Sign out
                </button>
              </div>
            )}
          </div>
        </div>
      </aside>

      <section className="dashboard-main" id="overview">
        <header className="topbar">
          <button className="mobile-sidebar-toggle" aria-label="Open sidebar" aria-expanded={!sidebarCollapsed}
            aria-controls="workspace-sidebar" onClick={() => setSidebarCollapsed(false)}>
            <SidebarIcon />
          </button>
          <div className="breadcrumb"><span>Workspace</span><span>/</span><strong>Overview</strong></div>
        </header>

        <div className="dashboard-content">
          <div className="welcome-row">
            <p className="welcome-kicker">Workspace</p>
            <h1>Overview<span className="welcome-period">.</span></h1>
            <p className="welcome-subtitle">Welcome back, {user.name.split(/\s+/)[0]}.</p>
          </div>

          <div className="dashboard-grid">
            <section className="files-panel" aria-labelledby="files-heading">
              <div className="files-panel__header">
                <div className="files-panel__title">
                  <span className="files-panel__icon"><Icon name="folder" /></span>
                  <h2 id="files-heading">Files &amp; folders</h2>
                </div>
                <span className="availability-label">Coming soon</span>
              </div>
              <div className="files-panel__empty">
                <div className="files-panel__art" aria-hidden="true">
                  <img src="/art/folder-study.svg" alt="" />
                </div>
                <h3>Your file space</h3>
                <p>Files and folders will appear here when uploads are available.</p>
              </div>
            </section>

          </div>
        </div>
      </section>
      {profileOpen && <ProfileDialog user={user} initials={initials} onClose={() => {
        setProfileOpen(false);
        requestAnimationFrame(() => accountButtonRef.current?.focus());
      }} />}
    </main>
  );
}

