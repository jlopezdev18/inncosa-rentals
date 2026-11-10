# Backlog Propuesto Para Linear

Estado: creado en Linear.

Proyecto en Linear: https://linear.app/josedev318/project/sistema-de-rentas-inncosa-mvp-9640993a5a16

## Proyecto

Nombre: `Sistema de Rentas Inncosa - MVP`

## Estados sugeridos

- `Backlog`
- `Todo`
- `In Progress`
- `In Review`
- `Done`
- `Canceled`

## Etiquetas

- `frontend`
- `backend`
- `database`
- `aws`
- `security`
- `pwa`
- `testing`
- `documentation`
- `bug`

## Milestones

### M1 - Base del proyecto y documentación

Objetivo: dejar aprobados alcance, documentación inicial, estructura de trabajo y decisiones base.

### M2 - Desarrollo local

Objetivo: levantar PostgreSQL, MinIO, backend y frontend en ambiente local.

### M3 - Operación principal

Objetivo: implementar clientes, máquinas, rentas, disponibilidad, pagos y extensiones.

### M4 - Experiencia operativa

Objetivo: implementar notas, auditoría, calendarios, fotografías, reportes y PWA básica.

### M5 - Seguridad, pruebas y despliegue

Objetivo: implementar Cognito, pruebas completas, infraestructura SAM, estimación de costos y despliegue autorizado.

### M6 - Offline y cierre del MVP

Objetivo: implementar funcionamiento offline con Dexie, sincronización, notificaciones push y documentación final.

## Issues

## Mapa de issues creados

| MVP | Linear |
| --- | --- |
| MVP-001 | JOS-5 |
| MVP-002 | JOS-6 |
| MVP-003 | JOS-7 |
| MVP-004 | JOS-8 |
| MVP-005 | JOS-9 |
| MVP-006 | JOS-10 |
| MVP-007 | JOS-11 |
| MVP-008 | JOS-12 |
| MVP-009 | JOS-13 |
| MVP-010 | JOS-14 |
| MVP-011 | JOS-15 |
| MVP-012 | JOS-16 |
| MVP-013 | JOS-17 |
| MVP-014 | JOS-18 |
| MVP-015 | JOS-19 |
| MVP-016 | JOS-20 |
| MVP-017 | JOS-21 |
| MVP-018 | JOS-22 |
| MVP-019 | JOS-23 |
| MVP-020 | JOS-24 |
| MVP-021 | JOS-25 |
| MVP-022 | JOS-26 |
| MVP-023 | JOS-27 |
| MVP-024 | JOS-28 |

### MVP-001 - Documentar alcance aprobado

Prioridad: Alta  
Etiquetas: `documentation`  
Milestone: M1

Objetivo: registrar el alcance funcional y no funcional del MVP.

Criterios de aceptación:

- Requerimientos funcionales documentados.
- Requerimientos no funcionales documentados.
- Fuera de alcance documentado.
- Decisiones principales registradas.

Verificación:

- Revisar `docs/requirements.md`.
- Revisar `docs/decisions/`.

### MVP-002 - Crear estructura inicial del monorepo

Prioridad: Alta  
Etiquetas: `documentation`, `frontend`, `backend`  
Milestone: M1  
Dependencias: MVP-001

Objetivo: crear la estructura base del repositorio sin implementar lógica.

Criterios de aceptación:

- Existe `frontend/`.
- Existe `backend/`.
- Existe `infrastructure/`.
- Existe `docs/`.
- Existe `.env.example`.
- Existe `.gitignore`.
- No hay secretos.

Verificación:

- Listar archivos del repositorio.
- Revisar que no existan credenciales.

### MVP-003 - Configurar Docker Compose local

Prioridad: Alta  
Etiquetas: `database`, `testing`  
Milestone: M2  
Dependencias: MVP-002

Objetivo: levantar PostgreSQL y MinIO para desarrollo local.

Criterios de aceptación:

- PostgreSQL inicia con Docker Compose.
- MinIO inicia con Docker Compose.
- Variables documentadas en `.env.example`.
- README explica cómo levantar servicios.

Verificación:

