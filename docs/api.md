# API

Documento de diseno de la API.

Estado: se documentan los endpoints reales de maquinas, clientes, rentas, disponibilidad,
pagos, extensiones, reportes basicos (MVP-016), fotografias privadas (MVP-015) y notificaciones push (MVP-019).

## Autenticación, usuarios y permisos (decisiones 0007 y 0008)

Todas las rutas `/api/v1/**` necesitan sesión, salvo `health` y las de login y recuperación.
Sin sesión responden `401`; sin permiso, `403`. Ambas con el mismo JSON de error del resto de la API.
Cada ruta exige un permiso (`CLIENTS_VIEW`, `RENTALS_CREATE`, …, ver decisión 0008). `SUPERADMIN` los tiene
todos, `ADMIN` todos menos `PAYMENTS_VOID`, y `USER` los que le dio un administrador.

| Método y ruta | Acceso | Qué hace |
| --- | --- | --- |
| `POST /api/v1/auth/login` `{phone, password}` | público | Abre sesión y devuelve el usuario; deja la cookie `inncosa_session`. |
| `POST /api/v1/auth/logout` | público | Cierra la sesión de esa cookie y la borra. `204`. |
| `GET /api/v1/auth/me` | sesión | Usuario actual: `id, name, phone, email, role, permissions, mustChangePassword`. |
| `POST /api/v1/auth/password` `{currentPassword, newPassword}` | sesión | Cambia la contraseña y cierra las demás sesiones. |
| `POST /api/v1/auth/password-reset` `{phone}` | público | Envía el enlace si el usuario tiene correo. Siempre `202`. |
| `POST /api/v1/auth/password-reset/confirm` `{token, newPassword}` | público | Fija la contraseña nueva con el enlace. `204`. |
| `GET /api/v1/users` | SUPERADMIN, ADMIN | Lista usuarios, cada uno con sus `permissions`. |
| `GET /api/v1/users/{id}` | SUPERADMIN, ADMIN | Un usuario. |
| `POST /api/v1/users` `{name, phone, email, role, permissions}` | SUPERADMIN, ADMIN | Crea el usuario y devuelve `{user, temporaryPassword}`. |
| `PUT /api/v1/users/{id}` `{name, phone, email, role, permissions}` | SUPERADMIN, ADMIN | Edita datos, rol y permisos. |
| `POST /api/v1/users/{id}/deactivate` y `/activate` | SUPERADMIN, ADMIN | Desactiva (cierra sus sesiones) o reactiva. |
| `POST /api/v1/users/{id}/reset-password` | SUPERADMIN, ADMIN | Nueva contraseña temporal; cierra sus sesiones. |

Un `ADMIN` solo gestiona usuarios `USER`; con un administrador responde `403`. `permissions` solo se guarda
para `USER` y nunca incluye `PAYMENTS_VOID`, que es exclusivo de `SUPERADMIN`.
`POST /api/v1/rentals/{rentalId}/payments/{paymentId}/void` es solo para `SUPERADMIN`.
Con contraseña temporal solo responden `auth/me`, `auth/password` y `auth/logout`; el resto da `403`.
El celular se acepta como `99990000`, `9999-0000` o `+504 9999-0000` y se devuelve como `9999-0000`.

## Endpoints actuales

### `GET /api/v1/health`

Devuelve el estado basico de la API.

Respuesta esperada:

```json
{
  "status": "UP",
  "application": "inncosa-rentals-backend",
  "environment": "local",
  "timestamp": "2026-09-10T21:23:37.962287900Z"
}
```

### `POST /api/v1/equipment`

Crea una maquina o equipo.

Validaciones de creacion y edicion:

- `name` y `description` son obligatorios y no pueden estar vacios.
- `name`, `brand` y `model` aceptan hasta 120 caracteres.
- `mainPhotoKey` se conserva en las respuestas y admite hasta 500 caracteres. En creacion debe omitirse o estar vacio; en edicion se puede omitir o reenviar el valor vigente. Una clave diferente devuelve `400`.
- La foto principal solo cambia al confirmar una carga mediante la API de fotografias. Omitir `mainPhotoKey` al editar conserva la fotografia vigente.
- `brand`, `model` y `year` son opcionales.
- `year` debe estar entre 1900 y el anio actual mas uno.
- Los datos invalidos devuelven `400 Bad Request` con un mensaje de validacion. No se crea ni modifica la maquina.

Request:

```json
{
  "name": "Taladro",
  "description": "Taladro percutor",
  "brand": "Bosch",
  "model": "GSB",
  "year": 2025,
  "mainPhotoKey": null
}
```

Respuesta `201 Created`:

```json
{
  "id": "7ca7f120-8b31-46af-9d86-5d9e6b587119",
  "code": "EQ-0001",
  "name": "Taladro",
  "description": "Taladro percutor",
  "brand": "Bosch",
  "model": "GSB",
  "year": 2025,
  "status": "AVAILABLE",
  "mainPhotoKey": null,
  "createdAt": "2026-09-15T22:00:00Z",
  "createdBy": "system",
  "updatedAt": "2026-09-15T22:00:00Z",
  "updatedBy": "system"
}
```

### `GET /api/v1/equipment`

Lista maquinas ordenadas por codigo.

