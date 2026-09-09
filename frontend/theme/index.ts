import { createTheme, rem } from '@mantine/core';

export const theme = createTheme({
  primaryColor: 'blue',
  fontFamily: 'Inter, ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif',
  headings: {
    fontFamily: 'Inter, ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif',
    fontWeight: '700',
  },
  defaultRadius: 'md',
  radius: {
    xs: rem(2),
    sm: rem(4),
    md: rem(6),
    lg: rem(8),
    xl: rem(8),
  },
  shadows: {
    md: '0 8px 24px rgba(15, 23, 42, 0.08)',
  },
  colors: {
    inncosa: [
      '#eef6ff',
      '#d9ebff',
      '#afd6ff',
      '#80bfff',
      '#5dadfb',
      '#439ff7',
      '#2f92ef',
      '#1f7ed6',
      '#1764ad',
      '#124f89',
    ],
  },
});