- Ejecutar Docker Compose.
- Confirmar conexión a PostgreSQL.
- Confirmar acceso local a MinIO.

### MVP-004 - Crear backend Spring Boot base

Prioridad: Alta  
Etiquetas: `backend`  
Milestone: M2  
Dependencias: MVP-003

Objetivo: crear backend Java 21 con Spring Boot, Maven, perfiles y estructura modular.

Criterios de aceptación:

- Proyecto compila.
- Perfil `local` funciona.
- Perfil `test` funciona.
- Estructura modular creada.
- Endpoint health disponible.

Verificación:

- Ejecutar pruebas.
- Ejecutar aplicación localmente.

### MVP-005 - Crear frontend Next.js base

Prioridad: Alta  
Etiquetas: `frontend`  
Milestone: M2  
Dependencias: MVP-002

Objetivo: crear frontend con Next.js, TypeScript estricto y Mantine.

Criterios de aceptación:

- App inicia localmente.
- TypeScript estricto activo.
- Mantine configurado.
- Layout responsive base creado.

Verificación:

- Ejecutar build.
- Abrir app en navegador.

### MVP-006 - Implementar máquinas en backend

Prioridad: Alta  
Etiquetas: `backend`, `database`, `testing`  
Milestone: M3  
Dependencias: MVP-004

Objetivo: crear entidad, DTOs, validaciones y API de máquinas.

Criterios de aceptación:

- Crear máquina con `name` y `description`.
- Generar `code` automático.
- Validar año.
- Editar máquina.
- Cambiar estado.
- Marcar `INACTIVE` en lugar de eliminar cuando tenga historial.
- Pruebas unitarias e integración.

Verificación:

- Probar API con casos válidos e inválidos.
- Ejecutar tests.

### MVP-007 - Implementar UI de máquinas

Prioridad: Alta  
Etiquetas: `frontend`  
Milestone: M3  
Dependencias: MVP-005, MVP-006

Objetivo: crear pantallas para listar, crear y editar máquinas.

Criterios de aceptación:

- Formulario valida `name` y `description`.
- Tabla/lista responsive.
- Estados visibles con texto e indicador.
- Notificaciones de éxito/error.

Verificación:

- Probar en escritorio y móvil.
- Ejecutar build frontend.

### MVP-008 - Implementar clientes

Prioridad: Alta  
Etiquetas: `frontend`, `backend`, `database`  
Milestone: M3  
Dependencias: MVP-004, MVP-005

Objetivo: crear CRUD de clientes con campos obligatorios aprobados.

Criterios de aceptación:

- Crear cliente con nombre, identidad, teléfono y dirección.
- Editar cliente.
- Validar campos obligatorios.
- Buscar clientes.

Verificación:

- Probar API.
- Probar UI.
- Ejecutar tests relevantes.

### MVP-009 - Implementar rentas con múltiples máquinas

Prioridad: Alta  
Etiquetas: `backend`, `frontend`, `database`  
Milestone: M3  
Dependencias: MVP-006, MVP-008

Objetivo: crear rentas con uno o varios `rental_items`.

Criterios de aceptación:

- Crear renta en borrador.
- Agregar varias máquinas.
- Definir precio y modalidad por máquina.
- Confirmar renta.
- Ver detalle de renta.

Verificación:

- Crear renta con dos máquinas.
- Confirmar que precios históricos no cambian al editar máquina.

### MVP-010 - Validar disponibilidad y conflictos

Prioridad: Alta  
Etiquetas: `backend`, `testing`  
Milestone: M3  
Dependencias: MVP-009

Objetivo: impedir fechas superpuestas en reservas, rentas activas, extensiones y mantenimiento.

Criterios de aceptación:

- Backend detecta solapamientos.
- Conflicto indica máquina y fechas ocupadas.
- No depende de validación frontend.
- Tests cubren casos límite.

Verificación:

- Intentar crear dos rentas superpuestas.
- Ejecutar pruebas de integración.

### MVP-011 - Implementar pagos y saldos

Prioridad: Alta  
Etiquetas: `backend`, `frontend`, `testing`  
Milestone: M3  
Dependencias: MVP-009

