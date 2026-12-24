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
