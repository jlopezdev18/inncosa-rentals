# Verificacion de MVP-015

Fecha: 2026-11-09, America/Tegucigalpa.

Rama: `jolopez181999/jos-19-mvp-015-implementar-fotografias-con`, creada desde
`main` actualizado en `8d28f1f5`. Ticket: JOS-19.

## Comportamiento implementado

- Una principal por maquina. Se selecciona al crear o editar; un fallo de foto posterior
  al alta conserva el ID de maquina y admite reintento sin duplicarla.
- Reemplazar publica la nueva principal en una transaccion y elimina despues los bytes
  anteriores; conserva metadatos y auditoria. Un fallo de eliminacion queda pendiente.
- Multiples fotos `DELIVERY` y `RETURN` por item de renta confirmada, sin eliminacion.
- Originales JPEG/PNG/WebP hasta 10 MiB; reduccion sin ampliar a 1600 px, preferencia WebP
  con alternativa JPEG y objetivo hasta 500 KiB. El resultado admite hasta 2 MiB.
- Backend valida contenido, tamano y dimensiones antes de promover desde `photo-uploads/`
  hacia `photos/`. La condicion ETag impide promover un archivo cambiado durante validacion.
- Sesiones de 15 minutos y URLs PUT/GET de cinco minutos. Confirmacion idempotente,
  una sola auditoria por carga y ausencia de URLs persistidas o mostradas en logs de DTOs.
- Bucket privado, CORS local y regla ILM de un dia para temporales. Las respuestas y
  objetos definitivos usan `no-store`; la PWA sigue excluyendo API y recursos privados.

## Pruebas automatizadas

Desde `backend`:

```powershell
.\mvnw.cmd -B "-Ddebug=false" test
```

Resultado: **264 pruebas, 0 fallos, 0 errores y 0 omitidas**. Incluye PostgreSQL y MinIO
reales mediante Testcontainers. Log local: `tmp/mvp015-backend-full.log`.
Tras el ajuste final de redaccion de URLs en logs se repitio el modulo de fotos:
**33 pruebas aprobadas**, salida 0; log `tmp/mvp015-photos-final.log`.

Los casos de fotografias cubren formatos PNG/JPEG/WebP reales, limite de 2 MiB y 1600 px,
contenido corrupto o distinto de lo declarado, solicitudes vencidas, claves arbitrarias,
reintentos, confirmaciones y reemplazos concurrentes, pertenencia de items, privacidad,
evidencias multiples y bloqueo de rutas anidadas con acceso general habilitado.

Se inyectan fallos solamente en la frontera de almacenamiento, delegando las operaciones
aceptadas a MinIO real: fallo de borrado antiguo, fallo posterior al copy para probar
compensacion y limpieza de sesiones antiguas sin eliminar evidencia `READY`.

Desde `frontend`:

```powershell
npm run typecheck
npm run lint
node --test tests/photos.test.mjs tests/service-worker.test.mjs
npm run build
```

Resultado: **TypeScript, lint y build aprobados; 15 pruebas aprobadas (7 fotos y 8 PWA)**.
`npm run test:photos` y `npm run test:pwa` permiten ejecutarlas por separado.

## Navegador con servicios reales

Edge sin ventana con Next en modo produccion, Spring Boot local, PostgreSQL y MinIO de
Docker Compose. No se simularon respuestas de API ni transferencias aceptadas. Se abortaron
dos solicitudes PUT para comprobar recuperacion ante fallo de red.

- Un solo POST de maquina pese a los reintentos, siete intentos PUT directos a MinIO
  y cinco fotografias confirmadas: dos principales sucesivas y tres evidencias.
- Una imagen original 2400 x 1800 se almaceno como WebP 1600 x 1200.
- Acceso al objeto sin firma: `403`. Lectura firmada: `200` y `Cache-Control: no-store`.
- La principal anterior siguio vigente tras el fallo de reemplazo; su URL devolvio `404`
  despues de confirmar y eliminar el archivo reemplazado.
- Dos evidencias de entrega y una de devolucion, todas visibles y sin boton de eliminacion.
- Vista movil de 390 x 844 sin desbordamiento; cero errores JavaScript de pagina.
- Los siete recursos del cache eran publicos; ningun recurso de API o MinIO estaba almacenado.

Artefactos locales ignorados por Git: `tmp/mvp015-live-check.cjs`,
`tmp/mvp015-live-results.json`, `tmp/mvp015-live-desktop.png` y `tmp/mvp015-live-mobile.png`.
Los fixtures locales quedaron identificados con nombres `MVP-015 prueba` y `MVP-015 cliente`.

## Operacion y limites

La [API](api.md#fotografias-privadas-mvp-015) documenta los contratos y el
[desarrollo local](local-development.md#fotografias-locales-mvp-015) documenta variables,
CORS, credenciales, limpieza reintentable y tratamiento de claves antiguas sin metadatos.
El comando de mantenimiento se ejecuto contra los servicios locales con modo no web:
salida 0, `BUILD SUCCESS` y cierre normal del contexto; log `tmp/mvp015-cleanup.log`.

La API de fotos se habilita explicitamente en local/test y permanece bloqueada por defecto
fuera de esos perfiles. Cognito y roles quedan en MVP-017. No se crearon recursos AWS ni
se verifico este flujo contra un bucket S3 de AWS; la verificacion de objetos usa MinIO.
No se implementaron danos, reparaciones, eliminacion de evidencias ni sincronizacion offline.
