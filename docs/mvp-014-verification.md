# Verificación de MVP-014 — Calendarios

Issue: [JOS-18](https://linear.app/josedev318/issue/JOS-18/mvp-014-implementar-calendarios).
Fecha: 7 de octubre de 2026, `America/Tegucigalpa`.

## Alcance implementado

- Calendario general `/calendar` e individual `/equipment/{id}/calendar`.
- Mes inicial en escritorio; agenda semanal inicial en móvil; selector y navegación.
- Filtros por máquina, tipo y estado efectivo de renta; máquina fija en vista individual.
- Seis tipos de evento derivados de las tablas existentes; ninguna migración ni tabla nueva.
- Atrasos con icono, texto y color; periodos abiertos hasta registrar devolución.
- Consulta de detalles, acceso a la renta y enlaces de calendario desde máquinas y conflictos.
- Invalidación después de confirmación, extensión y edición de máquina; actualización manual,
  al recuperar foco y cada minuto mientras la pantalla esté activa.

La decisión y comparación de bibliotecas se documentan en
[0002-calendar-library.md](decisions/0002-calendar-library.md).

## Backend

```powershell
cd backend
.\mvnw.cmd "-Ddebug=false" test
```

Las pruebas de calendario usan PostgreSQL 16 mediante Testcontainers y reloj controlado.
Resultado final: **231 pruebas, 0 fallos, 0 errores, 0 omitidas; BUILD SUCCESS y salida 0**.
Incluye 20 casos nuevos de calendario/API y seguridad. Log local: `tmp/mvp014-backend-final.log`.
Cubren límites inclusivos, rentas de un día, múltiples máquinas, filtros, exclusión de
borradores y cancelados, mantenimiento, devoluciones reales, extensiones sucesivas,
identificadores estables, medianoche en Honduras y ocupación abierta en consultas futuras.
Comprueban que una extensión mediante la API real reactiva una renta atrasada y cierra
su periodo abierto, sin generar eventos duplicados. También verifican rangos/formatos
inválidos, UUID inexistente y acceso deshabilitado o métodos de escritura prohibidos.

## Frontend y navegador

```powershell
cd frontend
npm run typecheck
npm run lint
npm run build
```

Los tres comandos finalizaron con **salida 0**. La compilación de producción incluye
`/calendar` y `/equipment/[id]/calendar`. Logs: `tmp/mvp014-frontend-typecheck.log`,
`tmp/mvp014-frontend-lint.log` y `tmp/mvp014-frontend-build.log`.

Revisión de navegador con Edge mediante Playwright, resoluciones 1440×1000 y 390×844,
con zonas de dispositivo `Asia/Tokyo` y `America/Los_Angeles`. Backend real en puerto
8084 y PostgreSQL desechable `inncosa-mvp014-verification`; no se modificó la base de desarrollo.

Escenarios comprobados:

- Mes y agenda iniciales en sus dispositivos; calendario individual limitado a la máquina.
- Texto de atraso y ocupación abierta; abrir detalle con Enter y cerrar con Escape.
- Filtro de atraso que excluye mantenimiento.
- Extensión guardada desde el detalle de renta, nueva fecha vigente y conservación del historial.
  La navegación entre calendario y renta conserva la aplicación y verifica la invalidación de su caché.
- Error de API y recuperación con Reintentar.
- Ausencia de errores JavaScript y desbordamiento horizontal en ambos calendarios móviles.
- Enlace con fecha, rangos vacíos, anterior/siguiente/Hoy, selección y limpieza de tipos,
  y enlace real al calendario desde un conflicto de confirmación.

Capturas y logs locales se guardan en `tmp/mvp014-*`, excluidos de Git.
La revisión principal y la de navegación/conflictos terminaron con salida 0 y sin
errores JavaScript. Al finalizar se detuvieron el frontend y backend de verificación
y se retiró el contenedor PostgreSQL temporal. `git diff --check` no detectó problemas.

## Límites

Las entregas se muestran como previstas usando la fecha de inicio. La devolución real
se muestra solo si existe `actual_return_date`; no se agrega su registro operativo.
Los cambios siguen en los formularios existentes. La seguridad mantiene el patrón
actual: calendario público solamente en local/test y denegado cuando su opción está
desactivada; autenticación Cognito y permisos por rol pertenecen a su implementación futura.
No se desplegó ni se modificó el issue de Linear.
