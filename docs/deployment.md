# Despliegue

Documento reservado para el proceso de despliegue.

Estado: pendiente para las fases 20, 21 y 22.

Restricciones:

- No se desplegará sin autorización explícita.
- No se crearán recursos AWS antes de estimar costos.
- La región objetivo inicial será `us-east-1`.


## Autenticación y correo

Variables del backend fuera de local:

| Variable | Valor |
| --- | --- |
| `APP_PUBLIC_URL` | URL pública del frontend, para el enlace de recuperación. Ej. `https://rentas.inncosa.hn`. |
| `BOOTSTRAP_ADMIN_NAME`, `BOOTSTRAP_ADMIN_PHONE`, `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD` | Primer administrador. Solo se usan mientras no hay usuarios; la contraseña se cambia al entrar. |
| `SPRING_MAIL_HOST` | `smtp.gmail.com` |
| `SPRING_MAIL_USERNAME` | Cuenta de Gmail que envía los correos. |
| `SPRING_MAIL_PASSWORD` | Contraseña de aplicación de esa cuenta (no la contraseña normal). |
| `MAIL_FROM` | Opcional. Remitente; por defecto la cuenta de Gmail. |

Para la contraseña de aplicación de Gmail: activar la verificación en dos pasos en la cuenta y
crear una en <https://myaccount.google.com/apppasswords>. Guárdala como secreto, nunca en Git.

La cookie de sesión es `Secure` por defecto, así que el frontend debe servirse por HTTPS.