### `GET /api/v1/equipment/{id}`

Devuelve una maquina por UUID. Si no existe, devuelve `404 Not Found`.

### `PUT /api/v1/equipment/{id}`

Edita datos generales de la maquina. No cambia `code` ni `status`.

### `PATCH /api/v1/equipment/{id}/status`

Cambia el estado de una maquina.

Request:

```json
{
  "status": "MAINTENANCE"
}
```

Estados permitidos:

- `AVAILABLE`
- `RESERVED`
- `RENTED`
- `MAINTENANCE`
- `INACTIVE`

### `DELETE /api/v1/equipment/{id}`

Marca la maquina como `INACTIVE`. No elimina fisicamente el registro.

### `POST /api/v1/clients`

Crea un cliente con UUID y devuelve `201 Created` con el encabezado `Location`.

Request (tambien usado en `PUT`):

```json
{
  "name": "Ana Rivera",
  "identityNumber": "0801199000001",
  "phone": "9999-0000",
  "address": "Barrio El Centro",
  "rtn": "08011990000123",
  "email": "ana@example.com",
  "notes": "Cliente frecuente"
}
```

- `name`, `identityNumber` y `phone` son obligatorios; no aceptan valores vacios ni solo espacios.
- `phone` debe tener 8 digitos (Honduras). Acepta `99990000`, `9999-0000` o `+504 9999-0000`; se guarda como `99990000` y la respuesta lo devuelve como `9999-0000`. La busqueda encuentra el telefono con o sin guion.
- Limites: nombre 120, identidad/RTN 30, direccion 500, correo 254 y notas 2000 caracteres.
- `address`, `rtn`, `email` y `notes` son opcionales; omitirlos, enviarlos como `null` o vacios los guarda como `null`.
- Se quitan espacios exteriores antes de validar y guardar. Si se proporciona correo, debe tener formato valido.
- Identidad y RTN son texto para conservar ceros iniciales y separadores; no se exige un formato nacional ni unicidad en MVP-008.
- La respuesta incluye los campos anteriores, `id`, `createdAt`, `createdBy`, `updatedAt` y `updatedBy`.
- Fechas en UTC; usuario temporal `system`, siguiendo el modulo de maquinas, hasta implementar Cognito.
- Datos invalidos devuelven `400 Bad Request`; la operacion no modifica el registro.

### `GET /api/v1/clients?search=rivera`

Lista clientes ordenados por nombre (sin distinguir mayusculas) y UUID para desempatar.
`search` es opcional: una busqueda vacia lista todos. Busca coincidencias parciales en nombre,
identidad, telefono y RTN, sin distinguir mayusculas y quitando espacios exteriores.
Los caracteres `%`, `_` y `!` se tratan literalmente. Sin coincidencias devuelve `[]`.

### `GET /api/v1/clients/{id}`

Devuelve un cliente por UUID. Si no existe, devuelve `404 Not Found`.

### `PUT /api/v1/clients/{id}`

Actualiza los datos del cliente con las mismas validaciones de creacion.
Conserva UUID y metadatos de creacion; actualiza los metadatos de modificacion.
Los campos opcionales omitidos se limpian, ya que `PUT` reemplaza los datos editables completos.
Si no existe, devuelve `404 Not Found`.

La API de clientes esta habilitada en perfiles `local` y `test`.
En otros perfiles permanece bloqueada por defecto (`app.security.public-clients-api=false`).

## Rentas — MVP-009

### `POST /api/v1/rentals`

Crea una renta en `DRAFT` con uno a cien items. Responde `201 Created` y `Location`.
Todos los campos del siguiente request son obligatorios; tambien se usa en `PUT`:

```json
{
  "clientId": "7c5616bc-4517-4bb8-a682-0d063814295c",
  "items": [
    {
      "equipmentId": "08313710-afd1-4bf3-8d8c-b79365850c0d",
      "pricingType": "DAILY",
      "unitPrice": 123.45,
      "quantity": 3,
      "startDate": "2026-10-03",
      "expectedReturnDate": "2026-10-05"
    },
    {
      "equipmentId": "8a893b82-3b7b-4203-a032-b3d7ace6dfe8",
      "pricingType": "WEEKLY",
      "unitPrice": 450.00,
      "quantity": 2,
      "startDate": "2026-10-04",
      "expectedReturnDate": "2026-10-18"
    }
  ]
}
```

Los UUID del ejemplo deben sustituirse por clientes y maquinas existentes.

- Moneda unica: `HNL`. El usuario ingresa una tarifa independiente por maquina y modalidad.
- Modalidades: `DAILY`, `WEEKLY`, `MONTHLY`, `FIXED`.
- `unitPrice`: positivo, hasta doce digitos enteros y dos decimales.
- `quantity`: entero entre 1 y 1,000,000; en `FIXED` debe ser 1.
- Cantidad y fechas son independientes: no se calculan dias, semanas ni meses desde las fechas.
- Fechas ISO `YYYY-MM-DD`, sin hora. Se permite devolucion el mismo dia; no antes del inicio.
- Una maquina no puede repetirse dentro de la misma renta.
- El backend calcula `agreedPrice = unitPrice * quantity` con `BigDecimal`, y `subtotal` como la suma de los acuerdos.
- La respuesta incluye `id`, `clientId`, `clientName`, `status`, `currency`, `subtotal`, `items` y metadatos de creacion/modificacion.
- Cada item incluye el request, UUID, codigo/nombre actual de maquina, `agreedPrice`, `status` y metadatos.
- Para el ejemplo, los acuerdos son `370.35` y `900.00`, y el subtotal es `1270.35`.
- Tarifa, cantidad y total quedan guardados en el item. Editar datos de la maquina no cambia esos importes.

