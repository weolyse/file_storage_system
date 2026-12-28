import { readFileSync, writeFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, resolve } from "node:path";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { LayoutGrid, Folder, PanelLeft } from "lucide-react";

const root = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const styles = ["tokens", "base", "components", "auth", "dashboard"]
  .map((name) => readFileSync(resolve(root, "src/styles", name + ".css"), "utf8")).join("\n");
const art = "data:image/svg+xml;base64," + readFileSync(resolve(root, "public/art/vault-study.svg")).toString("base64");
const folderArt = "data:image/svg+xml;base64," + readFileSync(resolve(root, "public/art/folder-study.svg")).toString("base64");
const brand = `<span class="brand"><svg class="brand__mark" viewBox="0 0 40 40"><rect width="40" height="40" rx="12" fill="#354ee8"/><path d="M8 11h7l5 13 5-13h7L22.5 30h-5z" fill="#fff"/><path d="m20 24 3-8 3 5-4 9h-4z" fill="#95d8ff"/></svg><span class="brand__name">vaultline</span></span>`;
const icon = (component) => renderToStaticMarkup(createElement(component, { className: "ui-icon", size: 20, strokeWidth: 1.8 }));
const field = (label) => `<div class="form-field"><label>${label}</label><input></div>`;
function access(register) {
  return `<main class="access-page"><header class="access-header">${brand}</header>
    <div class="access-layout"><section class="access-form"><div class="access-form__inner">
    <h1>${register ? "Create an account" : "Sign in to Vaultline"}</h1>
    <p class="access-description">${register ? "Set up your Vaultline account to get started." : "Enter your account details to open your file workspace."}</p>
    <div class="auth-form ${register ? "auth-form--register" : ""}">${register ? field("Your name") : ""}${field("Email address")}${field(register ? "Create a password" : "Password")}
    ${register ? '<p class="password-hint">12 characters minimum · up to 72 UTF-8 bytes</p>' : ""}
    <div class="button button--primary">${register ? "Create your account" : "Sign in to workspace"}</div></div>
    <div class="access-footer">${register ? "Already have an account? <a>Sign in</a>" : "New to Vaultline? <a>Create an account</a>"}</div>
    </div></section><aside class="access-visual"><div class="access-visual__grid"></div>
    <div class="access-visual__heading"><span class="visual-dot"></span> Vaultline workspace</div>
    <div class="access-visual__art"><img class="workspace-drawing" src="${art}"></div>
    <div class="access-visual__caption"><p>Space for your files.</p><span>A private workspace, designed to stay organized.</span></div>
    </aside></div></main>`;
}
const fields = [["Full name", "Alex Morgan"], ["Email address", "alex@example.com"], ["Account type", "USER"], ["Member since", "January 2026"]];
const dashboard = `<main class="dashboard"><aside class="sidebar"><div class="sidebar__header"><div class="sidebar__brand">${brand}</div><div class="sidebar-toggle">${icon(PanelLeft)}</div></div>
  <div class="sidebar__section-label">WORKSPACE</div><nav class="sidebar-nav"><div class="sidebar-nav__item sidebar-nav__item--active">${icon(LayoutGrid)} Overview</div>
  <div class="sidebar-nav__item sidebar-nav__item--disabled">${icon(Folder)} Files <span class="nav-soon">SOON</span></div></nav>
  <div class="sidebar__bottom"><div class="account-menu"><div class="sidebar-account"><span class="avatar">AM</span><span class="sidebar-account__details"><strong>Alex Morgan</strong><span>alex@example.com</span></span></div></div></div></aside>
  <section class="dashboard-main"><header class="topbar"><div class="breadcrumb"><span>Workspace</span> / <strong>Overview</strong></div></header>
  <div class="dashboard-content"><div class="welcome-row"><p class="welcome-kicker">Workspace</p><h1>Overview<span class="welcome-period">.</span></h1><p class="welcome-subtitle">Welcome back, Alex.</p></div>
  <div class="dashboard-grid"><section class="files-panel"><div class="files-panel__header"><div class="files-panel__title"><span class="files-panel__icon">${icon(Folder)}</span><h2>Files &amp; folders</h2></div><span class="availability-label">Coming soon</span></div>
  <div class="files-panel__empty"><div class="files-panel__art"><img src="${folderArt}"></div><h3>Your file space</h3><p>Files and folders will appear here when uploads are available.</p></div></section>
  </div>
  </div></section></main>`;
const profile = `${dashboard}<div class="profile-reference-overlay"><div class="profile-dialog">
  <div class="profile-dialog__content"><div class="profile-dialog__header"><div class="profile-heading">
  <span class="profile-avatar">AM</span><div><h2>Your profile</h2><p>Account details</p></div></div></div>
  <dl class="profile-list">${fields.map(([label, value]) => `<div><dt>${label}</dt><dd>${value}</dd></div>`).join("")}</dl>
  </div></div></div>`;
const document = `<!doctype html><html lang="en"><head><meta charset="utf-8"><title>Vaultline screens</title><style>
${styles}
body { background: #e0e4ee; }
.figma-frame { position: relative; width: 1440px; height: 900px; overflow: hidden; margin-bottom: 32px; }
.figma-frame .access-page, .figma-frame .dashboard { min-height: 900px; }
.figma-frame .access-layout { min-height: 764px; }
.figma-frame .sidebar { position: absolute; }
.profile-reference-overlay { position: absolute; inset: 0; display: grid; place-items: center; background: #101b4b65; }
.profile-reference-overlay .profile-dialog { position: relative; }
</style></head><body><div class="figma-frame" data-name="Sign in">${access(false)}</div>
<div class="figma-frame" data-name="Registration">${access(true)}</div><div class="figma-frame" data-name="Dashboard">${dashboard}</div>
<div class="figma-frame" data-name="Profile dialog">${profile}</div></body></html>`;
writeFileSync(resolve(root, "design/vaultline-reference.html"), document);
