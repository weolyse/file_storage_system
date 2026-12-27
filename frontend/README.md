# Vaultline frontend

React + TypeScript + Vite UI for the file-storage MVP. The frontend is split into route composition, shared presentation, page composition, and a token-based CSS layer. Existing route paths and API integration remain in the app entry layer.

## Structure

| Path | Responsibility |
| --- | --- |
| `src/main.tsx` | React DOM entry and global stylesheet entry point |
| `src/App.tsx`, `src/routes.tsx` | Route table and route presentation states |
| `src/pages/LoginPage.tsx`, `src/pages/RegisterPage.tsx` | Login and registration screen composition |
| `src/pages/DashboardPage.tsx` | Dashboard composition and responsive sidebar |
| `src/components/ui.tsx` | Reused brand, layout, field, alert, and submit controls |
| `src/components/Icons.tsx` | Typed Lucide icon registry |
| `src/components/BlueprintArt.tsx` | Interactive React SVG illustration |
| `src/components/ProfileDialog.tsx` | Profile dialog opened from the account menu |
| `public/art/vault-study.svg` | Static illustration for design handoff |
| `src/styles.css` | CSS entry point |
| `src/styles/` | Design tokens, reset/accessibility, common controls, auth layout, dashboard layout |
| `tests/dashboard-ui.spec.ts` | Browser checks for responsive dashboard presentation and UI controls |
| `preview.html`, `src/preview.tsx` | Development-only dashboard preview with local sample data |

## Design foundation

The editable [Vaultline frontend design in Figma](https://www.figma.com/design/ltUPUhxmiRUxRY2IPBt6vb) contains desktop and mobile screens, the account menu, profile dialog, form states, and shared components. Update the Figma frames when the React UI changes.

CSS custom properties in `src/styles/tokens.css` define the current palette and shared visual values. Component and page styles reference those tokens. Shared controls live in `components/ui.tsx`, and icons use named components from Lucide React.

The visual system uses cobalt accents and pale neutral surfaces. Account screens use an interactive architectural file illustration. The dashboard uses a separate folder illustration in its file-space section. The account menu opens the profile dialog. The mobile sidebar opens as an overlay and can be dismissed with Escape or its backdrop. Animations respect `prefers-reduced-motion`.

## Local work

```sh
npm install
npx playwright install chromium
npm run dev
npm run build
npm test
npm run test:ui
```

The dashboard design preview is available at `/preview.html` while the Vite server is running. It uses non-account sample data and does not call the backend.

The static visual reference in `design/vaultline-reference.html` contains sign-in, registration, dashboard and profile frames for Figma handoff. Regenerate it with `node design/export-figma.mjs` from the frontend directory after changing the visual system.

For backend endpoints, project-wide setup, and cross-service architecture, see the repository [README](../README.md).
