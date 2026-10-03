# Frontend

Aplicación PWA de Inncosa Rentas.

Tecnologías aprobadas para esta carpeta:

- Next.js.
- TypeScript en modo estricto.
- App Router.
- Mantine UI.
- TanStack Query.
- CSS Modules.

Restricciones:

- No Tailwind CSS.
- No Shadcn.
- No Material UI.
- No Serwist.
- No `next-pwa`.

El frontend consumirá únicamente la API de Spring Boot para reglas del negocio.

## Scripts

- `npm run dev`: inicia el servidor local de desarrollo.
- `npm run build`: compila la aplicación para producción.
- `npm run start`: ejecuta el build de producción.
- `npm run lint`: revisa reglas de ESLint.
- `npm run typecheck`: ejecuta TypeScript en modo estricto.

## Estado

Base creada para `MVP-005`.

Gestion de maquinas implementada en `MVP-007` y clientes en `MVP-008`.

## Clientes

- `/clients`: listado con busqueda por nombre, identidad, telefono o RTN.
- `/clients/new`: registro con nombre, identidad y telefono obligatorios.
- `/clients/{id}/edit`: edicion de todos los datos del cliente.
- Direccion, RTN, correo y notas son opcionales.
- Las peticiones `/api/v1/*` se redirigen a Spring Boot usando `SPRING_API_URL`
  (por defecto `http://127.0.0.1:8080`).

El testeo de la UI de clientes queda a cargo del usuario. Ver [guia de verificacion](../docs/mvp-008-verification.md).