### `GET /api/v1/rentals`

Lista encabezados con sus items, ordenados por creacion descendente y UUID descendente para desempatar.
Sin rentas devuelve `[]`.

### `GET /api/v1/rentals/{id}`

Devuelve la renta y todos sus items. Una renta inexistente devuelve `404 Not Found`.

### `PUT /api/v1/rentals/{id}`

Reemplaza cliente e items de un borrador con las mismas validaciones de creacion.
Conserva UUID y metadatos de creacion del encabezado; los items reemplazados reciben nuevos UUID y metadatos.
Una reserva devuelve `409 Conflict` y conserva el acuerdo. Las operaciones son transaccionales:
un request invalido no elimina ni modifica los items originales.

### `POST /api/v1/rentals/availability`

Consulta, sin reservar nada, con que chocarian unas maquinas y fechas si se confirmaran. Usa la misma regla que `confirm`; la confirmacion vuelve a validar, porque la respuesta puede quedar desactualizada.

Request:

```json
{ "items": [{ "equipmentId": "uuid", "startDate": "2026-10-05", "expectedReturnDate": "2026-10-07" }] }
```

Response `200 OK` (`conflicts` vacio significa que se puede reservar):

```json
{ "conflicts": [{ "equipmentId": "uuid", "equipmentCode": "EQ-0001", "source": "RENTAL", "referenceId": "uuid", "rentalItemId": "uuid", "startDate": "2026-10-03", "endDate": "2026-10-05" }] }
```

Devuelve `400` si una devolucion es anterior a su inicio o no hay items, y `404` si una maquina no existe.

### `POST /api/v1/rentals/{id}/confirm`

Sin request body. Responde `200 OK` con la renta y sus items en `RESERVED`.
Comprueba de nuevo las maquinas antes de confirmar; si una falla, toda la renta permanece en borrador.
Confirmar otra vez devuelve la reserva existente sin cambiar precios, UUID ni metadatos.
Edicion y confirmacion de una misma renta se serializan mediante bloqueo de la fila del encabezado.

Errores comunes de rentas:

- `400 Bad Request`: campos invalidos, maquinas duplicadas, fechas invertidas, cantidad fraccionaria o modalidad fija con cantidad distinta de 1.
- `404 Not Found`: cliente, maquina o renta inexistente.
- `409 Conflict`: maquina `INACTIVE`/`MAINTENANCE` al guardar o confirmar, o intento de editar una reserva.

La API se habilita en `local` y `test` mediante `app.security.public-rentals-api=true`.
La propiedad tiene valor por defecto `false` fuera de esos perfiles, siguiendo clientes y maquinas.
Se usa `system` hasta implementar Cognito; este issue no implementa permisos por rol.

MVP-010 valida fechas inclusivas al confirmar: una devolucion y un nuevo inicio el mismo dia son conflicto.
Guardar o editar borradores no consulta solapamientos ni ocupa fechas. Se mantiene el rechazo por estado
global `INACTIVE`/`MAINTENANCE` al guardar y confirmar.
Items `RESERVED`, `ACTIVE` y `OVERDUE` ocupan fechas; `DRAFT`, `RETURNED` y `CANCELLED` no ocupan.
Un item con `actualReturnDate` registrada tampoco bloquea. `OVERDUE`, o `ACTIVE` con devolucion esperada
anterior a hoy sin devolver, bloquea sin fecha final. Hoy se calcula en `America/Tegucigalpa`.
La validacion utiliza la fecha esperada vigente; MVP-012 reutilizara el servicio excluyendo solo el item extendido.
Confirmaciones concurrentes y mantenimiento se serializan mediante bloqueos de maquinas en orden estable.
La confirmacion cambia renta e items; conserva el estado global de la maquina.
Pagos, estados financieros, entregas, devoluciones y extensiones se implementaran por separado.

### `POST /api/v1/rentals/{id}/cancel`

Cancela un borrador (`DRAFT`) o una reserva (`RESERVED`). Requiere el permiso `RENTALS_CANCEL`
(SUPERADMIN y ADMIN lo tienen; a un USER se le puede otorgar).

```json
{"reason":"El cliente desistió"}
```

`reason` es obligatorio, se recorta y admite hasta 2000 caracteres. La renta y sus items pasan a `CANCELLED`,
lo que libera sus fechas en disponibilidad y calendario. La respuesta es la renta completa con `cancelledAt`,
`cancelledBy` y `cancellationReason` (nulos si no está cancelada). Se registra una auditoría `CANCEL`.

Los pagos registrados se conservan tal cual: siguen en pagos recibidos e ingresos, y el superadmin puede
anularlos si se devolvió el dinero. Una renta cancelada no acepta pagos nuevos, edición ni confirmación (`409`)
y no aparece como deuda en saldos pendientes.

