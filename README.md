# BancoMayaClientes

Servicio de clientes de Banco Maya (Spring Boot 3.5, **Java 17 o superior**, PostgreSQL `banco_maya`).

- **Registro público**: la pantalla "Registrarse" del front crea el cliente y su usuario con rol CLIENTE.
- **Consulta de clientes**: requiere el token JWT que emite **BancoMayaAutenticacion**.

> Copia adaptada de `BancoMayaClientes-main` (esa carpeta y la de Descargas no se modificaron).

## Requisitos

- JDK 17 o superior para compilar y correr (`release 17`).
  - Con un Java menor, `mvn` se detiene con un mensaje claro (maven-enforcer-plugin).
  - Probado con JDK 17.0.11 y 21.0.8.
  - En esta máquina el `java` del PATH es 1.8: usa el de `JAVA_HOME`.
- Maven 3.6.3+ (aquí 3.9.9) o `mvnw`.
- BD `banco_maya` creada con los scripts de `..\`. No necesita scripts nuevos: usa `cliente`, `usuario` y `roles_usuario` tal como están.

## Configuración (`application.yml`)

| Variable de entorno | Default | Uso |
|---|---|---|
| `URL_DB` | `jdbc:postgresql://localhost:5432/banco_maya` | JDBC |
| `DB_USERNAME` | `postgres` | usuario de BD |
| `DB_PASSWORD` | *(obligatoria, sin default)* | contraseña de BD; **no** se guarda en el repo |
| `JWT_SECRET` | la misma clave de desarrollo que BancoMayaAutenticacion | **debe ser igual** en los dos servicios |
| `CORS_ORIGENES` | `http://localhost:4200,http://127.0.0.1:4200` | orígenes del front |
| `PORT` | `8081` | el 8080 es de BancoMayaAutenticacion |

`ddl-auto: validate`: si las entidades no coinciden con las tablas, la app no arranca.

## Ejecutar

```powershell
$env:JAVA_HOME   = 'C:\Program Files\Java\jdk-21.0.8'   # o cualquier JDK 17+
$env:DB_PASSWORD = '<contraseña de postgres>'
mvn package            # compila y corre las 12 pruebas (usan la BD y revierten todo lo que insertan)
& "$env:JAVA_HOME\bin\java" -jar target\BancoMayaClientes-0.0.1-SNAPSHOT.jar
```

Swagger UI: http://localhost:8081/bancoMaya/swagger-ui.html (para los endpoints protegidos usa *Authorize* con el
`access_token` de BancoMayaAutenticacion).

## API (`http://localhost:8081/bancoMaya/api/v1/clientes`)

| Método | Ruta | Quién | Respuesta |
|---|---|---|---|
| POST | `/registro` | **público** | 201 `{ idCliente, idUsuario }` + `Location` · 400 · 409 |
| GET | `/` `?nombre&estatus` | ADMIN, EMPLEADO | 200 `ClienteResponse[]` (vacía `[]` si no hay) |
| GET | `/{id}` | ADMIN, EMPLEADO: cualquiera · CLIENTE: solo el suyo | 200 `ClienteResponse` · 403 · 404 |

**Registro.** Cuerpo `{ datosPersonales, credenciales }`:

- `datosPersonales`: `nombre`, `apellidoPaterno`, `apellidoMaterno` (opcional), `direccion`, `colonia`, `municipio`, `estado`,
  `codigoPostal` (5 dígitos), `telefono` (10 dígitos) y `correoElectronico` (va a `cliente`).
- `credenciales`: `usuario` (`^[A-Za-z0-9._]{4,50}$`), `contrasena` (8 a 72) y `correoElectronico` (va a `usuario`; es el
  que sirve para iniciar sesión).

Qué hace con esos datos:

- Recorta los espacios de los textos, pero no los de la contraseña.
- Crea `cliente` (ACTIVO, sin sucursal ni empleado: se asignan al abrir la primera cuenta) y `usuario` (rol CLIENTE,
  contraseña BCrypt `$2a$`, compatible con pgcrypto y con el login) en **una sola transacción**.
