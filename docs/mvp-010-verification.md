# Verificacion de MVP-010

Issue: [JOS-14](https://linear.app/josedev318/issue/JOS-14/mvp-010-validar-disponibilidad-y-conflictos).

Rama: `jolopez181999/jos-14-mvp-010-validar-disponibilidad-y-conflictos`, creada desde `origin/main`
en `abe019be`, que integra MVP-009. Validacion realizada el 3 de octubre de 2026.

## Backend

```powershell
cd backend
.\mvnw.cmd "-Ddebug=false" test
```

Resultado: **132 tests, 0 fallos, 0 errores, 0 omitidos; BUILD SUCCESS**.
De ellos, 51 son nuevos: 10 de intervalos, 39 de API/disponibilidad/concurrencia,
uno de seguridad de mantenimiento y uno de migracion con datos existentes.

La prueba inicial reprodujo el defecto de MVP-009: confirmar un segundo borrador superpuesto
devolvia `200` en lugar de `409`. Esa misma prueba pasa con MVP-010.

| Criterio | Evidencia |
| --- | --- |
| Fechas inclusivas y casos limite | Igualdad, contencion, extremos, un dia y periodos separados |
| Backend autoritativo | Borradores superpuestos aceptados; conflicto al confirmar directamente por API |
| Identificacion del conflicto | Contrato `409` con maquina, codigo, origen, referencia y fechas |
| Atrasos | `ACTIVE` vencido y `OVERDUE` abiertos; reloj fijo verifica medianoche UTC frente a Honduras |
| Atomicidad | Conflicto en una maquina conserva toda la renta y metadatos; edicion fallida conserva mantenimiento |
| Concurrencia | Espera comprobada mediante `pg_stat_activity` y `pg_blocking_pids`; solo gana una operacion incompatible |
| Operaciones concurrentes | Reservas con orden de maquinas invertido, reserva/mantenimiento en ambos ordenes, mantenimiento/mantenimiento, edicion/cancelacion de mantenimiento y cambio de estado |
| Estado actualizado | Confirmacion refresca una maquina cargada antes de un cambio de estado concurrente |
| Extensiones futuras | Excluir solo el propio item conserva conflictos con otros items; consulta la fecha vigente |
| Mantenimiento | Crear, listar, editar, cancelar sin borrar, repetir cancelacion, errores de validacion y pertenencia |
| Seguridad | Endpoints de mantenimiento bloqueados al deshabilitar acceso publico de maquinas |
| Migracion | V4 con cliente, maquina, renta e item existentes migra a V5 conservando campos y precios |

Las pruebas de integracion usan PostgreSQL 16 real y bases temporales de Testcontainers.
No se simulan los bloqueos ni la consulta de disponibilidad.

## Frontend

```powershell
cd frontend
npm run typecheck
npm run lint
npm run build
```

Los tres comandos completaron sin errores. Los nuevos estados tienen etiquetas en la interfaz;
el mensaje de conflicto se muestra mediante los errores existentes del detalle de renta.

Verificacion con `agent-browser` en Chrome, contra el backend real y una base PostgreSQL temporal:

- El panel y el detalle de renta cargaron con contenido y controles, sin overlay ni errores JavaScript.
- Confirmar desde los botones una renta de dos maquinas devolvio el conflicto de `EQ-0003`, ocupada
  del `2026-10-03` al `2026-10-05`; el mensaje aparecio en el dialogo y en el detalle.
- Lecturas persistidas antes/despues fueron identicas: encabezado e items conservaron `DRAFT`, UUID,
  fechas, precios y metadatos. Se compararon lecturas de base para respetar la precision de timestamps.
- Comprobado en escritorio (1280 x 800) y movil (390 x 844), con capturas locales en
  `tmp/mvp010-conflict-desktop.png` y `tmp/mvp010-conflict-mobile.png`.
- La verificacion utilizo puertos 3001/8081 y PostgreSQL temporal en 55433. El frontend se ejecuto desde
  una copia temporal con webpack para aislarlo del servidor de desarrollo existente.

## Comprobacion manual reproducible

1. Crear una maquina y un cliente; guardar dos borradores para esa maquina con fechas superpuestas.
2. Confirmar el primero. Confirmar el segundo debe mostrar codigo y fechas ocupadas y conservar `DRAFT`.
3. Elegir fechas desde el dia posterior al fin ocupado: la confirmacion debe permitirlas.
4. Crear mantenimiento desde Swagger y confirmar una renta que toque sus fechas: debe devolver `409`.
5. Cancelar mantenimiento, consultar que conserva `cancelledAt` y confirmar de nuevo el borrador.

## Limites

Se soportan los estados futuros en persistencia y consulta, pero este issue no agrega operaciones de
entrega/devolucion ni historial de extensiones. Los tests preparan esos estados directamente en su base aislada.
No incluye pantalla de mantenimiento, calendario, permisos por rol, cambios AWS ni reparacion automatica
de reservas superpuestas que pudieran existir previamente.
