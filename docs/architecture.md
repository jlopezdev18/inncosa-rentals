# Arquitectura - Inncosa Rentas

## Objetivo arquitectónico

Construir una PWA cliente-servidor de tres capas, serverless en AWS, con backend Spring Boot como fuente principal de reglas del negocio.

## Vista general

```text
Frontend Next.js PWA
    ↓ HTTPS
Amazon API Gateway HTTP API
    ↓
Spring Boot en AWS Lambda
    ↓
Aurora DSQL

Spring Boot
    ↓ URLs prefirmadas
Amazon S3
```

## Decisiones iniciales

- Se usará monolito modular en backend.
- No se usarán microservicios en el MVP.
- No se usarán Server Actions ni Route Handlers de Next.js para reglas del negocio.
- PostgreSQL será la base local de desarrollo.
- Aurora DSQL será la base objetivo en AWS, sujeto a verificación de compatibilidad.
- S3 almacenará fotografías; la base de datos solo guardará metadatos.
- Cognito será el proveedor de identidad.

## Frontend

Tecnologías aprobadas:

- Next.js.
- TypeScript.
- App Router.
- Mantine UI.
- Mantine Form.
- Mantine Dates.
- Mantine Notifications.
- Mantine Dropzone.
- Tabler Icons.
- TanStack Query.
- CSS Modules.

Restricciones:

- No Tailwind CSS.
- No Shadcn.
- No Material UI.
- No Serwist.
- No `next-pwa`.

## Backend

Tecnologías objetivo:

- Java 21.
- Spring Boot estable compatible con Java 21.
- Maven.
- Spring Web.
- Spring Validation.
- Spring Security.
- OAuth2 Resource Server.
- OpenAPI/Swagger.
- JUnit 5.
- Mockito.
- Testcontainers.

Módulos del monolito:

- `auth`
- `users`
- `clients`
- `equipment`
- `rentals`
- `payments`
- `returns`
- `photos`
- `calendar`
- `reports`
- `audit`

Estructura por módulo:

```text
controller
service
domain
repository
dto
mapper
```

## AWS

Servicios objetivo:

- Amazon Cognito.
- API Gateway HTTP API.
- AWS Lambda.
- Aurora DSQL.
- Amazon S3.
- CloudFront.
- S3 para frontend estático.
- CloudWatch Logs.
- IAM.
- AWS Budgets.
- AWS SAM.

Restricciones de costo:

- No NAT Gateway.
- No EC2 permanente.
- No RDS provisionado tradicional.
- No Load Balancer.
- No Provisioned Concurrency sin autorización.
- No recursos Multi-Region.
- Retención corta para logs.
- Ciclo de vida en S3.

## Riesgos técnicos por validar

- Compatibilidad actual de Aurora DSQL con JDBC, Hibernate, migraciones y transacciones.
- Opción oficial más conveniente para Spring Boot en Lambda.
- Cold starts en Java 21.
- Costos reales de Aurora DSQL, API Gateway, Lambda, CloudWatch, S3, CloudFront y Cognito.
- Limitaciones de push notifications y offline en iPhone.

