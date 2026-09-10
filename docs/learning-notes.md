# Notas de Aprendizaje

## Fase 1 - Confirmación de requerimientos

### Qué hicimos

- Aprobamos el alcance inicial del MVP.
- Confirmamos decisiones importantes de negocio.
- Identificamos riesgos técnicos y de costo.
- Preparamos requerimientos, modelo conceptual y backlog inicial.

### Qué aprendimos

- Un MVP no significa una versión incompleta, sino una versión enfocada en el flujo de negocio más importante.
- Separar `rentals` de `rental_items` permite rentar varias máquinas en una sola operación y conservar precios históricos por máquina.
- No basta con validar disponibilidad en el frontend; la regla debe vivir en el backend.
- Guardar pagos como registros independientes permite anticipos, pagos parciales, pagos posteriores y auditoría.
- Las fotografías deben vivir en almacenamiento de objetos como S3; la base de datos solo debe guardar metadatos.
- La PWA puede construirse por etapas: primero instalable y con caché básico, luego offline completo.

### Decisiones tomadas

- Código de máquina automático.
- Clientes requieren nombre, identidad, teléfono y dirección.
- Modalidades de renta: diaria, semanal, mensual y fija.
- Extensiones pueden tener costo adicional; costo cero requiere razón.
- Usuarios se crearán manualmente en Cognito para el MVP.
- Notificaciones push entran al alcance del MVP.

### Pendiente para la siguiente fase

- Configurar Linear o preparar formato importable definitivo.
- Crear estructura inicial del repositorio.
- Verificar herramientas locales antes de instalar dependencias.

## Fase 2 - Configuración de Linear

### Qué hicimos

- Creamos el proyecto `Sistema de Rentas Inncosa - MVP` en Linear.
- Creamos 6 milestones para ordenar el trabajo.
- Creamos 24 issues con objetivo, criterios de aceptación, dependencias, prioridad y pasos de verificación.
- Enlazamos dependencias reales entre issues.

### Qué aprendimos

- Linear organiza el trabajo en proyectos, milestones e issues.
- Un milestone representa una etapa verificable del proyecto.
- Un issue representa una tarea concreta con criterios de aceptación.
- Las dependencias evitan avanzar tareas antes de que sus bases estén listas.

### Resultado

Proyecto en Linear:

https://linear.app/josedev318/project/sistema-de-rentas-inncosa-mvp-9640993a5a16

### Pendiente para la siguiente fase

- Verificar herramientas locales instaladas.
- Explicar cada herramienta antes de usarla.
- No instalar dependencias hasta validar versiones, compatibilidad, licencia y documentación oficial.

## MVP-002 - Estructura inicial del monorepo

Estado: completado.

### Qué hicimos

- Creamos carpetas separadas para `frontend`, `backend` e `infrastructure`.
- Agregamos `.env.example` con variables de ejemplo sin secretos reales.
- Agregamos `.gitignore` para evitar subir secretos, dependencias y artefactos generados.
- Creamos documentos base pendientes para API, costos AWS y despliegue.

### Qué aprendimos

- Un monorepo permite mantener frontend, backend, infraestructura y documentación en un solo repositorio.
- `.env.example` documenta variables necesarias sin exponer credenciales.
- `.gitignore` protege el repositorio contra archivos locales, dependencias y salidas de compilación.
- Las carpetas vacías no son útiles para control de versiones; por eso cada área tiene un `README.md` inicial.

### Verificación

- Confirmar que existen `frontend/`, `backend/`, `infrastructure/` y `docs/`.
- Confirmar que existen `.env.example` y `.gitignore`.
- Revisar que no haya secretos reales en los archivos creados.

## MVP-005 - Frontend Next.js base

Estado: completado.

### Objetivo

Crear la base del frontend con Next.js, TypeScript estricto, Mantine y un layout responsive inicial.

### Qué aprenderemos

- Next.js organiza pantallas con App Router dentro de `app/`.
- TypeScript estricto obliga a declarar y validar mejor los tipos.
- Mantine centraliza componentes visuales y tema.
- TanStack Query prepara el consumo de APIs con caché y reintentos controlados.
- CSS Modules permite estilos locales por componente sin Tailwind.

### Decisión técnica

No usaremos `typescript@7.0.2` en esta fase porque `eslint-config-next` depende de `typescript-eslint`, y esa herramienta todavía no soporta TypeScript 7. Se usa `typescript@6.0.3` para mantener lint y typecheck funcionando juntos.

También fijamos `eslint@9.39.5` porque los plugins incluidos por `eslint-config-next@16.3.4` todavía declaran compatibilidad con ESLint 9, no con ESLint 10.

### Archivos importantes

- `frontend/package.json`: dependencias y scripts del frontend.
- `frontend/app/layout.tsx`: layout raíz de Next con Mantine y providers.
- `frontend/app/page.tsx`: primera pantalla responsive del panel operativo.
- `frontend/components/app-providers/app-providers.tsx`: providers globales de Mantine, notificaciones y TanStack Query.
- `frontend/theme/index.ts`: tema provisional centralizado.
- `frontend/tsconfig.json`: TypeScript estricto.
- `frontend/eslint.config.mjs`: configuración de ESLint para Next.
- `frontend/postcss.config.mjs`: soporte PostCSS para Mantine.

### Verificación

- `npm run typecheck`: exitoso.
- `npm run lint`: exitoso.
- `npm run build`: exitoso.
- `Invoke-WebRequest http://localhost:3000`: respondió `200`.

### Pendiente

- El diseño visual definitivo queda pendiente de logo, colores de empresa, tipografía preferida y preferencia de modo claro u oscuro.
