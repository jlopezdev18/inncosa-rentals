# Verificacion MVP-016: reportes basicos

Fecha de registro: 2026-10-06 (`America/Tegucigalpa`).
Branch: `jolopez181999/jos-20-mvp-016-implementar-reportes-basicos`.

## Evidencia ejecutada

| Comprobacion | Resultado confirmado | Evidencia |
| --- | --- | --- |
| Backend, suites de reportes | Exit 0; 31 pruebas, sin fallos, errores ni omisiones | `tmp/mvp016-backend-focused.log` |
| Frontend, `npm run typecheck` | Exit 0 en el estado final | `tmp/mvp016-frontend-typecheck.log` |
| Frontend, `npm run lint` | Exit 0 en el estado final | `tmp/mvp016-frontend-lint.log` |
| Frontend, `npm run build` | Exit 0; ruta `/reports` compilada | `tmp/mvp016-frontend-build.log` |
| Backend, suite completa final | Exit 0; 211 pruebas, sin fallos, errores ni omisiones | `tmp/mvp016-backend-tests-fixed.log` |
| APIs integradas a traves de Next.js | Exit 0; ocho reportes, paginacion, totales y errores 400/404 | `tmp/mvp016-api-smoke.cjs` |
| Revision visual movil/escritorio | A cargo del usuario por solicitud expresa; pendiente de su revision | `http://localhost:3006/reports` |

Comando de las suites enfocadas, ejecutado desde `backend`:

```powershell
.\mvnw.cmd "-Ddebug=false" "-Dtest=ReportsIntegrationTest,ReportsApiSecurityIntegrationTest" test
```

Comando de la suite completa:

```powershell
.\mvnw.cmd "-Ddebug=false" test
```

Los primeros intentos encontraron limitaciones del sandbox al ejecutar Maven y Docker
detenido. Ambos problemas de ambiente se resolvieron antes de la ejecucion enfocada
exitosa. Se corrigieron tres codigos del fixture que excedian `equipment.code VARCHAR(20)`
antes de ese resultado. Estos intentos no se contabilizan como evidencia de funcionamiento.

La primera suite completa encontro un contexto Spring reutilizado con una conexion
a un contenedor que ya habia terminado: `EquipmentControllerIntegrationTest` creo
`HikariPool-4` en el puerto 53026; `NotesAuditIntegrationTest` inicio otro PostgreSQL
en 49438, pero siguio usando el pool anterior. Se agrego `@DirtiesContext(AFTER_CLASS)`
a la clase base `AbstractPostgresIntegrationTest` para cerrar el contexto al terminar
cada clase, igual que el ciclo de vida del contenedor. No se altero el codigo de notas.
La suite final con el mismo comando termino en `BUILD SUCCESS` con 211 pruebas.
Se preparo una copia aislada de `main` para comparar, pero su intento de ejecucion
quedo limitado por permisos del sandbox y no se usa como evidencia de un fallo historico.

## Cobertura de las pruebas de integracion

`ReportsIntegrationTest` consulta las APIs reales mediante MockMvc y PostgreSQL 16
en Testcontainers. El reloj es fijo en `2026-10-04T00:30:00Z`, que corresponde al
3 de octubre en Honduras, para probar el limite de fecha sin depender del reloj del equipo.
Cada caso prepara datos en la base desechable del contenedor; las consultas no crean auditoria
ni convierten estados. `ReportsApiSecurityIntegrationTest` utiliza el mismo aislamiento
con el acceso publico deshabilitado.

