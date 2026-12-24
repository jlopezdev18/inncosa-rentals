# Inncosa Rentas

Aplicacion PWA para controlar rentas de maquinas y equipos de Ferreteria Inncosa.

## Estado del proyecto

Fase actual: **MVP-015 - Fotografias privadas con MinIO/S3 - implementadas localmente**.

El monorepo incluye frontend Next.js, backend Spring Boot y gestion de maquinas, clientes y rentas.
Las rentas permiten guardar borradores con multiples maquinas y confirmarlos como reservas.
MVP-010 valida solapamientos al confirmar, protege las operaciones concurrentes y agrega API de periodos de mantenimiento.
Los borradores no ocupan fechas. No se han creado recursos de AWS.
Las rentas admiten multiples pagos, anulaciones con razon y auditoria, y extensiones por maquina
con historial, validacion de disponibilidad y recalculo de saldo. Estos flujos se operan desde el detalle de renta.
Los calendarios general e individual muestran rentas, fechas previstas, devoluciones registradas,
extensiones y mantenimiento, con filtros y atrasos calculados usando la fecha de Honduras.
La aplicacion incorpora el logo original de Inncosa, menu lateral rojo y botones gris oscuro.
La PWA tiene manifiesto, iconos y cache de recursos publicos con pagina sin conexion.
Las operaciones y datos de negocio requieren internet; la sincronizacion offline corresponde a MVP-024.
Las maquinas admiten una foto principal reemplazable, y cada maquina de una renta confirmada
admite multiples evidencias de entrega y devolucion. El navegador optimiza las imagenes y sube
directamente al bucket privado; Spring valida y confirma antes de publicar sus metadatos.
Las fotos requieren conexion y no se guardan en el cache offline.

## Alcance aprobado del MVP

El MVP permitira operar el flujo principal de rentas con conexion a internet:

- Autenticacion con Amazon Cognito.
- Roles `SUPERADMIN`, `ADMIN` y `USER`, con permisos por usuario (decisión 0008).
- Gestion de maquinas con codigo automatico.
- Gestion de clientes.
- Rentas con una o varias maquinas.
- Precio manual por maquina rentada.
- Validacion de disponibilidad en backend.
- Extensiones con historial y posible costo adicional.
- Pagos anticipados, parciales y posteriores.
- Calculo de saldos.
- Entregas y devoluciones.
- Notas fechadas por maquina y por renta.
- Calendario individual y calendario general.
- Fotografias privadas con S3 o MinIO en local.
- Auditoria de acciones importantes.
- Reportes basicos en pantalla.
- PWA instalable.
- Notificaciones push.
- Pruebas y documentacion.
- Despliegue serverless en AWS, solo despues de autorizacion explicita.

## Arquitectura objetivo

```text
Next.js PWA
    |
API Gateway HTTP API
    |
Java + Spring Boot en AWS Lambda
    |
Aurora DSQL + Amazon S3
```

El backend sera un monolito modular. No se usaran microservicios para el MVP.

## Comandos locales

Infraestructura local con Docker:

```powershell
copy .env.example .env
docker compose up -d
docker compose ps
```

Verificaciones rapidas:

```powershell
docker compose exec postgres pg_isready -U inncosa -d inncosa_rentals
Invoke-WebRequest http://localhost:9000/minio/health/live
```

Consola de MinIO:

```text
http://localhost:9001
```

Usuario y password locales: los valores de `MINIO_ACCESS_KEY` y `MINIO_SECRET_KEY` en `.env`.

Para apagar los servicios sin borrar datos:

```powershell
docker compose down
```

Para apagar y borrar los volumenes locales de PostgreSQL y MinIO:

```powershell
docker compose down -v
```

Frontend:

```powershell
cd frontend
npm run dev
npm run typecheck
npm run lint
npm run build
```

Backend:

```powershell
cd backend
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Si tu entorno tiene una variable `DEBUG`, Spring Boot puede imprimir logs muy verbosos. Para evitarlo durante pruebas locales:

```powershell
.\mvnw.cmd "-Ddebug=false" test
```

## Documentacion

- [Requerimientos](docs/requirements.md)
- [Arquitectura](docs/architecture.md)
- [Modelo de datos](docs/data-model.md)
- [API](docs/api.md)
- [Costos AWS](docs/aws-costs.md)
- [Despliegue](docs/deployment.md)
- [Desarrollo local](docs/local-development.md)
- [Backlog de Linear](docs/linear-backlog.md)
- [Notas de aprendizaje](docs/learning-notes.md)
- [Verificacion de MVP-009](docs/mvp-009-verification.md)
- [Verificacion de MVP-010](docs/mvp-010-verification.md)
- [Verificacion de MVP-011 y MVP-012](docs/mvp-011-012-verification.md)
- [Verificacion de MVP-014](docs/mvp-014-verification.md)
- [Verificacion de MVP-015](docs/mvp-015-verification.md)
- [Verificacion de MVP-018](docs/mvp-018-verification.md)
- [Decisiones](docs/decisions/)

## Linear

Proyecto: https://linear.app/josedev318/project/sistema-de-rentas-inncosa-mvp-9640993a5a16

## Plan visible

1. Confirmacion de requerimientos - aprobada.
2. Configuracion de Linear - completada.
3. Instalacion y verificacion de herramientas - pendiente.
4. Arquitectura y modelo de datos - en progreso con `MVP-004`.
5. Diseno de la API - pendiente.
6. Creacion del repositorio - estructura base completada con `MVP-002`.
7. Docker Compose, PostgreSQL y MinIO - implementado localmente, pendiente de PR/revision.
8. Fundamentos del backend - base creada con `MVP-004`.
9. Fundamentos del frontend con Mantine - base creada con `MVP-005`.
10. Autenticacion y roles - pendiente.
11. Clientes y maquinas - implementados localmente con MVP-006, MVP-007 y MVP-008.
12. Rentas - implementadas con MVP-009; disponibilidad por fechas implementada con MVP-010.
13. Extensiones - implementadas localmente con MVP-012.
14. Pagos y saldos - implementados localmente con MVP-011.
15. Notas y auditoria - pendiente.
16. Calendarios - implementados localmente con MVP-014.
17. Fotografias - implementadas y verificadas localmente con MVP-015.
18. Reportes - pendiente.
19. Pruebas completas - pendiente.
20. Infraestructura con AWS SAM - pendiente.
21. Presupuestos y alertas - pendiente.
22. Despliegue en AWS - pendiente.
23. PWA instalable y pagina sin conexion - implementadas localmente con MVP-018; offline completo pendiente de MVP-024.
24. Seguridad, costos y documentacion final - pendiente.