- **409** si el usuario, el correo de inicio de sesión o el correo de cliente ya existen, sin distinguir mayúsculas,
  igual que los índices únicos de la BD.

**Consulta.**

- Header `Authorization: Bearer <access_token>`.
- Se valida la firma HS256 con el secreto compartido, el emisor y el vencimiento.
- Sin token, o con un token inválido o vencido: **401**. Con un rol sin acceso: **403**.
- El filtro `nombre` busca en nombre y apellidos sin distinguir mayúsculas ni acentos ("canche" encuentra "Canché").

**Errores.** Mismo formato que BancoMayaAutenticacion (`code`, `description`, `businessMessage`, `reasonPhrase`, `uri`,
`timeStamp`), más `errores` (campo → mensaje) en los 400 de validación y en los 409. Así el front sabe qué campo
marcar y en qué paso.

```json
{ "code": "409", "reasonPhrase": "El nombre de usuario ya está en uso. Elige otro.",
  "errores": { "credenciales.usuario": "El nombre de usuario ya está en uso. Elige otro." }, "...": "..." }
```

## Pruebas (`ClientesApiTest`, 11 + `contextLoads`)

- **Registro:** crea cliente y usuario; recorta los textos; guarda la contraseña sin recortar y verificable con BCrypt
  y con pgcrypto `crypt()`.
- **Conflictos:** 409 por usuario (`ADMIN` en mayúsculas), por correo de login y por correo de cliente.
- **Validación:** 400 con los errores por campo y 400 con JSON roto.
- **Tokens:** 401 sin token, con Basic, con basura, con otra firma, con otro emisor y con un token vencido.
- **Roles:** 403 para un CLIENTE en la lista, y para un CLIENTE que pide un cliente ajeno.
- **Consulta:** filtros sin acentos, lista vacía `[]`, 404 y 400 por id; Swagger público.

Cada prueba corre en una transacción que se revierte: no deja datos. Sí avanza las secuencias de id; para reajustarlas:

```sql
SELECT setval('cliente_id_cliente_seq', (SELECT max(id_cliente) FROM cliente)),
       setval('usuario_id_usuario_seq', (SELECT max(id_usuario) FROM usuario));
```

## Cambios respecto al proyecto original

- **Base:** MySQL (root/root, tablas `clientes`/`datospersonales`/`domicilio` y procedimiento `AddClient` que no venía
  en el proyecto) → PostgreSQL `banco_maya` con las tablas reales.
- **Versión:** Spring Boot 2.7.6 / Java 11 → 3.5.16 / Java 17+. Antes no compilaba con JDK 21 por Lombok 1.18.24;
  ahora no usa Lombok.
- **Swagger:** springfox → springdoc. Además, el Swagger original apuntaba al paquete `com.efectivale…` de otro proyecto
  y no mostraba nada.
- **Registro:** antes solo daba de alta el cliente, sin usuario ni contraseña, y exigía token. Ahora es público y crea
  cliente + usuario en una transacción.
- **Seguridad:**
  - Ya no imprime en consola el secreto JWT, el token ni los datos personales.
  - Antes cualquier token listaba a todos los clientes; ahora se revisa el rol.
  - Hay CORS real. El `@CrossOrigin` en la clase main no tenía efecto, y el interceptor rechazaba el preflight.
- **Errores:**
  - Un id inexistente ya no da NullPointerException (500): da 404. Un id que no es número da 400.
  - La lista vacía es `[]`, ya no `{"mensaje": ...}`.
  - El manejador de errores, que nunca se activaba y habría devuelto el stack trace, se reemplazó.
- **Arranque:** se quitaron `spring-boot-starter-data-jdbc` (impedía arrancar sin conexión), `data-jpa` duplicado,
  `hibernate-core` forzado, `gson` y la configuración duplicada en `application.properties`.
- **Pruebas:** Mockito corre como agente de Java, sin el aviso de los JDK nuevos.
