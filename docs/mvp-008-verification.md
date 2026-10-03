# Verificacion de MVP-008

Issue: [JOS-12 - Implementar clientes](https://linear.app/josedev318/issue/JOS-12/mvp-008-implementar-clientes).

## Verificacion automatica

Desde `backend`:

```powershell
.\mvnw.cmd "-Ddebug=false" test
```

Las pruebas de clientes usan PostgreSQL real con Testcontainers y las migraciones Flyway.
Cubren creacion, lectura, edicion, persistencia, campos obligatorios, longitudes maximas,
direccion y RTN opcionales, formato de correo, limpieza de campos opcionales, busqueda, caracteres
literales de SQL, clientes inexistentes y bloqueo de la API cuando se deshabilita acceso publico.

Desde `frontend`:

```powershell
npm run typecheck
npm run lint
npm run build
```

Estas verificaciones comprueban tipos, reglas y compilacion. La UI requiere la revision manual siguiente.

Resultados de esta implementacion:

- Backend: 46 pruebas aprobadas, incluidas 21 de clientes; sin fallos ni pruebas omitidas.
- Frontend: TypeScript, ESLint y build de produccion aprobados.
- Migraciones de clientes: `V2__create_clients.sql` y `V3__make_client_address_optional.sql`.
  V3 permite direcciones vacias conservando los registros existentes.
- Los nuevos tests cierran su contexto Spring al terminar para evitar reutilizar conexiones de contenedores detenidos en otras pruebas.
- UI: pendiente de testeo manual por el usuario.

## Testeo manual de UI (a cargo del usuario)

Levantar PostgreSQL con las instrucciones de [desarrollo local](local-development.md).
Iniciar backend y frontend en terminales separadas:

```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local" "-Ddebug=false"
```

```powershell
cd frontend
npm run dev
```

Abrir `http://localhost:3000/clients`.

- [ ] Entrar desde Clientes en el menu; comprobar listado vacio si no hay clientes.
- [ ] Intentar guardar vacio y con espacios: nombre, identidad y telefono deben ser obligatorios.
- [ ] Crear cliente sin direccion, RTN, correo ni notas; comprobar notificacion y presencia en listado.
- [ ] Crear otro con RTN, correo y notas; conservar ceros iniciales en identidad y RTN.
- [ ] Editar los datos, guardar y volver a abrir: comprobar persistencia.
- [ ] Borrar direccion, RTN, correo y notas al editar; comprobar que quedan vacios.
- [ ] Buscar por nombre (mayusculas y minusculas), identidad, telefono y RTN.
- [ ] Probar busqueda sin resultados y limpiar busqueda.
- [ ] Introducir correo invalido; corregir y guardar.
- [ ] Cancelar una edicion; comprobar que no se guarda.
- [ ] Detener el backend, intentar cargar/guardar y comprobar mensaje de error sin perder datos del formulario; reiniciarlo y reintentar.
- [ ] Abrir `/clients/00000000-0000-0000-0000-000000000000/edit`: comprobar cliente no encontrado.
- [ ] Revisar formulario y tarjetas en movil, tabla en escritorio y navegacion con teclado.
- [ ] Comprobar que el modulo de maquinas sigue disponible desde el menu.

Pendiente: completar esta lista manual antes de dar por verificada la UI.