Repetir la cancelación con el mismo motivo devuelve `200` sin cambios; con otro motivo, `409`.
Errores: `400` sin motivo o con más de 2000 caracteres; `404` renta inexistente; `409` si la renta está
`ACTIVE`, `OVERDUE` o `RETURNED` (una renta entregada se cierra con su devolución).

### Conflictos de disponibilidad (`409`)

Se conservan `status`, `error`, `message`, `path` y `timestamp`. Solo los conflictos de disponibilidad agregan
`conflicts`, con todos los periodos encontrados. `message` incluye codigo de maquina y fechas para la UI existente.

```json
{
  "status": 409,
  "error": "Conflict",
  "message": "La máquina EQ-0001 está ocupada desde 2026-10-03 hasta 2026-10-05",
  "path": "/api/v1/rentals/00000000-0000-0000-0000-000000000001/confirm",
  "timestamp": "2026-10-03T18:00:00Z",
  "conflicts": [{
    "equipmentId": "00000000-0000-0000-0000-000000000002",
    "equipmentCode": "EQ-0001",
    "source": "RENTAL",
    "referenceId": "00000000-0000-0000-0000-000000000003",
    "rentalItemId": "00000000-0000-0000-0000-000000000004",
    "startDate": "2026-10-03",
    "endDate": "2026-10-05"
  }]
}
```

`source` es `RENTAL` o `MAINTENANCE`; `referenceId` identifica la renta o el periodo.
`rentalItemId` es nulo para mantenimiento. Para ocupaciones abiertas, `endDate` es nulo y el mensaje
indica "hasta registrar devolución". Los identificadores y fechas permiten integrar el calendario futuro;
MVP-014 agrega enlaces a `/equipment/{equipmentId}/calendar?date={startDate}` en los conflictos de confirmación y extensión.

### Periodos de mantenimiento

Ruta base: `/api/v1/equipment/{id}/maintenance-periods`.

| Metodo | Ruta | Respuesta |
| --- | --- | --- |
| GET | Ruta base | `200`, lista incluyendo cancelados, ordenada por inicio y UUID |
| POST | Ruta base | `201`, periodo creado y header `Location` |
| PUT | `/{periodId}` | `200`, periodo editado conservando identidad y creacion |
| DELETE | `/{periodId}` | `200`, periodo cancelado con `cancelledAt`; repetir es idempotente |

Body de creacion/edicion:

```json
{"startDate":"2026-10-03","endDate":"2026-10-05","reason":"Revisión preventiva"}
```

Fechas obligatorias e inclusivas; fin igual o posterior al inicio. Motivo obligatorio, recortado,
con hasta 2000 caracteres. La respuesta incluye `id`, `equipmentId`, fechas, motivo, `createdAt`,
`createdBy`, `updatedAt`, `updatedBy` y `cancelledAt` (nulo inicialmente). Usuario actual: `system`.

Crear o editar valida contra rentas bloqueantes y mantenimiento vigente. Editar excluye el propio periodo.
Cancelar libera las fechas y conserva el registro; editar un cancelado devuelve `409`.
Los periodos no cambian `equipment.status`: un estado global de mantenimiento sigue bloqueando rentas
independientemente de los periodos. Es posible registrar mantenimiento para equipos inactivos/en mantenimiento.

Errores: `400` para campos invalidos; `404` para maquina/periodo inexistente o periodo de otra maquina;
`409` para solapamientos o edicion de cancelado. Todo fallo conserva los datos anteriores.
Acceso sujeto a `app.security.public-equipment-api`, como las APIs existentes de maquinas.

## Pagos y saldos (MVP-011)

### `POST /api/v1/rentals/{rentalId}/payments`

Registra un anticipo, pago parcial o pago posterior. Se permite en borradores, reservas,
rentas activas, atrasadas y devueltas; una renta cancelada rechaza registros nuevos con `409`.

```json
{
  "requestId": "17db67f2-b652-4c6f-944e-b2b60a70a9f8",
  "amount": "125.50",
  "paymentMethod": "TRANSFER",
  "paymentDate": "2026-10-03",
  "reference": "Recibo 001",
  "notes": "Anticipo"
}
```

- `requestId` UUID obligatorio. Reintentar la misma solicitud devuelve el mismo registro y `Location`;
  reutilizarlo con datos diferentes devuelve `409`. La clave pertenece a la renta.
- Importe positivo, hasta 21 digitos enteros y dos decimales. Se aceptan numero JSON o cadena decimal;
  la UI envia cadena para preservar el importe introducido. El backend calcula con `BigDecimal`.
- Metodos: `CASH`, `TRANSFER`, `CARD`, `CREDIT`, `OTHER`. Fecha de pago obligatoria, sin hora.
- Referencia y notas opcionales (maximos 200 y 2000 caracteres), recortadas; vacios quedan como `null`.
- Se rechaza un importe superior al saldo pendiente, incluso con pagos concurrentes.
- `CREDIT` registra un acuerdo de credito pendiente de cobro, no dinero recibido. No suma a `totalPaid`.
  Al cobrar, se registra otro pago con el metodo real. El credito acumulado vigente tampoco puede
  superar el total de la renta. Esta es la interpretacion usada mientras se confirma el significado de `CREDIT`.

