# Verificación de MVP-018 — PWA básica e identidad de Inncosa

Issue: [JOS-22](https://linear.app/josedev318/issue/JOS-22/mvp-018-implementar-pwa-basica).
Fecha: 7 de octubre de 2026, `America/Tegucigalpa`.
Rama: `jolopez181999/jos-22-mvp-018-implementar-pwa-basica`.

## Resultado y alcance

- Manifiesto `/manifest.webmanifest`, iconos de instalación y Apple Touch Icon.
- Registro de `/sw.js` en producción, con alcance `/` y `updateViaCache: none`.
- Caché versionada de siete recursos públicos: página offline, logo, manifiesto y cuatro iconos.
- Página offline autónoma en navegaciones completas; conserva la URL solicitada y permite reintentar.
- Aviso de desconexión en pantallas abiertas, sin persistir ni sincronizar operaciones.
- Instalación mediante evento del navegador; ayuda de Chrome/Edge y Safari de iPhone/iPad.
- Logo original, menú lateral rojo, botones gris oscuro y superficies claras.
- Estados y errores conservan sus colores, etiquetas e iconos.

La copia del logo es idéntica al PNG suministrado; SHA-256 del original y de
`frontend/public/brand/inncosa-logo.png`:

```text
62cf05a0938bf54754af6f8056c688662f557481e805a6dfdf51bb0fb95abe87
```

Los derivados conservan proporciones y degradado, centrados sobre blanco. El icono
maskable limita la imagen a un cuadrado de 56% del tamaño total, dentro del círculo
seguro. Por preferencia del usuario, la interfaz usa el rojo mate `#9D4148`, más
apagado que el tono inicial; no es un código corporativo confirmado. El logo original
conserva su color y degradado. La caché se actualizó a `inncosa-pwa-v2`.

## Comprobaciones automatizadas

Desde `frontend`:

```powershell
npm run typecheck
npm run lint
npm run test:pwa
npm run build
```

Los cuatro comandos finalizaron con salida 0. Las ocho pruebas del worker cubren:

- Precarga limitada a recursos públicos y rechazo de una instalación incompleta.
- Acceso a recursos precargados sin red.
- Navegaciones online sin almacenar páginas operativas.
- Fallback offline en rutas profundas.
- Conservación de errores HTTP 401, 403, 404, 500 y 503.
- Exclusión de API, escrituras, respuestas RSC, recursos privados y otros orígenes.
- Limpieza exclusiva de versiones anteriores de Inncosa y control de clientes.

`git diff --check` no detectó problemas. No hay cambios de backend, esquema ni dependencias npm.

## Verificación en navegador

Edge con Playwright instalado localmente, contra el build de producción en
`http://127.0.0.1:3018`. Resoluciones 1440×1000 y 390×844.

Se verificaron:

- Fondo rojo del menú, texto blanco, selección más oscura y foco de teclado visible.
- Botones principales gris oscuro en panel y formulario de cliente.
- Ayuda accesible de instalación, cierre con Escape y presentación móvil sin desbordamiento horizontal.
- Campos del manifiesto, metadatos, MIME JavaScript y `Cache-Control: no-cache` del worker.
- Registro real, worker activo controlando la página y dimensiones 192/512/512/180 de los iconos.
- Carga del logo original en la cabecera y en la página offline.
- Desconexión de una página abierta y desaparición del aviso al reconectar.
- Navegación real offline al inicio y a una ruta profunda no visitada con parámetros.
- Recuperación online mediante Reintentar.
- Fallo de red de API sin convertirlo en HTML offline; conservación de una respuesta JSON 503 simulada en la frontera HTTP.
- Respuesta 404 online conservada y Cache Storage con únicamente los siete recursos permitidos.
- Cancelación y aceptación de instalación, consumo único del evento y ocultación tras `appinstalled`, mediante eventos simulados.
- Ocultación en modo standalone simulado y ayuda de iPhone mediante agente de usuario simulado.
- Ausencia de errores JavaScript sin capturar.

El script y los resultados locales están en `tmp/mvp018-browser-check.cjs` y
`tmp/mvp018-browser-results.json`. Las capturas se guardaron como
`tmp/mvp018-desktop.png`, `tmp/mvp018-mobile-menu.png`, `tmp/mvp018-ios-help.png`,
`tmp/mvp018-client-form.png` y `tmp/mvp018-offline.png`. Estos artefactos se excluyen de Git.

La API de máquinas respondió HTTP 200 con JSON a través del frontend durante la
preparación de la UI; no se escribieron datos de negocio.

## Pruebas manuales y UI local

La UI de producción se dejó disponible para revisión en `http://127.0.0.1:3018`.
Para volver a iniciarla:

```powershell
cd frontend
npm run build
node node_modules/next/dist/bin/next start --port 3018 --hostname 127.0.0.1
```

1. Abrir la UI online; revisar logo, menú rojo, botones grises y formularios.
2. En DevTools → Application → Manifest, revisar nombres, inicio, alcance e iconos.
3. En Service Workers, esperar a que `/sw.js` esté activado y controle la página.
4. En Cache Storage, comprobar los siete recursos públicos y ausencia de datos de negocio.
5. Activar Offline en DevTools → Network y recargar `/` o una ruta profunda.
6. Debe aparecer Sin conexión con el logo; volver a Online y pulsar Reintentar.
7. En Chrome/Edge, usar Instalar app cuando aparezca, o la opción de instalación del navegador.
8. En Android, probar Chrome y el acceso instalado desde la pantalla de inicio.
9. En iPhone/iPad, abrir una URL HTTPS en Safari y usar Compartir → Agregar a inicio.

## Límites y pendientes

- La instalación real en escritorio, Android e iPhone/iPad queda pendiente de revisión del usuario.
  Los eventos sintéticos y la emulación de iPhone no prueban una instalación nativa ni Safari real.
- HTTPS o localhost son necesarios para el worker. Una IP de red servida por HTTP no permite comprobar PWA en teléfonos.
- La primera visita requiere conexión para instalar el worker y precargar recursos.
- `npm run dev` no registra el worker. Si se reutiliza un origen previamente usado en producción,
  retirar el worker desde DevTools antes de desarrollar.
- El fallback corresponde a navegaciones completas. Las transiciones internas de Next.js mantienen
  el comportamiento habitual de errores; las API no reciben documentos offline.
- No se almacenan datos operativos ni cambios pendientes; offline completo y push corresponden a otros tickets.
- Las actualizaciones del worker esperan el cierre de las pestañas de la versión anterior.
- No se desplegó la aplicación ni se cambió el estado de Linear.
