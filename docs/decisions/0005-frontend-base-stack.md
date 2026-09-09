# Decisión 0005 - Stack base del frontend

## Estado

Aprobada para el MVP.

## Contexto

El frontend debe ser una PWA moderna, responsive y mantenible. La lógica de negocio principal vivirá en Spring Boot, por lo que el frontend se enfocará en experiencia de usuario, formularios, navegación y consumo de API.

## Decisión

La base del frontend usa:

- Next.js con App Router.
- TypeScript en modo estricto.
- Mantine para componentes visuales y tema.
- Mantine Form, Dates, Notifications y Dropzone para necesidades aprobadas del producto.
- TanStack Query para consumo de API y caché cliente.
- Tabler Icons para iconografía.
- CSS Modules para personalizaciones locales.
- npm como gestor de paquetes inicial.

## Compatibilidad

- Next.js se fijó en `16.3.4`.
- React y React DOM se fijaron en `19.2.8`.
- Mantine se fijó en `9.6.0`, compatible con React `^19.2.0`.
- TypeScript se fijó en `6.0.3`, no en `7.0.2`, porque `typescript-eslint` todavía no soporta TypeScript 7.
- ESLint se fijó en `9.39.5` porque los plugins usados por `eslint-config-next@16.3.4` todavía no funcionan correctamente con ESLint 10.

## Consecuencias

- El proyecto compila y pasa typecheck, lint y build.
- Hay una decisión temporal de compatibilidad alrededor de TypeScript y ESLint.
- Antes de actualizar TypeScript o ESLint se debe volver a verificar compatibilidad con `eslint-config-next`.

