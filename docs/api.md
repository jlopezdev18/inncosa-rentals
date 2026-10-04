# API

Documento de diseno de la API.

Estado: se documentan los endpoints reales implementados hasta MVP-012.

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
- `mainPhotoKey` acepta hasta 500 caracteres.
- `brand`, `model`, `year` y `mainPhotoKey` son opcionales.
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
  "mainPhotoKey": "equipment/taladro.webp"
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
  "mainPhotoKey": "equipment/taladro.webp",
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
  "phone": "+504 9999-0000",
  "address": "Barrio El Centro",
  "rtn": "08011990000123",
  "email": "ana@example.com",
  "notes": "Cliente frecuente"
}
```

- `name`, `identityNumber` y `phone` son obligatorios; no aceptan valores vacios ni solo espacios.
- Limites: nombre 120, identidad/telefono/RTN 30, direccion 500, correo 254 y notas 2000 caracteres.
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
este issue no agrega enlaces a pantallas de calendario que aun no existen.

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

## Rutas base previstas

- `/api/v1/calendar`
- `/api/v1/reports`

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
