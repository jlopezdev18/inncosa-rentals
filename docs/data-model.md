# Modelo Conceptual Inicial

Este documento describe el modelo conceptual aprobado para el MVP. El diseño físico se definirá después de validar PostgreSQL local, Aurora DSQL, JPA/Hibernate, JDBC y migraciones.

## Entidades

### User

Representa un usuario autorizado de la aplicación, vinculado a Cognito.

Campos conceptuales:

- `id`
- `cognito_subject`
- `name`
- `email`
- `role`
- `active`
- `created_at`
- `updated_at`

### Client

Representa al cliente que renta máquinas.

Campos conceptuales:

- `id`
- `name`
- `identity_number`
- `phone`
- `rtn` (opcional)
- `email`
- `address`
- `notes`
- `created_at`
- `created_by`
- `updated_at`
- `updated_by`

Obligatorios en MVP:

- `name`
- `identity_number`
- `phone`

`address` y `rtn` son opcionales.

### Equipment

Representa una máquina o equipo disponible para renta.

Campos conceptuales:

- `id`
- `code`
- `name`
- `description`
- `brand`
- `model`
- `year`
- `status`
- `main_photo_key`
- `created_at`
- `created_by`
- `updated_at`
- `updated_by`

Estados:

- `AVAILABLE`
- `RESERVED`
- `RENTED`
- `MAINTENANCE`
- `INACTIVE`

### Rental

Encabezado de una renta.

Campos conceptuales:

- `id`
- `client_id`
- `status`
- `financial_status`
- `created_at`
- `created_by`
- `updated_at`
- `updated_by`

### RentalItem

Representa una máquina específica dentro de una renta.

Campos conceptuales:

- `id`
- `rental_id`
- `equipment_id`
- `agreed_price`
- `pricing_type`
- `start_date`
- `expected_return_date`
- `actual_return_date`
- `status`
- `delivery_condition`
- `return_condition`
- `created_at`
- `created_by`
- `updated_at`
- `updated_by`

Modalidades:

- `DAILY`
- `WEEKLY`
- `MONTHLY`
- `FIXED`

Estados:

- `DRAFT`
- `RESERVED`
- `ACTIVE`
- `OVERDUE`
- `RETURNED`
- `CANCELLED`

### RentalExtension

Historial de extensiones de un `RentalItem`.

Campos conceptuales:

- `id`
- `rental_item_id`
- `previous_return_date`
- `new_return_date`
- `additional_price`
- `reason`
- `created_by`
- `created_at`

### Payment

Registro independiente de un pago.

Campos conceptuales:

- `id`
- `rental_id`
- `amount`
- `payment_method`
- `reference`
- `payment_date`
- `notes`
- `status`
- `created_by`
- `created_at`

Métodos:

- `CASH`
- `TRANSFER`
- `CARD`
- `CREDIT`
- `OTHER`

### EquipmentNote

Nota cronológica asociada a una máquina.

Campos conceptuales:

- `id`
- `equipment_id`
- `note_type`
- `description`
- `event_date`
- `created_at`
- `created_by`
- `updated_at`
- `updated_by`

### RentalNote

Nota específica asociada a una renta.

Campos conceptuales:

- `id`
- `rental_id`
- `rental_item_id`
- `description`
- `event_date`
- `created_at`
- `created_by`
- `updated_at`
- `updated_by`

### Photo

Metadatos de una fotografía almacenada en S3 o MinIO.

Campos conceptuales:

- `id`
- `rental_id`
- `rental_item_id`
- `equipment_id`
- `photo_type`
- `object_key`
- `content_type`
- `file_size`
- `created_at`
- `created_by`

Tipos:

- `EQUIPMENT`
- `DELIVERY`
- `RETURN`
- `DAMAGE`
- `REPAIR`

### AuditLog

Registro de auditoría para acciones importantes.

Campos conceptuales:

- `id`
- `user_id`
- `action`
- `entity_type`
- `entity_id`
- `previous_values`
- `new_values`
- `timestamp`

### MaintenancePeriod

Periodo en el que una máquina no está disponible por mantenimiento.

Campos conceptuales:

- `id`
- `equipment_id`
- `start_date`
- `end_date`
- `reason`
- `created_at`
- `created_by`

## Relaciones principales

- Un `Client` puede tener muchas `Rental`.
- Una `Rental` tiene uno o muchos `RentalItem`.
- Un `RentalItem` pertenece a una `Equipment`.
- Un `RentalItem` puede tener muchas `RentalExtension`.
- Una `Rental` puede tener muchos `Payment`.
- Una `Equipment` puede tener muchas `EquipmentNote`.
- Una `Rental` puede tener muchas `RentalNote`.
- Una `Equipment`, `Rental` o `RentalItem` puede tener muchas `Photo`.

## Reglas de fechas

- Las fechas de periodo de renta se modelarán como fechas sin hora cuando sea apropiado.
- `created_at`, `updated_at` y auditoría usarán UTC.
- La presentación usará `America/Tegucigalpa`.

## Calendario

No existirá tabla duplicada de eventos de calendario en el MVP.

Los eventos se generarán desde:

- `RentalItem`.
- `RentalExtension`.
- `MaintenancePeriod`.

