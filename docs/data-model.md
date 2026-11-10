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
- `unit_price` (tarifa manual por unidad)
- `quantity` (cantidad manual de unidades)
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

MVP-015 implementa la tabla `photos` mediante V8. Los archivos viven en MinIO/S3 privado;
la base conserva metadatos y nunca almacena URLs prefirmadas.

- Identidad: `id` y `request_id` unico para reintentos idempotentes.
- Contexto: `equipment_id` obligatorio, y `rental_id`/`rental_item_id` para evidencia.
  La FK compuesta verifica que el item pertenezca a esa renta y maquina.
- Archivo: `staging_key`, `object_key`, `content_type` y `file_size` (1 a 2097152 bytes).
- Ciclo: `status`, `created_at`, `created_by`, `expires_at`, `confirmed_at` y `cleanup_pending`.
- Tipos implementados: `EQUIPMENT`, `DELIVERY`, `RETURN`. `DAMAGE` y `REPAIR` quedan para trabajo futuro.
- Estados: `PENDING` al preparar; `READY` tras validar y confirmar; `SUPERSEDED` al reemplazar
  una principal; `EXPIRED` al limpiar una carga abandonada. La sesion admite confirmacion durante 15 minutos.
- Un indice unico parcial limita a una principal `READY` por maquina. Las evidencias admiten
  multiples filas por tipo e item, y no tienen eliminacion en la API.
- Los metadatos reemplazados se conservan; su archivo definitivo se elimina tras el commit.
  Si falla la eliminacion, `cleanup_pending` permite reintentar el mantenimiento.
- Se registra `CREATE/PHOTO` al confirmar y `UPDATE/EQUIPMENT` al cambiar la principal.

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

### Persistencia de disponibilidad en MVP-010

- `V5__availability_and_maintenance.sql` amplia los estados de `rentals` y `rental_items` con
  `ACTIVE`, `OVERDUE`, `RETURNED` y `CANCELLED`, sin cambiar registros existentes.
- `rental_items.actual_return_date` es opcional y no puede ser anterior al inicio.
  La API lo expone como `actualReturnDate`; su registro operativo queda para el flujo de devoluciones.
- La ocupacion se decide por el estado del item, independientemente del encabezado.
  Una renta activa vencida o atrasada sin devolucion tiene intervalo abierto.
- `maintenance_periods` contiene UUID, FK de maquina, fechas inclusivas, motivo, metadatos de
  creacion/edicion y `cancelled_at`. Cancelar conserva el historial y libera la ocupacion.
- Indices por maquina/estado/fechas en items y por maquina/fechas en mantenimiento vigente.
- Las escrituras de ocupacion bloquean las filas de maquinas en orden UUID dentro de la misma transaccion.
  El servicio compartido requiere una transaccion existente; futuros flujos deben validar y persistir
  sin soltar esos bloqueos. Las extensiones excluyen solo su propio item, nunca la renta completa.
- Se mantienen PostgreSQL local y las restricciones existentes. La compatibilidad de estos bloqueos con
  Aurora DSQL sigue pendiente para la fase AWS; este issue no despliega ni modifica recursos AWS.

### Persistencia de rentas en MVP-009

- Migracion `V4__create_rentals.sql`: crea `rentals` y `rental_items` sin modificar clientes ni maquinas existentes.
- Encabezado: cliente, moneda `HNL`, estado y metadatos. El subtotal se deriva de los items guardados.
- Item: maquina, posicion, modalidad, tarifa decimal, cantidad entera, total acordado decimal,
  fechas independientes, estado y metadatos. Precio total = tarifa por cantidad; en modalidad fija la cantidad es 1.
- UUID como identificadores; claves foraneas para cliente, renta y maquina; unicidad de maquina y posicion dentro de la renta.
- Estados implementados inicialmente: `DRAFT` y `RESERVED`. Los demas estados conceptuales quedan para sus flujos posteriores.
- Guardar y confirmar rechaza maquinas inactivas o en mantenimiento. Solapamientos pertenecen a MVP-010.
- Los borradores requieren al menos un item completo y admiten edicion; al confirmar, encabezado e items se reservan y el acuerdo queda bloqueado.
- Reemplazar un borrador conserva su encabezado y regenera sus items. Confirmar conserva los UUID de items y no altera `equipment.status`.
- Los campos conceptuales de pagos, devoluciones, condiciones y auditoria completa todavia no se incluyen en estas tablas.

### Relaciones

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

MVP-014 implementa esta proyección mediante consultas por rango en el módulo `calendar`.
El contrato conserva finales inclusivos y usa fecha final nula para rentas atrasadas
sin devolución. El estado efectivo y los días de atraso se calculan al consultar con
la fecha de Honduras; no se guardan columnas o eventos duplicados. El historial de
extensiones conserva identificadores propios y la fecha vigente proviene del item.

## Persistencia de pagos y extensiones en MVP-011/MVP-012

- `V6__payments_and_extensions.sql` agrega `payments`, `rental_extensions` y `payment_void_audits`.
  Conserva las tablas y acuerdos previos; historiales nuevos vacios para rentas existentes.
- Cada pago pertenece a una renta y conserva importe decimal, metodo, fecha, referencia, notas,
  usuario/fecha de creacion y estado. Anular agrega motivo, actor y timestamp sin borrar el pago.
- Cada anulacion tiene un registro de auditoria independiente y unico por pago, con estado anterior y nuevo.
  Una correccion se representa mediante anulacion y otro pago, no sobrescribiendo el original.
- Cada extension pertenece a un item y conserva ambas fechas, costo decimal, razon y metadatos.
  La fecha vigente se actualiza en `rental_items.expected_return_date` dentro de la misma transaccion.
- Claves UUID `request_id` unicas por renta para pagos y por item para extensiones evitan duplicados
  durante reintentos. FK, limites de importe y restricciones de fechas/estados protegen persistencia.
- Totales y estado financiero se calculan desde items, extensiones y pagos vigentes. No se mantienen
  columnas de saldo que puedan divergir. `additionalCharges` es 0 hasta implementar otros cargos.
- Crear/anular pagos y extender serializa mediante el bloqueo de la renta; las extensiones retienen
  tambien los bloqueos de equipo de MVP-010 hasta commit. No existen endpoints de borrado de estos historiales.
- El calendario de MVP-014 consumira la fecha actual y el historial de extensiones. Esta fase no crea
  la pantalla de calendario ni una tabla duplicada de eventos.