Objetivo: registrar pagos múltiples y calcular saldo.

Criterios de aceptación:

- Registrar anticipo.
- Registrar pago parcial.
- Registrar pago posterior.
- Calcular `grand_total`, `total_paid` y `pending_balance`.
- Cambiar estado financiero correctamente.
- Auditar anulaciones.

Verificación:

- Probar renta con dos pagos.
- Confirmar saldo en API y UI.

### MVP-012 - Implementar extensiones

Prioridad: Alta  
Etiquetas: `backend`, `frontend`, `testing`  
Milestone: M3  
Dependencias: MVP-010, MVP-011

Objetivo: extender fechas de renta conservando historial y costo adicional.

Criterios de aceptación:

- Registrar extensión.
- Guardar fecha anterior.
- Guardar nueva fecha.
- Guardar razón.
- Guardar costo adicional.
- Validar conflictos.
- Actualizar saldo y calendario.

Verificación:

- Extender renta sin conflicto.
- Intentar extensión con conflicto.
- Validar saldo.

### MVP-013 - Implementar notas y auditoría

Prioridad: Media  
Etiquetas: `backend`, `frontend`, `security`  
Milestone: M4  
Dependencias: MVP-006, MVP-009

Objetivo: crear notas fechadas y auditoría de acciones importantes.

Criterios de aceptación:

- Crear nota de máquina.
- Crear nota de renta.
- Mantener notas separadas.
- Auditar modificaciones.
- No guardar secretos.

Verificación:

- Crear y editar notas.
- Revisar registros de auditoría.

### MVP-014 - Implementar calendarios

Prioridad: Alta  
Etiquetas: `frontend`, `backend`  
Milestone: M4  
Dependencias: MVP-010, MVP-012

Objetivo: mostrar calendario general e individual.

Criterios de aceptación:

- Comparar FullCalendar Community y React Big Calendar.
- Elegir una biblioteca gratuita.
- Mostrar eventos generados desde datos de renta y mantenimiento.
- Permitir filtros.
- Identificar atrasos sin depender solo de color.

Verificación:

- Revisar calendario general.
- Revisar calendario individual de máquina.

### MVP-015 - Implementar fotografías con MinIO/S3

Estado local: implementado y verificado. Evidencia y limites en [mvp-015-verification.md](mvp-015-verification.md).
El estado del ticket de Linear no se modifica automaticamente desde esta documentacion.

Prioridad: Alta  
Etiquetas: `frontend`, `backend`, `aws`, `security`  
Milestone: M4  
Dependencias: MVP-006, MVP-009

Objetivo: subir fotografías privadas mediante URLs prefirmadas.

Criterios de aceptación:

- Backend autoriza solicitud de URL prefirmada.
- PWA sube directo a MinIO en local.
- Metadatos se guardan en base de datos.
- Se valida tipo y tamaño.
- Se prefiere WebP.

Verificación:

- Subir foto de máquina.
- Subir foto de entrega o devolución.
- Confirmar que la URL directa no es pública.

### MVP-016 - Implementar reportes básicos

Prioridad: Media  
Etiquetas: `frontend`, `backend`  
Milestone: M4  
Dependencias: MVP-009, MVP-011

Objetivo: presentar reportes operativos iniciales.

Criterios de aceptación:

- Máquinas disponibles.
- Máquinas rentadas.
- Máquinas atrasadas.
- Próximas a vencer.
- Rentas por cliente.
- Pagos recibidos.
- Saldos pendientes.
- Ingresos por rango.

Verificación:

- Crear datos de prueba.
- Revisar cada reporte en pantalla.

### MVP-017 - Implementar autenticación y roles con Cognito

Prioridad: Alta  
Etiquetas: `security`, `aws`, `frontend`, `backend`  
Milestone: M5  
Dependencias: MVP-004, MVP-005

Objetivo: proteger frontend y backend con Cognito y JWT.

Criterios de aceptación:

- Login funciona.
- API valida JWT.
- Roles aplican permisos.
- Empleado tiene solo permisos aprobados.
- No se exponen secretos.

Verificación:

