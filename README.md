# Inncosa Rentas

Aplicación PWA para controlar rentas de máquinas y equipos de Ferretería Inncosa.

## Estado del proyecto

Fase actual: **MVP-005 - Crear frontend Next.js base - completado**.

Todavía no se ha escrito código, no se han instalado dependencias y no se han creado recursos de AWS.

## Alcance aprobado del MVP

El MVP permitirá operar el flujo principal de rentas con conexión a internet:

- Autenticación con Amazon Cognito.
- Roles iniciales: `ADMIN` y `EMPLOYEE`.
- Gestión de máquinas con código automático.
- Gestión de clientes.
- Rentas con una o varias máquinas.
- Precio manual por máquina rentada.
- Validación de disponibilidad en backend.
- Extensiones con historial y posible costo adicional.
- Pagos anticipados, parciales y posteriores.
- Cálculo de saldos.
- Entregas y devoluciones.
- Notas fechadas por máquina y por renta.
- Calendario individual y calendario general.
- Fotografías privadas con S3 o MinIO en local.
- Auditoría de acciones importantes.
- Reportes básicos en pantalla.
- PWA instalable.
- Notificaciones push.
- Pruebas y documentación.
- Despliegue serverless en AWS, solo después de autorización explícita.

## Arquitectura objetivo

```text
Next.js PWA
    ↓
API Gateway HTTP API
    ↓
Java + Spring Boot en AWS Lambda
    ↓
Aurora DSQL + Amazon S3
```

El backend será un monolito modular. No se usarán microservicios para el MVP.

## Documentación

- [Requerimientos](docs/requirements.md)
- [Arquitectura](docs/architecture.md)
- [Modelo de datos](docs/data-model.md)
- [API](docs/api.md)
- [Costos AWS](docs/aws-costs.md)
- [Despliegue](docs/deployment.md)
- [Backlog de Linear](docs/linear-backlog.md)
- [Notas de aprendizaje](docs/learning-notes.md)
- [Decisiones](docs/decisions/)

## Linear

Proyecto: https://linear.app/josedev318/project/sistema-de-rentas-inncosa-mvp-9640993a5a16

## Plan visible

1. Confirmación de requerimientos - aprobada.
2. Configuración de Linear - completada.
3. Instalación y verificación de herramientas - pendiente.
4. Arquitectura y modelo de datos - pendiente.
5. Diseño de la API - pendiente.
6. Creación del repositorio - estructura base completada con `MVP-002`.
7. Docker Compose, PostgreSQL y MinIO - pendiente.
8. Fundamentos del backend - pendiente.
9. Fundamentos del frontend con Mantine - pendiente.
10. Autenticación y roles - pendiente.
11. Clientes y máquinas - pendiente.
12. Rentas y disponibilidad - pendiente.
13. Extensiones - pendiente.
14. Pagos y saldos - pendiente.
15. Notas y auditoría - pendiente.
16. Calendarios - pendiente.
17. Fotografías - pendiente.
18. Reportes - pendiente.
19. Pruebas completas - pendiente.
20. Infraestructura con AWS SAM - pendiente.
21. Presupuestos y alertas - pendiente.
22. Despliegue en AWS - pendiente.
23. PWA y funcionamiento sin conexión - pendiente.
24. Seguridad, costos y documentación final - pendiente.