Respuesta `201`: UUID, clave de solicitud, importe, metodo, fecha, referencia, notas, `status: RECORDED`,
`createdAt` y `createdBy`, mas `voidedAt`, `voidedBy` y `voidReason` nulos. Reintentar un pago ya anulado
devuelve ese registro anulado, sin crear un pago nuevo.

### Consultas y anulacion

- `GET /api/v1/rentals/{rentalId}/payments`: historial completo, incluidos anulados.
- `GET /api/v1/rentals/{rentalId}/payments/{paymentId}`: consulta individual.
- `POST /api/v1/rentals/{rentalId}/payments/{paymentId}/void`, con `{"reason":"Error de registro"}`:
  motivo obligatorio, recortado, maximo 2000 caracteres. Devuelve `200`, conserva el importe original,
  marca `VOIDED` y guarda actor, fecha UTC y auditoria `RECORDED -> VOIDED` en la misma transaccion.
  Repetir la misma anulacion no duplica auditoria; otra razon devuelve `409`.
- No existe edicion ni eliminacion de pagos. Una correccion requiere anular y crear otro registro.
- `404` si no existe la renta o el pago no pertenece a ella; `400` para campos invalidos.

Las respuestas de rentas agregan `rentalSubtotal`, `extensionTotal`, `additionalCharges` (0 en esta fase),
`grandTotal`, `totalPaid`, `pendingBalance`, `financialStatus` y `payments`. Se conserva `subtotal` como alias
compatible de `rentalSubtotal`. Los totales se derivan del historial vigente, sin columnas acumuladoras.

```text
grandTotal = rentalSubtotal + extensionTotal + additionalCharges
totalPaid = suma de pagos RECORDED cuyo metodo no sea CREDIT
pendingBalance = grandTotal - totalPaid
```

Estados: `PAID` cuando el saldo es 0; `PARTIALLY_PAID` si hay dinero recibido y saldo;
`CREDIT_PENDING` si no hay dinero recibido y existe credito vigente; `UNPAID` en los demas casos.
Un borrador con pagos vigentes conserva su acuerdo: `PUT` devuelve `409` hasta anularlos. Puede confirmarse
sin anular anticipos. Anular no elimina historial, ni siquiera despues de editar el borrador.

## Extensiones (MVP-012)

### `POST /api/v1/rentals/{rentalId}/items/{itemId}/extensions`

```json
{
  "requestId": "ee3819ed-5e45-4c12-9d13-28e479ac1028",
  "newReturnDate": "2026-12-05",
  "additionalPrice": "25.50",
  "reason": "Trabajo pendiente"
}
```

- La renta y el item deben estar reservados, activos o atrasados; el item no puede tener devolucion real.
- Nueva fecha estrictamente posterior a la vigente; costo obligatorio no negativo, hasta 21 digitos enteros
  y dos decimales. Razon obligatoria, recortada, maximo 2000 caracteres, tambien para costo 0.
- `requestId` obligatorio, con reintentos idempotentes por item; reutilizarlo con otros datos devuelve `409`.
- Bloquea primero la renta y despues las maquinas mediante el servicio compartido de disponibilidad.
  Valida el periodo completo excluyendo solo el propio item. Equipos inactivos o en mantenimiento se rechazan.
- Un conflicto devuelve el `409` habitual con maquina y fechas ocupadas y conserva fecha, historial, precio y saldo.
- Conserva fecha anterior, nueva fecha, costo, razon, actor y timestamp UTC. No altera el precio inicial.
- Actualiza `expectedReturnDate` del item y los totales. La ocupacion y los futuros eventos de calendario
  leen esta fecha vigente y el historial; no se duplica una tabla de eventos.
- Un item `OVERDUE` extendido hasta hoy o despues vuelve a `ACTIVE`, usando `America/Tegucigalpa`.
  El encabezado solo deja `OVERDUE` cuando ningun otro item sigue atrasado. Una extension todavia vencida
  conserva el atraso y su ocupacion abierta.

Respuesta `201` con `Location` y todos los campos del historial. Consultas:

- `GET /api/v1/rentals/{rentalId}/items/{itemId}/extensions`: historial en orden de fechas nuevas.
- `GET /api/v1/rentals/{rentalId}/items/{itemId}/extensions/{extensionId}`: consulta individual.
- El detalle de renta incorpora `extensions` por item. No existe edicion o borrado de extensiones.

Todos estos endpoints heredan `app.security.public-rentals-api`. En local/test el actor anonimo es `system`;
si hay autenticacion del servidor se usa su nombre. No se acepta el actor del navegador. En AWS quedan
bloqueados hasta configurar Cognito/JWT y roles.

## Reportes basicos (MVP-016)

Todas las rutas de reportes son consultas `GET` bajo `/api/v1/reports`.
Calculan filas, conteos y totales en PostgreSQL dentro de una misma transaccion
de lectura con aislamiento `REPEATABLE_READ`. No cambian estados, generan auditoria,
persisten saldos ni crean tablas de reportes.

### Parametros y respuesta comunes