- Probar como ADMIN.
- Probar como EMPLOYEE.
- Intentar acciones no autorizadas.

### MVP-018 - Implementar PWA básica

Prioridad: Media  
Etiquetas: `pwa`, `frontend`  
Milestone: M4  
Dependencias: MVP-005

Objetivo: hacer la aplicación instalable con manifiesto y service worker básico.

Criterios de aceptación:

- Existe manifiesto.
- Existen iconos.
- Service worker registra correctamente.
- Caché básico funciona.
- Página offline básica visible.

Verificación:

- Revisar Lighthouse o DevTools.
- Instalar app en navegador compatible.

### MVP-019 - Implementar notificaciones push

Prioridad: Media  
Etiquetas: `pwa`, `backend`, `aws`  
Milestone: M6  
Dependencias: MVP-018, MVP-017

Objetivo: enviar notificaciones para vencimientos, atrasos y eventos importantes.

Criterios de aceptación:

- Usuario puede autorizar notificaciones.
- Suscripción push se guarda de forma segura.
- Se puede enviar notificación de prueba.
- Se notifican rentas próximas a vencer.
- Se documentan limitaciones en iPhone.

Verificación:

- Probar en navegador compatible.
- Probar revocación de permisos.

### MVP-020 - Implementar pruebas completas

Prioridad: Alta  
Etiquetas: `testing`  
Milestone: M5  
Dependencias: MVP-006, MVP-008, MVP-009, MVP-010, MVP-011, MVP-012

Objetivo: cubrir flujos críticos con pruebas.

Criterios de aceptación:

- Tests de backend para disponibilidad.
- Tests de backend para pagos.
- Tests de backend para extensiones.
- Tests de autorización.
- Tests de frontend para formularios críticos.
- E2E de flujo principal.

Verificación:

- Ejecutar suite completa.

### MVP-021 - Crear infraestructura AWS SAM

Prioridad: Alta  
Etiquetas: `aws`, `security`  
Milestone: M5  
Dependencias: MVP-017, MVP-020

Objetivo: describir infraestructura serverless con AWS SAM.

Criterios de aceptación:

- API Gateway definido.
- Lambda definida.
- Cognito definido.
- S3 definido.
- Permisos IAM mínimos.
- Logs con retención corta.
- No se despliega sin autorización.

Verificación:

- Validar template SAM.
- Revisar permisos.

### MVP-022 - Estimar costos y configurar budgets

Prioridad: Alta  
Etiquetas: `aws`, `documentation`  
Milestone: M5  
Dependencias: MVP-021

Objetivo: estimar costos oficiales y preparar alertas.

Criterios de aceptación:

- Precios oficiales consultados.
- Estimación mensual documentada.
- Alertas propuestas de USD 1, USD 3 y USD 5.
- Usuario autoriza antes de desplegar.

Verificación:

- Revisar `docs/aws-costs.md`.

### MVP-023 - Desplegar MVP en AWS

Prioridad: Alta  
Etiquetas: `aws`, `documentation`  
Milestone: M5  
Dependencias: MVP-021, MVP-022

Objetivo: desplegar frontend y backend en AWS después de autorización.

Criterios de aceptación:

- Backend disponible por API Gateway.
- Frontend disponible por CloudFront.
- Cognito operativo.
- S3 privado operativo.
- Logs visibles.

Verificación:

- Probar flujo principal en entorno desplegado.

### MVP-024 - Implementar offline final con Dexie

Prioridad: Media  
Etiquetas: `pwa`, `frontend`, `testing`  
Milestone: M6  
Dependencias: MVP-018, MVP-020, MVP-023

Objetivo: permitir operaciones seleccionadas sin conexión y sincronización posterior.

Criterios de aceptación:

- IndexedDB con Dexie.
- Indicador de conexión.
- Cola de operaciones pendientes.
- UUID o clave de idempotencia.
- Sincronización al recuperar conexión.
- Manejo de errores de sincronización.
- Limitaciones de iOS documentadas.

Verificación:

- Simular offline.
- Crear operación pendiente.
- Volver online.
- Confirmar sincronización sin duplicados.
