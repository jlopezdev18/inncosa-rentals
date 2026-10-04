# Verificacion de MVP-011 y MVP-012

Issues: [JOS-15](https://linear.app/josedev318/issue/JOS-15/mvp-011-implementar-pagos-y-saldos)
y [JOS-16](https://linear.app/josedev318/issue/JOS-16/mvp-012-implementar-extensiones).

Rama: `jos-15-jos-16-mvp-011-012-pagos-y-extensiones`, desde `origin/main` en `6a65cb47`.
Verificacion: 3 de octubre de 2026, zona `America/Tegucigalpa`.

## Backend

```powershell
cd backend
.\mvnw.cmd "-Ddebug=false" test
```

Resultado final: **179 tests, 0 fallos, 0 errores, 0 omitidos; BUILD SUCCESS**.
Incluye 46 casos de pagos/extensiones y un caso de migracion nuevos, ademas de las pruebas previas.
PostgreSQL 16 real mediante Testcontainers; bases desechables, sin modificar la base de desarrollo.
Log local: `tmp/mvp011-012-backend-tests.log`.

La prueba inicial detecto la ausencia del endpoint de pagos (`404` frente a `201`). Una prueba posterior
detecto que extender un item atrasado no quitaba su ocupacion abierta aunque la nueva fecha estuviera vigente.
Ambas pasan con la implementacion final. El reloj fijo tambien detecto empates de timestamps: el historial
de extensiones se ordena por fechas nuevas, que forman una cadena estrictamente creciente.

| Criterio | Evidencia |
| --- | --- |
| Anticipo, parcial y posterior | Anticipo en borrador, segundo pago reservado y liquidacion tras devolucion |
| Total, pagado y saldo | Importes con centavos, varias maquinas, extensiones y pagos anulados |
| Estado financiero | Sin pagos, parcial, pagada y credito pendiente; extension reabre saldo de renta pagada |
| Anulaciones auditadas | Original conservado; razon, actor y timestamp; auditoria unica con estados anterior/nuevo |
| Actor del servidor | Datos `createdBy` del navegador no sustituyen al usuario autenticado |
| Reintentos | Pago y extension no se duplican; reutilizar clave con otros datos devuelve conflicto |
| Sobrepagos | Rechazo por API y dos pagos concurrentes de 60 sobre un total de 100 |
| Acuerdo de borrador | Pago vigente impide editar; anular libera edicion sin borrar historial; anticipo permite confirmar |
| Extension con historial | Varias extensiones y costo 0 conservan fecha anterior, nueva, motivo, precio y metadatos |
| Disponibilidad | Solapamientos inclusivos con reservas y mantenimiento; rechazo atomico; ocupacion usa fecha nueva |
| Estados y pertenencia | Rechazo de borrador, items devueltos/cancelados, devolucion real, maquina inactiva o en mantenimiento y referencias de otra renta |
| Atrasos y zona horaria | Nueva fecha vigente reactiva item; fecha pasada conserva atraso; otro item atrasado conserva estado del encabezado; medianoche UTC frente a Honduras |
| Concurrencia | Espera real comprobada con `pg_stat_activity`; reintento de pago, cadena de extensiones y extension/reserva en ambos ordenes |
| Seguridad | Endpoints nuevos bloqueados al deshabilitar acceso publico de rentas |
| Migracion V5 a V6 | Rentas, items y mantenimiento existentes conservados; historiales financieros inicialmente vacios |

## Frontend

```powershell
cd frontend
npm run typecheck
npm run lint
```

Ambos completaron con codigo de salida 0. Se revisaron hooks, formularios, accesibilidad,
identificadores estables, bloqueo durante operaciones y actualizacion de consultas de React Query.

El build de produccion se ejecuto en una copia temporal de las fuentes y una junction a las dependencias:

```powershell
cd tmp/mvp011-012-ui
$env:SPRING_API_URL = 'http://127.0.0.1:8082'
node ../../frontend/node_modules/next/dist/bin/next build --webpack
```

Build aprobado, incluidas compilacion TypeScript y generacion de rutas. El build predeterminado con
Turbopack rechazo la junction por apuntar fuera de su raiz de proyecto; webpack permitio verificar
las mismas fuentes sin cambiar la configuracion del repositorio ni los artefactos del dev server existente.
Log local: `tmp/mvp011-012-frontend-build.log`.

## Navegador y API real

Se uso `agent-browser`, frontend de produccion en 3002, backend en 8082 y PostgreSQL temporal en 55434.
Los servicios habituales en 3000/8080 y sus datos quedaron separados de la verificacion.

- Pagos desde botones de la UI: 60 en efectivo y 140 por transferencia sobre una renta de dos maquinas,
  total 200. API y UI confirmaron dos registros, saldo 0 y `PAID`.
- Simulacion de respuesta perdida despues del commit del primer pago: el formulario ofrece reintento,
  conserva los datos y la clave de solicitud; reintentar confirma un solo pago de 60.
- Extension de la primera maquina de 3 a 5 de diciembre por 30: total 230, pagado 200, saldo 30;
  historial con ambas fechas. Fecha y precio de la segunda maquina permanecen intactos.
- Intento de extender hasta el 10 de diciembre, ocupado por otra reserva: mensaje con codigo y fechas;
  se compararon lecturas completas persistidas antes/despues y fueron identicas.
- Conflicto verificado en escritorio y en movil de 390 x 844, sin desbordamiento horizontal.
- Anulacion del primer pago desde el formulario movil: conserva los dos registros, marca uno anulado,
  guarda motivo y deja pagado 140 y saldo 90. El listado de rentas muestra el saldo actualizado.
- Pagina principal y detalle con contenido, sin overlay de errores; `agent-browser errors` sin errores JavaScript.

Capturas locales: `tmp/mvp011-012-summary-desktop.png`, `tmp/mvp011-012-detail-mobile.png`,
`tmp/mvp011-012-conflict-desktop.png`, `tmp/mvp011-012-conflict-mobile.png` y `tmp/mvp011-012-list-mobile.png`.

## Decisiones y limites

- Sobrepagos rechazados segun la respuesta del usuario.
- Ante la pregunta pendiente sobre `CREDIT`, se uso credito pendiente de cobro: no suma a dinero recibido.
  Su cobro se registra con otro pago de metodo real. La API documenta la prioridad de estados financieros.
- `additionalCharges` permanece en 0; no se agrego una operacion de otros cargos.
- La fecha vigente y el historial quedan listos para el calendario de MVP-014; esta fase no crea su pantalla.
- La auditoria de este cambio cubre anulaciones de pagos y metadatos de pagos/extensiones;
  la auditoria general de otros modulos corresponde a MVP-013.
- Cognito y autorizacion por rol pertenecen a su fase posterior. Las APIs siguen bloqueadas en AWS.
- No se realizaron commit, push, PR ni despliegue. Al iniciar el backend local, Flyway aplica V6.

## Verificacion manual

1. Crear cliente y dos maquinas; crear y confirmar renta con ambas.
2. Registrar dos pagos hasta liquidar y revisar total/pagado/saldo en detalle y listado.
3. Extender una maquina con nueva fecha, costo y razon; revisar historia, saldo y fecha de la otra.
4. Confirmar otra reserva futura e intentar una extension que toque su fecha inicial: debe rechazarse sin cambios.
5. Anular un pago con motivo: debe conservarse en historial y aumentar el saldo; sin motivo debe rechazarse.
