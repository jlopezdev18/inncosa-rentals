# Notas de Aprendizaje

## Fase 1 - Confirmacion de requerimientos

### Que hicimos

- Aprobamos el alcance inicial del MVP.
- Confirmamos decisiones importantes de negocio.
- Identificamos riesgos tecnicos y de costo.
- Preparamos requerimientos, modelo conceptual y backlog inicial.

### Que aprendimos

- Un MVP no significa una version incompleta, sino una version enfocada en el flujo de negocio mas importante.
- Separar `rentals` de `rental_items` permite rentar varias maquinas en una sola operacion y conservar precios historicos por maquina.
- No basta con validar disponibilidad en el frontend; la regla debe vivir en el backend.
- Guardar pagos como registros independientes permite anticipos, pagos parciales, pagos posteriores y auditoria.
- Las fotografias deben vivir en almacenamiento de objetos como S3; la base de datos solo debe guardar metadatos.
- La PWA puede construirse por etapas: primero instalable y con cache basico, luego offline completo.

### Decisiones tomadas

- Codigo de maquina automatico.
- Clientes requieren nombre, identidad, telefono y direccion.
- Modalidades de renta: diaria, semanal, mensual y fija.
- Extensiones pueden tener costo adicional; costo cero requiere razon.
- Usuarios se crearan manualmente en Cognito para el MVP.
- Notificaciones push entran al alcance del MVP.

## Fase 2 - Configuracion de Linear

### Que hicimos

- Creamos el proyecto `Sistema de Rentas Inncosa - MVP` en Linear.
- Creamos 6 milestones para ordenar el trabajo.
- Creamos 24 issues con objetivo, criterios de aceptacion, dependencias, prioridad y pasos de verificacion.
- Enlazamos dependencias reales entre issues.

### Que aprendimos

- Linear organiza el trabajo en proyectos, milestones e issues.
- Un milestone representa una etapa verificable del proyecto.
- Un issue representa una tarea concreta con criterios de aceptacion.
- Las dependencias evitan avanzar tareas antes de que sus bases esten listas.

### Resultado

Proyecto en Linear:

https://linear.app/josedev318/project/sistema-de-rentas-inncosa-mvp-9640993a5a16

## MVP-002 - Estructura inicial del monorepo

Estado: completado.

### Que hicimos

- Creamos carpetas separadas para `frontend`, `backend` e `infrastructure`.
- Agregamos `.env.example` con variables de ejemplo sin secretos reales.
- Agregamos `.gitignore` para evitar subir secretos, dependencias y artefactos generados.
- Creamos documentos base pendientes para API, costos AWS y despliegue.

### Que aprendimos

- Un monorepo permite mantener frontend, backend, infraestructura y documentacion en un solo repositorio.
- `.env.example` documenta variables necesarias sin exponer credenciales.
- `.gitignore` protege el repositorio contra archivos locales, dependencias y salidas de compilacion.
- Las carpetas vacias no son utiles para control de versiones; por eso cada area tiene un `README.md` inicial.

### Verificacion

- Confirmar que existen `frontend/`, `backend/`, `infrastructure/` y `docs/`.
- Confirmar que existen `.env.example` y `.gitignore`.
- Revisar que no haya secretos reales en los archivos creados.

## MVP-005 - Frontend Next.js base

Estado: completado.

### Objetivo

Crear la base del frontend con Next.js, TypeScript estricto, Mantine y un layout responsive inicial.

### Que aprendimos

- Next.js organiza pantallas con App Router dentro de `app/`.
- TypeScript estricto obliga a declarar y validar mejor los tipos.
- Mantine centraliza componentes visuales y tema.
- TanStack Query prepara el consumo de APIs con cache y reintentos controlados.
- CSS Modules permite estilos locales por componente sin Tailwind.

### Decision tecnica

No usamos `typescript@7.0.2` en esta fase porque `eslint-config-next` depende de `typescript-eslint`, y esa herramienta todavia no soporta TypeScript 7. Se usa `typescript@6.0.3` para mantener lint y typecheck funcionando juntos.

Tambien fijamos `eslint@9.39.5` porque los plugins incluidos por `eslint-config-next@16.3.4` todavia declaran compatibilidad con ESLint 9, no con ESLint 10.

### Verificacion

- `npm run typecheck`: exitoso.
- `npm run lint`: exitoso.
- `npm run build`: exitoso.
- `Invoke-WebRequest http://localhost:3000`: respondio `200`.

## MVP-004 - Backend Spring Boot base

Estado: implementado localmente, pendiente de PR/revision.

### Objetivo

Crear una base minima del backend con Java, Spring Boot, Maven, perfiles, seguridad inicial, OpenAPI y una prueba automatizada.

### Que aprendimos

- Spring Boot permite arrancar una API Java con convenciones y auto-configuracion.
- Maven gestiona dependencias, compilacion, pruebas y empaquetado del backend.
- Maven Wrapper evita depender de una instalacion global de Maven.
- Los perfiles (`local`, `test`, `aws`) permiten cambiar configuracion segun el entorno sin cambiar codigo.
- Actuator expone endpoints de salud utiles para monitoreo.
- OpenAPI documenta la API de forma estandar y navegable con Swagger UI.
- Spring Security debe estar presente desde el inicio, aunque Cognito/JWT se configure despues.