- `page`: indice desde 0; valor por defecto 0. `size`: entre 1 y 100; valor por defecto 20.
- Fechas de filtro `from` y `to`: ISO `YYYY-MM-DD`, obligatorias para pagos e ingresos,
  inclusivas y con `from <= to`. Se filtra por la fecha del pago, no por su creacion.
- `clientId`: UUID obligatorio en rentas por cliente y opcional en los reportes financieros.
  Un cliente existente sin resultados devuelve una lista vacia; uno inexistente devuelve `404`.
- Filtros, UUID, fechas o paginacion invalidos devuelven `400`. Ningun resultado devuelve `200`,
  `records: []` y totales cero. Una pagina posterior a la ultima conserva el conteo y resumen
  completos de los resultados filtrados.
- Cada respuesta contiene `records`, `total`, `page`, `size` y `summary`.
  `total` es la cantidad de filas del reporte antes de paginar, y `summary` siempre abarca
  todos los resultados filtrados. En ingresos, una fila representa un dia con cobros.
- Los importes son decimales JSON calculados con `BigDecimal`; la moneda es `HNL`.
- La fecha actual usa el `Clock` del servidor y `app.time-zone`, cuyo valor por defecto
  es `America/Tegucigalpa`. Una consulta no depende de la fecha del navegador.

Ejemplo de respuesta para maquinas disponibles:

```json
{
  "records": [{
    "equipmentId": "00000000-0000-0000-0000-000000000001",
    "equipmentCode": "EQ-0001",
    "equipmentName": "Taladro",
    "equipmentStatus": "AVAILABLE",
    "rentalItemId": null,
    "rentalId": null,
    "clientId": null,
    "clientName": null,
    "status": null,
    "startDate": null,
    "expectedReturnDate": null
  }],
  "total": 1,
  "page": 0,
  "size": 20,
  "summary": {"asOf": "2026-10-06", "machineCount": 1}
}
```

### `GET /api/v1/reports/equipment`

`category` es obligatorio: `AVAILABLE`, `RENTED`, `OVERDUE` o `EXPIRING`.
`days` tiene valor por defecto 3 y debe estar entre 0 y 365; modifica la ventana
de vencimientos cuando la categoria es `EXPIRING`.

| Categoria | Regla |
| --- | --- |
| `AVAILABLE` | Maquinas `AVAILABLE` o `RESERVED` sin ocupacion ni mantenimiento vigente hoy. Una reserva futura no bloquea hoy. Estados globales `RENTED`, `MAINTENANCE` e `INACTIVE` se excluyen. |
| `RENTED` | Items `ACTIVE` u `OVERDUE`, iniciados a mas tardar hoy y sin devolucion real; incluye atrasadas y excluye reservas. |
| `OVERDUE` | Los mismos items rentados cuyo estado sea `OVERDUE` o cuya fecha esperada sea anterior a hoy. Vencer hoy no constituye atraso por fecha. |
| `EXPIRING` | Items `ACTIVE` sin devolucion real, ya iniciados, cuya fecha esperada este entre hoy y hoy mas `days`, incluidos ambos limites. |

La disponibilidad conserva ocupacion inclusiva de reservas y activos dentro de sus fechas;
un item `OVERDUE`, o `ACTIVE` vencido sin devolver, mantiene ocupacion abierta.
Los items con devolucion real y el mantenimiento cancelado no bloquean.
Se utiliza `expectedReturnDate` vigente despues de extensiones.

Los registros contienen `equipmentId`, `equipmentCode`, `equipmentName`, `equipmentStatus`,
`rentalItemId`, `rentalId`, `clientId`, `clientName`, `status`, `startDate` y `expectedReturnDate`.
Los campos de renta son nulos en `AVAILABLE`. Los demas reportes muestran una fila por item,
mientras `summary.machineCount` cuenta maquinas distintas en todos los resultados.
`summary.asOf` identifica la fecha local utilizada para el calculo.

Orden: disponibles por codigo y UUID de maquina; rentadas por codigo y UUID de item;
atrasadas y proximas a vencer por fecha esperada y UUID de item, todos ascendentes.

### Rentas por cliente y saldos pendientes

| Ruta GET | Filtros y seleccion |
| --- | --- |
| `/api/v1/reports/rentals-by-client` | `clientId` obligatorio; incluye todos los estados, incluidos `DRAFT` y `CANCELLED`. |
| `/api/v1/reports/pending-balances` | `clientId` opcional; solo rentas `RESERVED`, `ACTIVE`, `OVERDUE` o `RETURNED` con saldo positivo. |

Ambos comparten registros con `rentalId`, `clientId`, `clientName`, `status`, `currency`,
`machineCount`, `createdAt`, `grandTotal`, `totalPaid` y `pendingBalance`.
`createdAt` es un instante UTC. El resumen contiene `grandTotal`, `totalPaid`,
`pendingBalance` y `currency`, sumados sobre todas las filas filtradas.

```text
grandTotal = suma de agreedPrice de items + suma de additionalPrice de extensiones
totalPaid = suma de pagos RECORDED con paymentMethod distinto de CREDIT
pendingBalance = grandTotal - totalPaid
```

Items, extensiones y pagos se agregan por separado para evitar multiplicar importes
cuando una renta tiene varias maquinas, extensiones o pagos. Saldos refleja la deuda actual
y no acepta un rango de fechas de pagos. Los borradores y canceladas no aparecen como deuda.

