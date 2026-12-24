# Pages — dependency trees

## / (Hoy)
Entry: frontend/features/today/today-view.tsx
- frontend/features/today/today-view.module.css
- frontend/features/equipment/equipment-code.tsx (+ .module.css)
- frontend/features/calendar/{queries,dates,types}.ts
- frontend/features/reports/queries.ts
- frontend/features/rentals/types.ts

## /users (Usuarios, admin)
Entry: frontend/features/users/user-list.tsx
- frontend/features/users/user-list.module.css
- frontend/features/users/user-form.tsx
  - frontend/components/phone-input/phone-input.tsx, phone.ts
  - frontend/features/auth/types.ts
- frontend/features/users/temporary-password-modal.tsx
- frontend/features/users/{api,types}.ts
- frontend/features/auth/auth-context.tsx

## /rentals
Entry: frontend/features/rentals/rental-list.tsx
- rental-list.module.css, rental-status-badge.tsx, financial-status-badge.tsx, types.ts, queries.ts
- frontend/features/equipment/equipment-code.tsx, frontend/features/equipment/types.ts

## /rentals/new
Entry: frontend/features/rentals/rental-form.tsx
- availability-conflicts.tsx, queries.ts, api.ts, types.ts
- frontend/features/photos/delivery-photo-field.tsx
- frontend/features/clients/queries.ts, frontend/features/equipment/queries.ts

## /calendar
Entry: frontend/features/calendar/calendar-view.tsx
- calendar.module.css, queries.ts, dates.ts, types.ts
- frontend/features/equipment/equipment-code.tsx, frontend/features/equipment/queries.ts

## /clients
Entry: frontend/features/clients/client-list.tsx
- client-list.module.css, queries.ts, types.ts

## /equipment
Entry: frontend/features/equipment/equipment-list.tsx
- equipment-code.tsx, equipment-periods.tsx, equipment-status-badge.tsx, queries.ts, types.ts, equipment-list.module.css

All pages render inside frontend/components/operating-shell/operating-shell.tsx (+ .module.css).
