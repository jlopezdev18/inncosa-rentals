# Theme

## Part 1 — Token summary
- Library: Mantine v9 theme in `frontend/theme/index.ts`; light only.
- Colors:
  - Primary `inncosa` (Vino Inncosa) shade 7 = #9D4148. Scale: #fbf4f4 #f2e2e3 #e7c7c9 #d9a5a9 #c78389 #b5636a #ad5058 #9D4148 #87373d #722e34
  - Surface "Concreto" #ECEDEB (app background), cards white #fff
  - Ink "Grafito" #23272B (text); hairline #D6D8D4; muted nav text #5d6268
  - red (Atraso, orange-red, overdue/destructive): 6 = #c4320a; 0 #fff1ec
  - green (Disponible): 6 = #2f7d4f; 0 #edf7f1
  - yellow (Señal, maintenance/warnings): 4 #e8a317, 6 #9a6604; 0 #fff8e6
  - gray = Mantine default gray
- Fonts: Barlow 400/500/600/700 (body, `--font-barlow`); Barlow Condensed 600/700 (headings, amounts, `--font-barlow-condensed`). Headings weight 700: h1 36/1.1, h2 30/1.15, h3 22/1.2, h4 18/1.25.
- Radius: xs 2, sm 4, md 6 (default), lg 10, xl 14.
- Shadows: xs 0 1px 0 rgba(35,39,43,.06); sm 0 1px 2px rgba(35,39,43,.08); md 0 6px 20px rgba(35,39,43,.10).
- Spacing: Mantine defaults (xs 10, sm 12, md 16, lg 20, xl 32).
- Breakpoint: sm = 48em — below it, bottom nav; at/above, burgundy sidebar.
- Badges: no uppercase, weight 600. Touch: inputs 16px and buttons ≥40px on coarse pointers.
- Signature: EquipmentCode riveted inventory plate for machine codes.

## Part 2 — Raw sources

### `frontend/theme/index.ts`

```ts
import { createTheme, rem, type MantineColorsTuple } from '@mantine/core';

/** Vino Inncosa: identity and the main action of every screen. */
export const brandColor = '#9D4148';
/** Concreto: app background, a neutral grey that keeps the burgundy from looking pink. */
export const surfaceColor = '#ECEDEB';
/** Grafito: text and structure. */
export const inkColor = '#23272B';

const inncosa: MantineColorsTuple = [
  '#fbf4f4', '#f2e2e3', '#e7c7c9', '#d9a5a9', '#c78389', '#b5636a', '#ad5058', brandColor, '#87373d', '#722e34',
];
/** Atraso: an orange-red kept clearly apart from the brand burgundy. Replaces Mantine's red everywhere. */
const red: MantineColorsTuple = [
  '#fff1ec', '#ffe0d4', '#fcbfa8', '#f79a77', '#ef7448', '#e0561f', '#c4320a', '#a62a08', '#872306', '#6b1c05',
];
/** Disponible. */
const green: MantineColorsTuple = [
  '#edf7f1', '#d6ede0', '#aedbc1', '#82c79f', '#5cb381', '#43a06b', '#2f7d4f', '#276942', '#1f5535', '#174128',
];
/** Señal: safety yellow for maintenance and things about to expire; darker shades keep text readable. */
const yellow: MantineColorsTuple = [
  '#fff8e6', '#ffefc2', '#fde08a', '#f6cb4f', '#e8a317', '#cc8a0c', '#9a6604', '#855703', '#6d4703', '#523502',
];

const sans = 'var(--font-barlow), ui-sans-serif, system-ui, -apple-system, "Segoe UI", sans-serif';
const condensed = 'var(--font-barlow-condensed), var(--font-barlow), ui-sans-serif, system-ui, sans-serif';

export const theme = createTheme({
  primaryColor: 'inncosa',
  primaryShade: 7,
  black: inkColor,
  fontFamily: sans,
  fontFamilyMonospace: 'ui-monospace, "SFMono-Regular", Consolas, monospace',
  headings: {
    fontFamily: condensed,
    fontWeight: '700',
    sizes: {
      h1: { fontSize: rem(36), lineHeight: '1.1' },
      h2: { fontSize: rem(30), lineHeight: '1.15' },
      h3: { fontSize: rem(22), lineHeight: '1.2' },
      h4: { fontSize: rem(18), lineHeight: '1.25' },
    },
  },
  defaultRadius: 'md',
  radius: { xs: rem(2), sm: rem(4), md: rem(6), lg: rem(10), xl: rem(14) },
  shadows: {
    xs: '0 1px 0 rgba(35, 39, 43, 0.06)',
    sm: '0 1px 2px rgba(35, 39, 43, 0.08)',
    md: '0 6px 20px rgba(35, 39, 43, 0.10)',
  },
  colors: { inncosa, red, green, yellow },
  components: {
    Badge: {
      styles: { root: { textTransform: 'none', fontWeight: 600, letterSpacing: 0 } },
    },
    Card: {
      defaultProps: { radius: 'md' },
    },
    Title: {
      styles: { root: { letterSpacing: '0.005em' } },
    },
  },
});

```

### `frontend/app/globals.css`

```css
:root {
  color-scheme: light;
  --app-surface: #ecedeb;
  --app-ink: #23272b;
  --app-hairline: #d6d8d4;
  --bottom-nav-height: 64px;
  --safe-bottom: env(safe-area-inset-bottom, 0px);

  /* FullCalendar classic theme, in the app's palette. */
  --fc-classic-button: var(--app-ink);
  --fc-classic-button-border: var(--app-ink);
  --fc-classic-button-strong: var(--mantine-color-inncosa-7);
  --fc-classic-button-strong-border: var(--mantine-color-inncosa-8);
  --fc-classic-button-outline: rgba(157, 65, 72, 0.45);
  --fc-classic-primary: var(--mantine-color-inncosa-7);
  --fc-classic-today: rgba(232, 163, 23, 0.14);
  --fc-classic-now: var(--mantine-color-red-6);
  --fc-classic-foreground: var(--app-ink);
  --fc-classic-border: var(--app-hairline);
}

* {
  box-sizing: border-box;
}

html,
body {
  min-height: 100%;
}

body {
  margin: 0;
  background: var(--app-surface);
  color: var(--app-ink);
  font-variant-numeric: lining-nums;
  -webkit-tap-highlight-color: transparent;
}

a {
  color: inherit;
  text-decoration: none;
}

/* Amounts line up digit by digit in tables and summaries. */
.money {
  font-variant-numeric: tabular-nums lining-nums;
  white-space: nowrap;
}

/* Touch screens: 16px inputs avoid iOS zooming on focus, and small buttons stay tappable. */
@media (pointer: coarse) {
  .mantine-Input-input {
    font-size: max(16px, var(--input-fz, 16px));
  }

  .mantine-Button-root {
    min-height: 2.5rem;
  }

  .mantine-ActionIcon-root {
    min-height: 2.5rem;
    min-width: 2.5rem;
  }
}

.fc .fc-toolbar-title {
  font-family: var(--font-barlow-condensed), sans-serif;
  font-weight: 700;
  text-transform: capitalize;
}

```
