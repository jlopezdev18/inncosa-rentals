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

## Rutas base previstas

- `/api/v1/rentals`
- `/api/v1/payments`
- `/api/v1/calendar`
- `/api/v1/reports`
