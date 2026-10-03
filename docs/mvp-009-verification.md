# Verificacion de MVP-009

Issue: [JOS-13 — Rentas con multiples maquinas](https://linear.app/josedev318/issue/JOS-13/mvp-009-implementar-rentas-con-multiples-maquinas).

## Contrato implementado

Moneda HNL. Cada maquina tiene modalidad, tarifa, cantidad manual y fechas independientes.
El backend calcula el total con decimales exactos; la modalidad fija usa cantidad 1.
El flujo es borrador editable → reserva inmutable. Una confirmacion repetida conserva la reserva.
Disponibilidad basica rechaza maquinas inactivas o en mantenimiento. Solapamientos quedan para MVP-010.

## Verificacion automatica

Desde `backend`, con Docker disponible:

```powershell
.\mvnw.cmd "-Ddebug=false" test
```

Resultado del 2026-10-03: **81 pruebas aprobadas, cero fallos, errores u omisiones**.
De ellas, 35 corresponden a rentas: 12 de calculo, 22 de API/persistencia/concurrencia y una de seguridad.

Cobertura de rentas:

- Calculo diario, semanal, mensual y fijo; decimales exactos y rechazo de tarifas/cantidades invalidas.
- Creacion con dos maquinas, detalle, listado vacio y orden por fecha de creacion.
- Edicion con reemplazo de items, persistencia y conservacion de metadatos del encabezado.
- Confirmacion de encabezado e items, repeticion sin cambios y bloqueo de edicion.
- Precios historicos conservados al editar una maquina; estado global de maquina sin cambios al reservar.
- Validacion anidada, items nulos/vacios, duplicados, fechas invertidas, enums invalidos y referencias inexistentes.
- Rechazo atomico de guardado/confirmacion para maquinas inactivas o en mantenimiento.
- Bloqueo real de PostgreSQL: edicion concurrente seguida de confirmacion y confirmacion seguida de edicion rechazada.
- Todos los endpoints devuelven 403 cuando se deshabilita acceso publico.

La cantidad se valida antes de convertir a entero para impedir que el lector JSON trunque `1.5` a `1`.
La prueba de rentas usa un contexto Spring propio y lo cierra al terminar: evita reutilizar una conexion
de un contenedor detenido por otra clase de pruebas.

Desde `frontend`:

```powershell
npm run typecheck
npm run lint
npm run build
```

TypeScript, ESLint y build de produccion aprobados. No se agregaron dependencias.

## Navegador

Verificacion realizada con agent-browser/Chromium, frontend de produccion, backend real y PostgreSQL
temporal aislado. No se modificaron datos de la base local del usuario.

- Listado vacio, navegacion y formulario con errores de campos obligatorios.
- Borrador con tarifa diaria de L 123.45 por 3 y semanal de L 450.00 por 2: subtotal **L 1,270.35**.
- Reapertura y edicion de cantidad; fallo de guardado simulado con respuesta 503 conserva todos los campos.
- Reintento exitoso con cantidad diaria 4: subtotal **L 1,393.80**.
- Maquina en mantenimiento despues de guardar: confirmacion rechazada y ambos items en borrador.
- Restauracion de maquina y confirmacion: dos items reservados; acuerdo bloqueado incluso entrando directamente a editar.
- Detalle, listado y formulario en viewport movil de 390 × 844, sin desbordamiento horizontal; formulario y detalle en escritorio.
- Error de carga de listado simulado con respuesta 503; el boton Reintentar recupera la reserva.
- Sin errores JavaScript no controlados ni overlay de error de Next.js.

Las fechas nativas se completaron con el setter nativo y eventos de entrada en el navegador,
porque el comando `fill` de agent-browser no notificaba el cambio al formulario React para `type=date`.
Esta comprobacion usa viewports de Chromium; no sustituye pruebas en dispositivos fisicos o Safari.

Capturas locales de la verificacion en `tmp/`, fuera de Git.

## Repetir el flujo manualmente

Con backend local y frontend iniciados segun [desarrollo local](local-development.md), abrir `/rentals`:

1. Crear cliente y dos maquinas disponibles si faltan datos.
2. Crear borrador con dos maquinas, modalidades y fechas diferentes; revisar tarifas, totales y subtotal.
3. Editar cantidad o tarifa, guardar y volver a abrir para confirmar persistencia.
4. Confirmar la reserva; comprobar estados y ausencia del boton de editar.
5. Cambiar datos de una maquina y comprobar que el acuerdo monetario no cambia.
6. En otro borrador, cambiar una maquina a mantenimiento y comprobar que no se confirma parcialmente.
7. Revisar el formulario, listado y dialogo de confirmacion en movil y con teclado.

La migracion V4 es aditiva. Para revertir el codigo sin perder acuerdos, conservar las tablas nuevas;
no borrar datos ni revertir migraciones aplicadas.