Orden: rentas por creacion descendente y UUID de renta descendente; saldos por importe
pendiente descendente y UUID de renta ascendente.

### `GET /api/v1/reports/received-payments`

`from` y `to` obligatorios; `clientId` opcional. Incluye pagos `RECORDED` con metodo
distinto de `CREDIT`, incluso anticipos de borradores y cobros registrados antes de cancelar
una renta. Excluye pagos `VOIDED`.

Los registros contienen `paymentId`, `rentalId`, `clientId`, `clientName`, `paymentDate`,
`paymentMethod`, `reference` (puede ser nula), `amount` y `currency`.
El resumen contiene `receivedTotal` y `currency`.
Orden por fecha de pago descendente y UUID de pago descendente.

### `GET /api/v1/reports/income`

Usa los mismos filtros y pagos validos que `received-payments`. Representa dinero cobrado,
independientemente del estado de la renta y del total acordado.
Agrupa por dia, omite dias sin cobros y ordena por fecha ascendente.

Los registros contienen `date`, `paymentCount` y `amount`.
El resumen contiene `receivedTotal`, `paymentCount` y `currency`.
La suma de ingresos coincide con pagos recibidos para los mismos filtros,
independientemente de las paginas elegidas.

### Acceso y limitacion actual

Los reportes necesitan el permiso `REPORTS_VIEW`. `app.security.public-reports-api`
abre los `GET` sin sesión y solo se usa en el perfil `test`.

La pantalla `/reports` ofrece pestanas de Maquinas, Rentas por cliente y Finanzas,
filtros, conteos/totales HNL, paginacion y actualizacion manual. Pagos e ingresos abren
con el rango del primer dia del mes hasta hoy; rentas por cliente requiere seleccionar uno.
No incluye graficas, exportaciones, historial por maquina, entregas ni devoluciones.

Los reportes de rentadas, atrasadas y proximos vencimientos pueden estar vacios mientras
no exista el flujo de entrega. Reconocen los estados actuales sin convertir reservas en
entregas ni modificar estados durante consultas; las pruebas preparan esos estados como fixtures.

## Calendario — MVP-014

`GET /api/v1/calendar` proyecta eventos desde rentas, items, extensiones y mantenimiento.
No crea eventos persistidos ni modifica estados o auditoría al consultar.

| Parámetro | Regla |
| --- | --- |
| `from`, `to` | Obligatorios, `YYYY-MM-DD`, límites inclusivos; máximo 366 días, años 1–9998 |
| `equipmentId` | UUID opcional; omitir para calendario general |
| `types` | Tipos separados por coma; omitir para todos |
| `status` | Opcional: `RESERVED`, `ACTIVE`, `OVERDUE`, `RETURNED`; aplica al estado efectivo del item y excluye mantenimiento |

Tipos: `RENTAL`, `DELIVERY` (entrega prevista), `EXPECTED_RETURN`, `RETURN`,
`EXTENSION`, `MAINTENANCE`. Los borradores y cancelados se excluyen.

La respuesta es `{ from, to, today, timeZone, events }`. `today` y el cálculo de
atrasos usan la zona configurada, por defecto `America/Tegucigalpa`.
Cada evento contiene:

- `id` estable (`TIPO:UUID`), `type`, `title`, `startDate`, `endDate` inclusiva.
- `equipmentId`, `equipmentCode`, `equipmentName`.
- `rentalId`, `rentalItemId`, `clientId`, `clientName`, `extensionId`, `maintenanceId`;
  referencias no aplicables son nulas.
- `status` efectivo, `overdueDays`, `openEnded`; mantenimiento tiene estado nulo.
- `expectedReturnDate`, `actualReturnDate`, `previousReturnDate`, `newReturnDate`, `reason`;
  campos no aplicables son nulos.

El periodo de renta usa la devolución real cuando existe, o la fecha esperada vigente.
Un item sin devolución está atrasado si es `OVERDUE`, o si es `ACTIVE` y su fecha
esperada es anterior a hoy. Su periodo de renta tiene `endDate: null` y
`openEnded: true`: también aparece en rangos futuros hasta registrar devolución.
`overdueDays` nunca es negativo. Una devolución real prevalece sobre el estado persistido.
La fecha de inicio representa entrega prevista; no constituye prueba de entrega real.
La devolución esperada solo aparece para items pendientes. Cada extensión ocupa desde
el día posterior a `previousReturnDate` hasta `newReturnDate`, conservando su historial.

Se devuelven únicamente eventos que intersectan el rango, ordenados por fecha inicial,
código de máquina e identificador. Parámetros inválidos devuelven `400`; máquina
inexistente, `404`. Un rango válido sin eventos devuelve `200` con lista vacía.

`app.security.public-calendar-api` es `false` por defecto, `true` en `local`/`test`.
Habilitada permite solo GET; deshabilitada rechaza la consulta con `403`, conservando
el patrón de seguridad anterior a la integración de Cognito.

Las pantallas son `/calendar` y `/equipment/{id}/calendar`. La segunda admite
`?date=YYYY-MM-DD` para posicionar el calendario al revisar un conflicto.

## Fotografias privadas (MVP-015)

