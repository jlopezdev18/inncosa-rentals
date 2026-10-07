# Decisión 0002 — Biblioteca de calendarios

Fecha: 7 de octubre de 2026. Issue: MVP-014 / JOS-18.

## Comparación

| Criterio | FullCalendar Standard | React Big Calendar |
| --- | --- | --- |
| Licencia | MIT; uso comercial gratuito en plugins Standard | MIT |
| Vistas necesarias | Mes y lista semanal | Mes y agenda |
| React | Integración oficial compatible con React 17–19 | Compatible con React 16.14–19 |
| TypeScript | Tipos incluidos | Tipos disponibles por separado en DefinitelyTyped |
| Fechas | Eventos de día completo con fechas ISO y final exclusivo | Localizadores, incluido Day.js ya presente en el proyecto |
| Integración elegida | Paquete React 7.1.1 con plugins daygrid/list y tema classic | Alternativa viable |

## Decisión

Usar `@fullcalendar/react` **7.1.1**, fijado en package.json y lockfile, con
`temporal-polyfill` **1.0.1**, requerido por esta versión. Importar los plugins
Standard desde el mismo paquete; no usar Scheduler ni plugins Premium.

La elección se basa en sus tipos incluidos, integración oficial con React/Next.js y
vistas necesarias. React Big Calendar también cumple el criterio de gratuidad;
su localizador Day.js es una ventaja de integración, pero no es necesario para
eventos exclusivamente de día completo.

Las fechas operativas se mantienen como `YYYY-MM-DD`. La API usa finales inclusivos;
el adaptador visual suma un día para FullCalendar. UTC se usa únicamente para
aritmética y representación de fechas civiles, evitando desplazamientos por la
zona del dispositivo. Hoy y los atrasos se calculan en `America/Tegucigalpa`.

## Fuentes

- [FullCalendar React y TypeScript](https://fullcalendar.io/docs/react).
- [Licencias Standard y Premium](https://fullcalendar.io/license).
- [Final exclusivo de eventos](https://fullcalendar.io/docs/event-object).
- [React Big Calendar, licencia y localizadores](https://github.com/bigcalendar/react-big-calendar).
- [Tipos de React Big Calendar](https://github.com/DefinitelyTyped/DefinitelyTyped/tree/master/types/react-big-calendar).

## Consecuencias

El calendario consulta eventos derivados de datos existentes, sin persistencia
duplicada. El usuario selecciona eventos para consultar detalles y acceder a la renta.
Las operaciones siguen en sus formularios; no se habilita arrastre ni edición de eventos.
