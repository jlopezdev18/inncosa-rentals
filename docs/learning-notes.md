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
