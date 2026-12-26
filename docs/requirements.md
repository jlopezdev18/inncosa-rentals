# Requerimientos - Inncosa Rentas

## Contexto

Ferretería Inncosa necesita una aplicación PWA para controlar la renta de máquinas y equipos desde teléfonos y computadoras. La aplicación será usada inicialmente por aproximadamente cinco usuarios.

## Requerimientos funcionales

### Autenticación y usuarios

- Se inicia sesión con número de celular y contraseña, y se cierra sesión desde el menú de usuario.
- Roles `SUPERADMIN`, `ADMIN` y `USER`. Cada `USER` tiene los permisos que le elija un administrador (decisión 0008).
- El administrador crea, edita y desactiva usuarios desde la app y les da una contraseña temporal.
- El administrador recupera su contraseña con un enlace enviado a su correo.
- Solo `SUPERADMIN` gestiona administradores y anula pagos. `ADMIN` gestiona a los `USER` y sus permisos.
- La app no debe confiar en roles enviados por el navegador: Spring Boot aplica la autorización por permiso.
- Ver la decisión 0007.

### Máquinas y equipos

- El administrador puede crear y editar máquinas.
- El código de máquina será automático.
- Campos iniciales:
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
- `name` es obligatorio.
- `description` es obligatoria.
- `brand`, `model`, `year` y fotografía son opcionales inicialmente.
- El año debe validarse.
- El identificador principal será UUID.
- Estados:
  - `AVAILABLE`
  - `RESERVED`
  - `RENTED`
  - `MAINTENANCE`
  - `INACTIVE`
- Una máquina con historial no debe eliminarse físicamente; debe marcarse `INACTIVE`.

### Clientes

- El administrador podrá crear y editar clientes.
- Campos iniciales:
  - `id`
  - `name`
  - `identity_number`
  - `phone`
  - `rtn`
  - `email`
  - `address`
  - `notes`
  - `created_at`
  - `created_by`
  - `updated_at`
  - `updated_by`
- Obligatorios en el MVP:
  - `name`
  - `identity_number`
  - `phone`
- `address`, `rtn`, `email` y `notes` serán opcionales.

### Rentas

- Una renta puede contener una o varias máquinas.
- Se usarán entidades separadas: `rentals` y `rental_items`.
- Cada máquina dentro de una renta tendrá fechas, precio, estado y condiciones independientes.
- El precio será ingresado manualmente por un administrador.
- El precio acordado debe guardarse en `rental_items`.
- Modalidades:
  - `DAILY`
  - `WEEKLY`
  - `MONTHLY`
  - `FIXED`
- Estados candidatos:
  - `DRAFT`
  - `RESERVED`
  - `ACTIVE`
  - `OVERDUE`
  - `RETURNED`
  - `CANCELLED`

### Disponibilidad

- Una máquina no puede tener dos rentas reservadas o activas con fechas superpuestas.
- La validación se debe realizar en Spring Boot al confirmar la renta o extensión.
- Fórmula base de conflicto:

```text
new_start_date <= existing_end_date
AND
new_end_date >= existing_start_date
```

- La validación debe considerar:
  - Reservas.
  - Rentas activas.
  - Extensiones.
  - Rentas atrasadas sin devolución.
  - Periodos de mantenimiento.
- Si existe conflicto, la API debe impedir la operación e indicar máquina, fechas ocupadas y referencia al calendario.
- No habrá excepciones administrativas en el MVP.

### Extensiones

- Una máquina puede extender su renta una o varias veces.
- Cada extensión debe conservar la fecha anterior.
- Cada extensión debe registrar usuario, fecha, razón y costo adicional.
- El costo adicional podrá representar el mes, semana, día o periodo adicional acordado.
- Se permitirá costo adicional `0` solo si se registra una razón.
- La extensión debe validar conflictos.
- La extensión debe actualizar la fecha vigente del `rental_item`.
- La extensión debe reflejarse en calendarios.

### Pagos y saldos

- Una renta puede recibir múltiples pagos.
- Los pagos pueden ser anticipos, parciales, posteriores o liquidaciones.
- Cada pago debe almacenarse como registro independiente.
- Métodos:
  - `CASH`
  - `TRANSFER`
  - `CARD`
  - `CREDIT`
  - `OTHER`
