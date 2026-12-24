# Routes (Next.js App Router, `frontend/app/`)

All routes except login/forgot/reset render inside OperatingShell via AuthGate.

| Path | Page file | Component | Notes |
|---|---|---|---|
| `/` | app/page.tsx | features/today/today-view.tsx `TodayView` | "Hoy" home: date title, Por cobrar amount, Atrasadas / Salen hoy / Regresan hoy / Próximos 6 días sections |
| `/rentals` | app/rentals/page.tsx | features/rentals/rental-list.tsx | rental list with status chips + search |
| `/rentals/new` | app/rentals/new/page.tsx | features/rentals/rental-form.tsx | new rental |
| `/rentals/[id]` | app/rentals/[id]/page.tsx | features/rentals/rental-detail.tsx | detail, payments, extensions |
| `/rentals/[id]/edit` | app/rentals/[id]/edit/page.tsx | rental-form | |
| `/calendar` | app/calendar/page.tsx | features/calendar/calendar-view.tsx | FullCalendar machine occupancy |
| `/equipment` | app/equipment/page.tsx | features/equipment/equipment-list.tsx | machines |
| `/equipment/new`, `/equipment/[id]/edit`, `/equipment/[id]/calendar` | | equipment-editor / calendar | |
| `/clients`, `/clients/new`, `/clients/[id]/edit` | | features/clients/* | |
| `/reports` | app/reports/page.tsx | features/reports/reports-dashboard.tsx | tabs |
| `/users` | app/users/page.tsx | features/users/user-list.tsx | ADMIN only: users table, create/edit modal with role SegmentedControl |
| `/login`, `/forgot-password`, `/reset-password`, `/change-password` | | features/auth/* | AuthLayout, no shell |

Current roles: `ADMIN` (Administrador), `EMPLOYEE` (Empleado) in features/auth/types.ts.
