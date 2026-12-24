# Decisión 0007 - Autenticación propia con celular y contraseña

## Estado

Aprobada. Reemplaza la decisión 0003 (usuarios manuales en Cognito).

## Contexto

Los usuarios de Inncosa entran desde el celular y se identifican por su número. El administrador
necesita crear y desactivar usuarios desde la propia app, sin entrar a la consola de AWS. El costo
objetivo es USD 0 y la app debe funcionar en desarrollo local sin una cuenta de AWS.

## Decisión

- Spring Boot gestiona los usuarios en PostgreSQL (tabla `users`), con roles `ADMIN` y `EMPLOYEE`
  (reemplazados por `SUPERADMIN` / `ADMIN` / `USER` con permisos en la decisión 0008).
- Se inicia sesión con celular hondureño (8 dígitos) y contraseña. Las contraseñas se guardan con BCrypt.
- La sesión es un token aleatorio en una cookie `HttpOnly`, `SameSite=Lax`, `Secure` fuera de local,
  válida 30 días. En la base solo se guarda su hash SHA-256 (`user_sessions`), así que cerrar sesión,
  desactivar un usuario o cambiar la contraseña cierran las sesiones al instante.
- Tras 5 contraseñas incorrectas la cuenta se bloquea 15 minutos.
- El administrador crea usuarios desde `/users`. La app genera una contraseña temporal que se muestra
  una sola vez; el usuario debe cambiarla al entrar. Mientras no la cambie, la API solo le permite
  `/auth/me`, `/auth/password` y `/auth/logout`.
- Si un empleado olvida su contraseña, el administrador le genera una temporal nueva.
- Quien tenga correo registrado (obligatorio para administradores) puede pedir un enlace de recuperación
  en `/forgot-password`. El correo se envía por SMTP de Gmail con una contraseña de aplicación (gratis).
  El enlace vence en 30 minutos, se usa una vez y cierra todas las sesiones.
- `EMPLOYEE` no puede gestionar usuarios ni anular pagos. Todo lo demás lo puede hacer.
- El primer administrador se crea al arrancar si la tabla `users` está vacía, con
  `app.auth.bootstrap-admin.*`.

## Consecuencias

- No depende de Cognito ni de credenciales IAM, y funciona igual en local y en AWS.
- La aplicación es responsable de guardar las contraseñas, limitar intentos y emitir los enlaces de recuperación.
- Gmail limita los envíos diarios; para cinco usuarios sobra. Si se cambia de proveedor solo cambian
  las variables `SPRING_MAIL_*`.
- El bloqueo por intentos permite que alguien que conozca un celular lo bloquee 15 minutos; el
  administrador puede desbloquearlo generando una contraseña temporal.
- La dependencia OAuth2 Resource Server queda sin uso.
