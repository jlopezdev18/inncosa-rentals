# Decision 0006 - Stack base del backend

## Estado

Aprobada para MVP-004.

## Contexto

El backend sera la fuente principal de reglas de negocio para Inncosa Rentas. Debe funcionar localmente primero y luego ejecutarse en AWS Lambda detras de API Gateway. El MVP requiere una base sencilla, verificable y compatible con Java 21.

## Decision

La base del backend usa:

- Java objetivo `21`.
- Spring Boot `4.1.1`.
- Maven con Maven Wrapper.
- Spring Web MVC para endpoints HTTP.
- Spring Validation para validaciones futuras.
- Spring Security y OAuth2 Resource Server para preparar Cognito/JWT.
- Spring Boot Actuator para salud operacional.
- springdoc-openapi `3.1.1` para OpenAPI y Swagger UI.
- JUnit con pruebas de Spring Boot.

No usamos Lombok al inicio para que constructores, records, inyeccion de dependencias y clases Java sean explicitos durante el aprendizaje.

## Alternativas consideradas

- Spring Boot 3.x: mas conservador y muy usado, pero Spring Boot 4.1.1 ya esta disponible y compatible con Java 21.
- Gradle: potente, pero Maven es mas directo para aprender Java/Spring al comienzo.
- Micronaut o Quarkus: buenas opciones serverless, pero Spring Boot tiene mayor ecosistema y se alinea con el objetivo de aprendizaje.
- HTTP Basic temporal: descartado para no ensenar una autenticacion que luego se eliminara; los endpoints no permitidos quedan bloqueados hasta Cognito/JWT.

## Consecuencias

- Tenemos una API base que compila y pasa pruebas.
- Los endpoints de salud y OpenAPI se pueden verificar localmente.
- La configuracion JWT real queda para `MVP-010`.
- La compatibilidad final con Lambda, AWS Serverless Java Container y Aurora DSQL se verificara en fases posteriores antes del despliegue.
