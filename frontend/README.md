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
- `npm run test:pwa`: verifica las politicas de cache y navegacion del service worker con Node.js.

## Estado

Base creada para `MVP-005`.

Gestion de maquinas implementada en `MVP-007` y clientes en `MVP-008`.

PWA basica e identidad visual implementadas en `MVP-018`: logo original, menu lateral
rojo y botones principales gris oscuro. La paleta `inncosa` se reserva para la marca;
los colores de estados, advertencias, errores y acciones destructivas conservan su significado.

## PWA e instalacion

- Manifiesto en `/manifest.webmanifest`; un unico worker en `/sw.js` con alcance `/`.
- Registro solo en produccion; verificar con `npm run build` y `npm run start`.
- Requiere HTTPS o localhost. HTTP mediante IP de red no habilita service workers.
- El menu ofrece instalar cuando el navegador emite `beforeinstallprompt`, o ayuda
  para el menu de Chrome/Edge y Compartir → Agregar a inicio en Safari de iPhone/iPad.
- Cache Storage contiene solo logo, iconos, manifiesto y `/offline.html`.
- Una navegacion completa sin conexion muestra una pagina autonoma con Reintentar;
  la direccion original se conserva. La pantalla abierta muestra un aviso de desconexion.
- No se almacenan APIs, datos privados ni operaciones pendientes. Sincronizacion y
  push se implementaran en sus tickets posteriores.

Al cambiar un recurso precargado, incrementar la version en `public/sw.js`. El worker
nuevo espera el cierre de las pestanas del anterior; no fuerza recargas de formularios.
Si se reutiliza el mismo origen para `npm run dev`, retirar manualmente el worker
anterior desde DevTools → Application → Service Workers antes de desarrollar.

El logo en `public/brand/inncosa-logo.png` es una copia exacta de la imagen suministrada.
Para regenerar los iconos desde esa copia, conservando proporciones y degradado:

```powershell
node scripts/pwa-icons.mjs public/brand/inncosa-logo.png
```

El script usa `sharp`, instalado con Next.js, y genera los PNG de 192/512 pixeles,
maskable de 512 y Apple Touch Icon de 180, centrados sobre blanco.
Ver [resultados y pruebas manuales de MVP-018](../docs/mvp-018-verification.md).

## Clientes

- `/clients`: listado con busqueda por nombre, identidad, telefono o RTN.
- `/clients/new`: registro con nombre, identidad y telefono obligatorios.
- `/clients/{id}/edit`: edicion de todos los datos del cliente.
- Direccion, RTN, correo y notas son opcionales.
- Las peticiones `/api/v1/*` se redirigen a Spring Boot usando `SPRING_API_URL`
  (por defecto `http://127.0.0.1:8080`).

El testeo de la UI de clientes queda a cargo del usuario. Ver [guia de verificacion](../docs/mvp-008-verification.md).
