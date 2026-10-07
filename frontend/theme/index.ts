import { createTheme, rem } from '@mantine/core';

export const brandColor = '#9D4148';

export const theme = createTheme({
  primaryColor: 'dark',
  primaryShade: 6,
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
      '#fbf4f4',
      '#f2e2e3',
      '#e7c7c9',
      '#d9a5a9',
      '#c78389',
      '#b5636a',
      '#ad5058',
      brandColor,
      '#87373d',
      '#722e34',
    ],
  },
});