- Estados financieros:
  - `UNPAID`
  - `PARTIALLY_PAID`
  - `PAID`
  - `CREDIT_PENDING`
- El sistema debe calcular:
  - `rental_subtotal`
  - `extension_total`
  - `additional_charges`
  - `grand_total`
  - `total_paid`
  - `pending_balance`
- No se deben eliminar pagos silenciosamente.
- Las anulaciones o correcciones deben auditarse.

### Notas

- Deben existir notas fechadas por máquina.
- Deben existir notas específicas de renta.
- No se deben mezclar notas generales de máquina con notas de renta.
- Tipos de nota de máquina:
  - `GENERAL`
  - `MAINTENANCE`
  - `DAMAGE`
  - `REPAIR`
  - `OBSERVATION`
  - `RENTAL`
  - `AVAILABILITY`
- Las modificaciones de notas deben registrarse en auditoría.

### Calendarios

- Debe existir calendario individual por máquina:

```text
/equipment/{equipmentId}/calendar
```

- Debe existir calendario general:

```text
/calendar
```

- El calendario debe mostrar rentas actuales, futuras, entregas, devoluciones esperadas, extensiones, atrasos y mantenimiento.
- Los eventos no se almacenarán duplicados en una tabla de calendario.
- Los eventos se generarán desde `rental_items`, `rental_extensions` y periodos de mantenimiento.
- Se compararán FullCalendar Community y React Big Calendar antes de implementar.

### Fotografías

- Las fotografías se almacenarán en S3, no en la base de datos.
- En local se usará MinIO.
- El bucket será privado.
- Se usarán URLs prefirmadas.
- Spring Boot debe autorizar cada operación.
- La subida será directa desde la PWA.
- Se preferirá WebP.
- Tamaño objetivo: 300 KB a 500 KB.
- Tamaño visual aproximado: máximo 1600 px.
- La base de datos guardará solo metadatos y `object_key`.

### Auditoría

- Se auditarán acciones importantes:
  - Creación y edición de máquinas.
  - Cambios de estado.
  - Creación y modificación de rentas.
  - Cambios de precio.
  - Extensiones.
  - Pagos.
  - Anulaciones.
  - Entregas.
  - Devoluciones.
  - Modificación de notas.
- No se deben guardar contraseñas, tokens ni datos sensibles innecesarios en auditoría.

### Reportes

- Reportes iniciales:
  - Máquinas disponibles.
  - Máquinas rentadas.
  - Máquinas atrasadas.
  - Rentas próximas a vencer.
  - Rentas por cliente.
  - Pagos recibidos.
  - Saldos pendientes.
  - Historial por máquina.
  - Ingresos por rango de fechas.
- Exportación a Excel o PDF queda fuera del MVP inicial.

### PWA y notificaciones

- La PWA se implementará con APIs estándar del navegador.
- No se usará Serwist ni `next-pwa`.
- El MVP incluirá PWA instalable y caché básico.
- Las notificaciones push forman parte del alcance aprobado. Se envían con Web Push estándar (decisión 0009):
  devolución hoy, devolución mañana, devolución vencida y renta extendida.
- El funcionamiento offline completo se implementará al final del proyecto.

## Requerimientos no funcionales

- Interfaz moderna, profesional y usable en móvil y escritorio.
- Frontend con Next.js, TypeScript estricto, App Router y Mantine.
- Backend con Java 21, Spring Boot, Maven y monolito modular.
- Desarrollo local con PostgreSQL y MinIO.
- Pruebas unitarias, integración y flujos principales.
- Infraestructura como código con AWS SAM.
- Región AWS preferida: `us-east-1`.
- Costo objetivo: USD 0 a USD 3 mensuales para cinco usuarios.
- No se crearán recursos de AWS sin autorización explícita.
- Zona horaria de presentación: `America/Tegucigalpa`.
- Timestamps técnicos y auditoría en UTC.

## Fuera del MVP inicial

- Administración completa de usuarios desde la app.
- Exportación Excel/PDF.
- Excepciones administrativas de disponibilidad.
- Firma digital.
- Integraciones contables.
- Reportes financieros avanzados.
- Mantenimiento preventivo avanzado.

