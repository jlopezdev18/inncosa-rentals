# Backend

API principal de Inncosa Rentas.

## Stack base

- Java 21 como version objetivo de compilacion.
- Spring Boot 4.1.1.
- Maven Wrapper 3.3.4.
- Spring Web MVC.
- Spring Validation.
- Spring Security.
- OAuth2 Resource Server, listo para configurar JWT con Cognito en una fase posterior.
- Spring Boot Actuator para salud operacional.
- springdoc-openapi para OpenAPI/Swagger.
- JUnit para pruebas.

No usamos Lombok al inicio para aprender claramente constructores, records, dependencias e inyeccion de beans en Java.

## Requisito local

La maquina tiene Java 23 instalado. El proyecto compila con `release 21`, por lo que genera bytecode compatible con Java 21. En la fase de herramientas dejaremos recomendado instalar o configurar JDK 21 para alinear desarrollo, CI y Lambda.

## Modulos previstos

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
- `shared`

Cada modulo usara una estructura sencilla cuando lo implementemos:

```text
controller
service
domain
repository
dto
mapper
```

## Perfiles

- `local`: desarrollo local.
- `test`: pruebas automatizadas.
- `aws`: despliegue en AWS.

## Endpoints actuales

- `GET /api/v1/health`: salud propia de la API.
- `POST /api/v1/clients`: crea un cliente.
- `GET /api/v1/clients?search=...`: lista y busca clientes.
- `GET /api/v1/clients/{id}`: obtiene un cliente.
- `PUT /api/v1/clients/{id}`: edita un cliente.
- `POST /api/v1/equipment`: crea una maquina.
- `GET /api/v1/equipment`: lista maquinas.
- `GET /api/v1/equipment/{id}`: obtiene una maquina.
- `PUT /api/v1/equipment/{id}`: edita una maquina.
- `PATCH /api/v1/equipment/{id}/status`: cambia estado.
- `DELETE /api/v1/equipment/{id}`: marca `INACTIVE`.
- `GET/POST /api/v1/equipment/{id}/maintenance-periods`: consulta o crea periodos de mantenimiento.
- `PUT/DELETE /api/v1/equipment/{id}/maintenance-periods/{periodId}`: edita o cancela conservando historial.
- `GET/POST /api/v1/rentals`: lista rentas o crea borradores.
- `GET/PUT /api/v1/rentals/{id}`: consulta rentas o edita borradores.
- `POST /api/v1/rentals/{id}/confirm`: reserva todas las maquinas o devuelve `409` con conflictos.
- `GET/POST /api/v1/rentals/{id}/payments`: consulta historial o registra un pago idempotente.
- `GET /api/v1/rentals/{id}/payments/{paymentId}`: consulta un pago.
- `POST /api/v1/rentals/{id}/payments/{paymentId}/void`: anula con razon y auditoria.
- `GET/POST /api/v1/rentals/{id}/items/{itemId}/extensions`: consulta historial o extiende con validacion de disponibilidad.
- `GET /api/v1/rentals/{id}/items/{itemId}/extensions/{extensionId}`: consulta una extension.
- `GET /actuator/health`: salud de Spring Boot Actuator.
- `GET /v3/api-docs`: especificacion OpenAPI.
- `GET /swagger-ui.html`: interfaz Swagger UI.

## Comandos

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Si hay una variable de entorno `DEBUG` en Windows, puede activar logs muy verbosos de Spring Boot. Para pruebas locales se puede forzar:

```powershell
.\mvnw.cmd "-Ddebug=false" test
```

## Seguridad actual

Solo se permiten publicamente health checks y documentacion local de API. Las APIs de maquinas, mantenimiento, clientes y rentas tambien quedan habilitadas en perfiles `local` y `test` para desarrollo. En `aws`, los endpoints de negocio quedan bloqueados hasta la fase de Cognito/JWT.
