# Inncosa Rentas — Design System

## Product context
Internal mobile-first PWA for Ferretería Inncosa (Honduras) to control rentals of construction machines and equipment. Spanish (es-HN) UI. Used by the owner/admins and counter employees, mostly on phones in the yard, also on desktop at the counter.

Key pages: Hoy (home: overdue, leaving today, returning today, next 6 days, amount receivable), Rentas (list, new, detail with payments/extensions), Calendario (machine occupancy calendar), Máquinas, Clientes, Reportes, Usuarios (admin only).

JTBD: register a rental fast, know which machines leave/return today, see availability on the calendar, collect balances, and (admin) control who can do what.

## Brand & color (hard constraints)
- Primary "Vino Inncosa" #9D4148 (hover/darker #87373d, deepest #722e34; tints #fbf4f4, #f2e2e3, #e7c7c9). Used for the main action of each screen, active nav, desktop sidebar background.
- Background "Concreto" #ECEDEB. Cards/surfaces white #FFFFFF with 1px border #D6D8D4.
- Text "Grafito" #23272B; secondary/dimmed text #5d6268 / Mantine gray-6 (#868e96).
- Status colors: red/orange "Atraso" #C4320A (overdue, destructive; tint #fff1ec) — never use the brand burgundy for errors. Green "Disponible" #2f7d4f (tint #edf7f1). Yellow "Señal" #e8a317 with dark text #9a6604 (tint #fff8e6) for warnings/maintenance. Neutral gray badges for secondary info.
- No gradients, no purple/blue/neon, no glassmorphism.

## Typography
- Body: Barlow 400/500/600/700.
- Headings, big numbers, amounts, counters: Barlow Condensed 600/700. h1 36px/1.1, h2 30px, h3 22px, h4 18px.
- Badges: sentence case, weight 600, no uppercase.

## Shape, spacing, elevation
- Radius: 4px small, 6px default (cards, inputs, buttons), 10px large (sheets), pill for avatars.
- Spacing scale 10/12/16/20/32. Page padding 16 on phone, 32 on desktop; content max-width 1280.
- Shadows minimal: 0 1px 2px rgba(35,39,43,.08); overlays 0 6px 20px rgba(35,39,43,.10). Prefer borders over shadows.

## Layout shell
- Header: white, 56px phone / 64px desktop, bottom hairline; Inncosa logo + "Rentas" wordmark in burgundy Barlow Condensed with a 2px burgundy left rule; avatar (burgundy, initials) + name + role on the right.
- Desktop (≥768px): 232px burgundy sidebar, white text links with icons (Hoy, Rentas, Calendario, Máquinas, Clientes, Reportes, Usuarios); active link is a white pill with burgundy text; outlined white "Nueva renta" button below.
- Phone: fixed white bottom bar with 5 slots — Hoy, Rentas, center burgundy "Nueva renta" button, Máquinas, Más (bottom sheet with the rest).
- Touch targets ≥ 44px. Inputs 16px font on touch.

## Components & patterns
- Mantine v9 look: Button (filled burgundy primary, default = white with gray border), Card withBorder, Table on desktop / stacked cards on phone, Badge light variants, SegmentedControl, Switch, Checkbox, Menu with dots action icon, Modal, bottom Drawer on phone.
- Icons: Tabler icons, stroke 1.7–2.
- Signature element: EquipmentCode — machine code drawn as a riveted inventory plate (light #f7f7f5 fill, 1px Grafito border, 3px radius, Barlow Condensed 700, small rivet dots each side). Use wherever a machine appears.
- Section cards with a header row: title in Barlow Condensed + a count chip on the right.
- Copy is short, direct Spanish ("Nueva renta", "Guardar cambios", "Sin acceso").

## Motion
Subtle only: 150ms color/background transitions; sheets slide up. No decorative animation.
