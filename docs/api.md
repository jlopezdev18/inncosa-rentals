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

## Rutas base previstas

- `/api/v1/clients`
- `/api/v1/equipment`
- `/api/v1/rentals`
- `/api/v1/payments`
- `/api/v1/calendar`
- `/api/v1/reports`