### Decisiones tecnicas

- Usamos Spring Boot `4.1.1`, Java objetivo `21` y Maven Wrapper.
- La maquina local tiene Java 23, pero el compilador genera bytecode `release 21`.
- No agregamos base de datos todavia porque `MVP-003` cubrira Docker Compose, PostgreSQL y MinIO.
- No agregamos Lombok para mantener visible el codigo Java inicial.
- Dejamos publicos solo health checks y documentacion local; el resto queda bloqueado hasta Cognito/JWT.

### Verificacion

- `.\mvnw.cmd test`: exitoso, 2 pruebas ejecutadas, 0 fallos.
- `.\mvnw.cmd "-Ddebug=false" package`: exitoso, genero el JAR del backend.
- `GET http://localhost:8080/api/v1/health`: respondio `200` con estado `UP`.
- `GET http://localhost:8080/actuator/health`: respondio `200`.
- `GET http://localhost:8080/v3/api-docs`: respondio `200`.

### Nota operativa

En esta maquina existe una variable de entorno `DEBUG=WARN`. Spring Boot la interpreta como modo debug y por eso imprime logs muy verbosos. Para pruebas locales se puede usar `-Ddebug=false`; en AWS no configuraremos esa variable.

## MVP-003 - Docker Compose local

Estado: implementado localmente, pendiente de PR/revision.

### Objetivo

Levantar PostgreSQL y MinIO con Docker Compose para que el desarrollo local tenga servicios reales sin depender de AWS.

### Que hicimos

- Agregamos `docker-compose.yml` en la raiz del repositorio.
- Configuramos PostgreSQL con base de datos, usuario, password, puerto y volumen persistente.
- Configuramos MinIO con API S3 local, consola web, volumen persistente y bucket inicial.
- Documentamos comandos de arranque, verificacion y apagado.
- Ampliamos `.env.example` con puertos y URL de consola de MinIO.

### Que aprendimos

- Docker Compose describe varios servicios locales en un solo archivo.
- Los volumenes (`postgres-data` y `minio-data`) conservan datos aunque se apaguen los contenedores.
- Los health checks ayudan a saber si un servicio esta listo para recibir conexiones.
- MinIO usa API compatible con S3, por eso sirve para desarrollar fotografias localmente antes de crear buckets reales en AWS.
- `.env.example` documenta valores esperados, pero las credenciales reales o personales deben vivir en `.env`.

### Verificacion

- `docker compose config`: valida correctamente la configuracion final de Compose.
- `docker compose up -d`: levanta PostgreSQL, MinIO y crea el bucket local.
- `docker compose exec postgres pg_isready -U inncosa -d inncosa_rentals`: confirma que PostgreSQL acepta conexiones.
- `Invoke-WebRequest http://localhost:9000/minio/health/live`: confirma que MinIO responde.

### Nota operativa

En esta maquina el puerto `5432` ya estaba ocupado, asi que PostgreSQL se publica en `localhost:5433` y mantiene `5432` solo dentro del contenedor.

## MVP-006 - Maquinas en backend

Estado: implementado localmente, pendiente de PR/revision.

### Objetivo

Crear la primera API de negocio del backend para registrar, consultar, editar, cambiar estado e inactivar maquinas.

### Que hicimos

- Agregamos persistencia con Spring Data JPA, PostgreSQL, Flyway y Testcontainers.
- Creamos la tabla `equipment` y la secuencia `equipment_code_seq`.
- Implementamos codigos automaticos con formato `EQ-0001`.
- Agregamos endpoints REST bajo `/api/v1/equipment`.
- Dejamos la API de maquinas abierta solo en perfiles `local` y `test`.
- Implementamos borrado logico: `DELETE` marca `INACTIVE`.
- Validamos longitudes en los DTOs antes de persistir: 120 caracteres para nombre, marca y modelo; 500 para la clave de fotografia.

### Que aprendimos

- Flyway versiona cambios de base de datos con archivos de migracion.
- JPA permite mapear una clase Java a una tabla, pero la estructura real de la base queda controlada por migraciones.
- Testcontainers levanta PostgreSQL real para pruebas de integracion, evitando depender de una base instalada manualmente.
- Un borrado logico protege historial futuro de rentas, notas y fotografias.
- Las reglas que dependen del tiempo, como validar el anio, son mas faciles de probar usando `Clock`.
- Los limites de texto deben validarse en la API, ademas de definirse en PostgreSQL, para responder `400` con un mensaje claro.

### Verificacion

- `.\mvnw.cmd "-Ddebug=false" test`: ejecuta pruebas unitarias e integracion.
- Verificacion de cierre de MVP-006 (2026-10-02): 25 pruebas aprobadas, sin fallos ni errores, con PostgreSQL real mediante Testcontainers.
- Las pruebas cubren rechazo de textos demasiado largos en creacion y edicion, aceptacion de longitudes maximas, conservacion de datos ante ediciones invalidas y lectura del registro despues de inactivar.
