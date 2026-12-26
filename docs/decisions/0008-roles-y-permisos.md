# 0008 — Roles SUPERADMIN / ADMIN / USER con permisos por usuario

Fecha: 2026-12-24. Reemplaza los roles `ADMIN` / `EMPLOYEE` de la decisión 0007; el resto de 0007 sigue vigente.

## Contexto

No todos los que usan la app deben poder hacer lo mismo. Por ejemplo, alguien de mostrador solo
debe agregar clientes, crear rentas y ver el calendario de las máquinas. Con dos roles fijos no se podía.

## Decisión

- Tres roles:
  - `SUPERADMIN`: todo, incluido gestionar administradores y anular pagos.
  - `ADMIN`: todo menos anular pagos. Crea y edita usuarios `USER` y elige sus permisos.
  - `USER`: solo los permisos que le dio un administrador.
- 15 permisos (`Permission` en el backend, `permissions.ts` en el frontend):
  `CLIENTS_VIEW`, `CLIENTS_CREATE`, `CLIENTS_EDIT`, `RENTALS_VIEW`, `RENTALS_CREATE`, `RENTALS_EDIT`,
  `RENTALS_CANCEL` (agregado con la cancelación de rentas, V16), `PAYMENTS_REGISTER`, `PAYMENTS_VOID`, `CALENDAR_VIEW`, `EQUIPMENT_VIEW`, `EQUIPMENT_EDIT`,
  `EQUIPMENT_STATUS`, `REPORTS_VIEW`, `AUDIT_VIEW`. `PAYMENTS_VOID` es exclusivo del superadmin y no se
  puede dar a un `USER`.
- Los permisos de cada `USER` se guardan en `user_permissions`. Los de `SUPERADMIN` y `ADMIN` salen del rol.
- Spring Security da al usuario una autoridad `PERM_*` por permiso y `SecurityConfig` exige la del endpoint.
  Leer clientes y máquinas también se permite con `RENTALS_CREATE` / `RENTALS_EDIT`, porque el formulario
  de renta los necesita.
- La sesión vuelve a leer al usuario en cada petición, así que un cambio de permisos aplica en la siguiente.
- La app oculta las secciones y botones sin permiso, y muestra «Sin acceso» si se abre la ruta directamente.
- Perfiles rápidos en la pantalla del usuario (Mostrador, Entregas, Cobros, Personalizado). Solo rellenan
  los interruptores; no se guardan.
- Nadie puede cambiar su propio rol, desactivarse ni darse una contraseña temporal.

## Migración (V14)

- `EMPLOYEE` pasa a `USER` con todos los permisos que se pueden dar, o sea lo mismo que podía hacer antes.
- El primer `ADMIN` creado pasa a `SUPERADMIN`; los demás siguen como `ADMIN` y dejan de poder anular pagos.
