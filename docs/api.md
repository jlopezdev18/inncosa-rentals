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

## Rutas base previstas

- `/api/v1/clients`
- `/api/v1/rentals`
- `/api/v1/payments`
- `/api/v1/calendar`
- `/api/v1/reports`