| Requisito | Casos cubiertos |
| --- | --- |
| Maquinas disponibles | Estados globales permitidos/bloqueantes; reservas vigentes, futuras y vencidas; activos vencidos con ocupacion abierta; mantenimiento vigente, futuro y cancelado; devolucion real; limites inclusivos de hoy |
| Maquinas rentadas y atrasadas | Items activos/atrasados iniciados; exclusion de reservas, futuros y devueltos; vencimiento hoy frente a ayer; atraso explicito; conteo distinto de maquinas con varias filas y paginacion |
| Proximos vencimientos | Ventana predeterminada de 3 dias; limites de hoy y tercer dia; ventanas 0 y 365; exclusion de atrasadas, reservas, futuras y devueltas |
| Extensiones | Fecha vigente desplaza el vencimiento; multiples extensiones, incluida una gratuita; costo adicional aumenta saldo sin duplicacion |
| Rentas por cliente | Todos los estados; aislamiento entre clientes; total, pagado y saldo con multiples maquinas, extensiones y pagos; desempate UUID para creaciones iguales |
| Saldos pendientes | Reservadas, activas, atrasadas y devueltas con deuda; exclusion de borradores, canceladas y saldadas; credito no recibido; filtro de cliente y orden por deuda |
| Pagos recibidos e ingresos | Fechas inclusivas y rango de un dia; anticipos de borradores y pagos anteriores a cancelacion; anulados/credito excluidos; filtro por cliente; igualdad de suma de cobros e ingresos; desglose diario y desempate UUID de pagos |
| Envoltorio y paginacion | Valores por defecto; listas vacias y resumen cero; pagina posterior a la ultima; conteos y sumas de todos los resultados, no solo de la pagina |
| Errores | 20 variantes de filtros, fechas, UUID, dias y paginacion invalidos (`400`); clientes inexistentes en los cuatro reportes filtrables (`404`) |
| Seguridad | Los cinco endpoints bloqueados al deshabilitar acceso publico; POST/PUT/DELETE bloqueados incluso con consultas publicas habilitadas |

La revision independiente de codigo cubrio consultas parametrizadas, agregacion separada
de items/extensiones/pagos, orden estable, offset calculado como `long`, transacciones
`readOnly` con `REPEATABLE_READ` y configuracion publica `false` por defecto/AWS,
`true` en local/test. Esa revision estatica complementa las pruebas y no sustituye
la evidencia de ejecucion ni la revision visual pendiente.

## Revision visual y datos de demostracion

Se preparo el contenedor temporal `inncosa-mvp016-verification`, PostgreSQL 16,
sin volumen persistente, expuesto solo en `127.0.0.1:55436`, base `mvp016_verification`.
El backend escucha en 8086 y el frontend de produccion en 3006. La base habitual del
proyecto en 5433 no se utilizo ni modifico. El sitio queda funcionando para la revision
del usuario; cerrar el navegador automatizado no detuvo estos servicios.

El fixture versionado `docs/fixtures/mvp016-demo.sql` incluye 35 maquinas, dos clientes,
seis rentas con estados diferentes, dos extensiones y pagos recibidos/de credito/anulados.
Deriva sus fechas del dia de Honduras. Su transaccion verifica el nombre de la base
antes de reiniciar los datos de demostracion; ejecutar solo en el contenedor temporal.

Carga del fixture desde la raiz del repositorio (UTF-8 conserva acentos):

```powershell
$OutputEncoding = [System.Text.UTF8Encoding]::new($false)
Get-Content -Raw -Encoding UTF8 docs/fixtures/mvp016-demo.sql |
  docker exec -i inncosa-mvp016-verification psql -U inncosa -d mvp016_verification -v ON_ERROR_STOP=1
```

La prueba `node tmp/mvp016-api-smoke.cjs` verifico los ocho reportes a traves de
`http://127.0.0.1:3006/api/v1/reports`: 31 disponibles (20 filas y 11 en segunda pagina),
3 rentadas, 1 atrasada, 2 proximas a vencer, 5 rentas del primer cliente,
5 pagos por L 405.00, 4 rentas con saldo total L 1,830.00 e ingresos L 405.00.
Tambien comprobo ventana de cero dias vacia, fechas de un dia y respuestas 400/404.
La pagina inicial cargo con datos; no se afirma revision visual completa de los ocho reportes.

El usuario pidio hacerse cargo de la revision del UI. En escritorio y movil quedan
a su cargo seleccion de pestana/reporte, filtros,
reinicio de pagina al cambiarlos, paginacion, totales HNL, enlaces a maquinas/rentas,
Actualizar y estados de carga, vacio y error/reintento. Rentas por cliente solo debe
consultarse despues de elegir cliente; saldos no depende del rango de pagos.

## Limites de la verificacion

La revision visual queda a cargo del usuario. La ejecucion final de la suite completa
se registra en la tabla de evidencia.
No se realizo despliegue, publicacion ni cambio en bases externas.
Los estados de renta entregada/devuelta se preparan como fixtures porque sus flujos
todavia no existen; rentadas, atrasadas y vencimientos pueden estar vacios con los
datos normales hasta implementar entrega. Los reportes consultan esos estados
sin crearlos ni modificar reservas.