Todas las rutas usan `/api/v1`. Las respuestas incluyen `Cache-Control: no-store`.

| Metodo | Ruta | Resultado |
| --- | --- | --- |
| POST | `/equipment/{id}/photos/uploads` | `201`: prepara la foto principal |
| GET | `/equipment/{id}/photos` | `200`: array con cero o una principal vigente |
| POST | `/rentals/{rentalId}/items/{itemId}/photos/uploads` | `201`: prepara evidencia |
| GET | `/rentals/{rentalId}/items/{itemId}/photos` | `200`: evidencias ordenadas por confirmacion e ID |
| POST | `/photos/{photoId}/confirm` | `200`: metadatos confirmados; sin cuerpo de solicitud |
| GET | `/photos/{photoId}/read-url` | `200`: `{url, expiresAt}` para lectura temporal |

Solicitud de preparacion:

```json
{
  "requestId": "d2e54e22-f4b2-4507-a5fc-bd1942d8cd40",
  "contentType": "image/webp",
  "fileSize": 450000
}
```

La evidencia agrega `photoType: "DELIVERY"` o `"RETURN"`. La principal permite omitirlo
(o usar `EQUIPMENT`). Se comprueba que el item pertenezca a la renta indicada.
Solo se preparan evidencias en rentas confirmadas, distintas de `DRAFT` y `CANCELLED`;
las evidencias ya guardadas siguen disponibles para consulta aunque se cancele la renta.

Preparar devuelve `{photoId, url, method: "PUT", headers, expiresAt, confirmed}`.
El navegador envia el Blob directamente a `url`, con los encabezados devueltos y sin credenciales.
Nunca debe enviar los bytes mediante la API Spring o el proxy Next.js.
Si `confirmed` es true, `url` es null: se omite el PUT y se repite solo la confirmacion.

- La URL de PUT dura cinco minutos; la sesion pendiente dura 15 minutos.
- Repetir el mismo `requestId`, contexto, formato y tamano reutiliza la sesion. Reutilizarlo
  para otro contexto o contenido declarado devuelve `409`.
- Confirmar valida el tamano real (1 a 2097152 bytes), MIME declarado y real, decodificacion
  y dimensiones de hasta 1600 px por lado. Admite JPEG, PNG y WebP.
- Se copia el objeto temporal con condicion ETag a una clave definitiva que no acepta PUT
  del cliente. Reutilizar la URL temporal no cambia una fotografia confirmada.
- Las cargas pendientes no aparecen en las consultas ni reciben URL de lectura.
- Confirmar nuevamente devuelve los mismos metadatos sin duplicar auditoria ni restaurar
  una principal reemplazada. La ultima confirmacion de reemplazo exitosa queda vigente.
- El reemplazo conserva metadatos de la anterior y elimina sus bytes despues del commit.
  Los fallos de eliminacion quedan pendientes para el comando de mantenimiento.
- Las evidencias admiten multiples fotos por tipo e item. No existe endpoint para eliminarlas.

Los metadatos son `{id, photoType, equipmentId, rentalId, rentalItemId, contentType,
fileSize, createdAt, createdBy}`. `createdAt` corresponde a la confirmacion; los IDs
relacionales de renta son null para una principal. Las URLs de GET duran cinco minutos,
no se guardan en la base ni en almacenamiento persistente del navegador, y deben renovarse
cuando vencen. Una clave sin firma no otorga acceso al archivo.

Errores: `400` para archivo/solicitud invalida, `404` para contexto o fotografia no visible,
`409` para sesion vencida, conflicto o archivo aun no subido, `503` para almacenamiento
no disponible y `403` si la API de fotografias esta deshabilitada.

`app.security.public-photos-api` se habilita solo en local/test. Fuera de esos perfiles
permanece deshabilitada hasta integrar Cognito en MVP-017. Las reglas fotográficas se
aplican antes que las reglas amplias de maquinas y rentas. El actor local es `system`.

## Notificaciones push (MVP-019, decisión 0009)

Todas necesitan sesión, con cualquier rol. Cada usuario gestiona solo los navegadores que él activó.

| Método y ruta | Qué hace |
| --- | --- |
| `GET /api/v1/notifications/push/config` | `{enabled, publicKey}`. `publicKey` es el `applicationServerKey` para `PushManager.subscribe`; `enabled` es false mientras el servidor no tiene llaves VAPID. |
| `PUT /api/v1/notifications/push/subscription` | Cuerpo: el `PushSubscription.toJSON()` del navegador, `{endpoint, keys: {p256dh, auth}}`. Guarda el navegador para el usuario (si era de otro usuario, pasa a este). `204`. |
| `DELETE /api/v1/notifications/push/subscription` `{endpoint}` | Desactiva ese navegador si es del usuario; si no, no hace nada. `204`. |
| `POST /api/v1/notifications/push/test` | Envía una notificación de prueba a los navegadores del usuario. `{delivered}`. |

Errores: `400` si el endpoint no es `https` de un servicio de push conocido o las llaves no son válidas, y
`409` si push no está configurado o, en la prueba, si el usuario no tiene navegadores activados.

El mensaje que recibe el service worker es `{title, body, url, tag}`. `url` siempre es una ruta de la app.
