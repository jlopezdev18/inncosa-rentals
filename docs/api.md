# API

Documento de diseno de la API.

Estado: pendiente para la Fase 5. Por ahora solo se documentan endpoints reales ya implementados.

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

MVP-009 valida estado basico, no solapamientos de fechas. Reservas y rentas activas con fechas
superpuestas, extensiones y periodos de mantenimiento se validaran en MVP-010.
La confirmacion cambia renta e items; conserva el estado global de la maquina.
Pagos, estados financieros, entregas, devoluciones y extensiones se implementaran por separado.

## Rutas base previstas

- `/api/v1/payments`
- `/api/v1/calendar`
- `/api/v1/reports`
