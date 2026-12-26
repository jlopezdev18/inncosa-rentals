# 0009 — Notificaciones push con Web Push estándar (VAPID)

Fecha: 2026-12-24. Implementa la decisión 0004.

## Contexto

La decisión 0004 metió las notificaciones push en el MVP. Tenían que costar $0, funcionar en local sin
AWS y respetar que la PWA usa APIs estándar del navegador, sin Serwist ni `next-pwa`. Se compararon
tres opciones: Web Push estándar desde Spring, Firebase Cloud Messaging y OneSignal.

## Decisión

- **Web Push estándar (RFC 8030) firmado con VAPID (RFC 8292)**, enviado directamente desde Spring Boot a
  los servicios de push de cada navegador (Google, Mozilla, Apple, Microsoft). Sin cuentas externas ni SDK.
- El cifrado del mensaje (RFC 8291, `aes128gcm`) y la firma VAPID están hechos con la JDK, sin dependencias
  nuevas (`notifications/push`). Un test comprueba el vector oficial del apéndice A del RFC 8291.
- Las llaves VAPID salen de `PUSH_VAPID_PUBLIC_KEY` y `PUSH_VAPID_PRIVATE_KEY`. Sin ellas, push queda
  apagado y la app lo indica. Cambiarlas invalida todas las suscripciones, así que se generan una vez por
  entorno.
- Cada navegador que acepta se guarda en `push_subscriptions` ligado al usuario. La API nunca devuelve
  el endpoint ni las llaves, solo acepta endpoints `https` de los servicios conocidos
  (`app.push.allowed-hosts`) y cada usuario solo puede borrar los suyos. El backend borra la suscripción
  cuando el servicio de push responde `404`/`410`.
- Eventos:
  - **Devolución hoy** y **devolución mañana**: máquinas de una renta confirmada, sin devolución registrada,
    cuya fecha de devolución es hoy o mañana.
  - **Devolución vencida**: la fecha pasó (hasta 3 días atrás, `app.push.overdue-lookback`) y no hay
    devolución ni extensión.
  - **Renta extendida**: al registrar una extensión. No le llega a quien la registró.
- Los recordatorios los envía un job cada hora de 7:00 a 20:00 en `app.time-zone` (`PUSH_REMINDERS_CRON`).
  `rental_reminders_sent` asegura que cada aviso salga una sola vez por máquina y fecha, aunque el job corra
  cada hora o en varios servidores. Una extensión cambia la fecha y genera avisos nuevos.
- Un aviso agrupa las máquinas de una renta y lleva a `/rentals/{id}`.
- Destinatarios: usuarios activos que pueden abrir rentas (`RENTALS_VIEW`, `RENTALS_CREATE`, `RENTALS_EDIT`
  o `PAYMENTS_REGISTER`). `SUPERADMIN` y `ADMIN` los tienen siempre.
- Las notificaciones se activan por dispositivo en **Notificaciones** (menú de la cuenta), que también envía
  una de prueba. Al cerrar sesión se desactivan en ese dispositivo. Si otra persona inicia sesión en un
  navegador que tenía activadas las de otro usuario, se desactivan.

## Consecuencias

- **iPhone y iPad**: solo desde iOS 16.4 y con la app agregada a la pantalla de inicio. Desde Safari sin
  instalar no hay notificaciones; la pantalla lo explica.
- Se necesita HTTPS (`localhost` cuenta como seguro para probar en local).
- Los servicios de push no ven el contenido, porque va cifrado de extremo a extremo. Aun así, el nombre del
  cliente se ve en la pantalla de bloqueo del teléfono.
- Push es "mejor esfuerzo": si el servicio de push falla al enviar, ese aviso se pierde y no se reintenta.
- Mientras no exista el flujo de entrega y devolución, las rentas confirmadas quedan en `RESERVED`. Por eso
  "devolución vencida" se avisa una vez y pide confirmar si la máquina volvió o registrar una extensión.
- En AWS Lambda (fase de despliegue) el job programado no corre solo dentro del proceso; habrá que
  dispararlo con EventBridge o mantener una instancia con el scheduler activo.
