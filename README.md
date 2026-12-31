# Sistema de Gestión de Consorcio - API REST

## Descripción del Proyecto
Este proyecto es un backend profesional (API REST) para la administración de consorcios (Multi-tenant). Permite gestionar consorcios, usuarios, unidades funcionales, amenities, reservas, infracciones y pagos pendientes. Fue diseñado con un enfoque fuerte en **buenas prácticas**, **Clean Architecture (Capas)**, **Multi-tenancy** y modelado de dominio real.

## Stack Tecnológico
- **Java 17**
- **Spring Boot 3.2.x**
- **Spring Web** (API REST)
- **Spring Data JPA** (Persistencia)
- **Spring Security + JWT** (Autenticación y Autorización basada en Roles)
- **MySQL** (Base de datos relacional)
- **Hibernate / Bean Validation** (Validaciones de datos)
- **Swagger / OpenAPI** (Documentación de API)
- **JUnit 5 & Mockito** (Pruebas unitarias)
- **Maven** (Gestión de dependencias)

## Arquitectura y Diseño
El proyecto sigue una arquitectura en capas clásica y limpia, con clara separación de responsabilidades para favorecer el mantenimiento y el testeo:

- **Controllers:** Manejan solicitudes HTTP, validan el payload y devuelven respuestas HTTP unificadas (`ApiResponseDTO`, `ErrorResponseDTO`). **No contienen lógica de negocio**.
- **Services:** Contienen el núcleo de la aplicación, aplican reglas de negocio y validaciones lógicas. Todo se hace de forma segura aislando datos por Consorcio.
- **Repositories:** Interfaces de Spring Data para abstracción sobre el motor de BD.
- **Entities:** Clases JPA que representan el modelo de dominio puro. **Nunca se exponen fuera del servicio**.
- **DTOs:** Objetos de transferencia de datos.
- **Mappers:** Convierten entre Entidades y DTOs.
- **Exceptions:** Clases de error de negocio centralizadas en un `@ControllerAdvice`.

## Modelo de Dominio Resumido
1. **Consorcio:** Entidad raíz del sistema multi-tenant.
2. **Usuario:** Administrador, Encargado, Propietario o Inquilino. Relacionado Muchos-a-Muchos con Consorcios.
3. **UnidadFuncional:** Departamentos/casas. Tienen un Propietario asignado y opcionalmente un Inquilino.
4. **Amenity:** Espacios comunes (SUM, Pileta).
5. **ReservaAmenity:** Relaciona Unidad, Amenity y el Usuario que reserva. Verifica superposiciones de horario.
6. **Infraccion:** Multas aplicadas a una Unidad.
7. **Proveedor y Gasto:** Lo que paga el consorcio, por rubro y período, con comprobante adjunto. La liquidación reparte los gastos del mes por coeficiente y separa ordinarias, extraordinarias y fondo de reserva, y qué parte le toca al propietario y cuál al inquilino.
8. **PagoPendiente:** Deudas (expensas u otros) de una Unidad, con su saldo e interés. Gestiona estados de PENDIENTE, PAGADO y VENCIDO.
9. **Cobro e Imputación:** Dinero recibido de una Unidad, con recibo numerado por consorcio. Cancela primero la deuda más vieja y, en cada una, el interés antes que el capital. Lo que sobra queda a favor y se descuenta de la próxima deuda. Un ADMIN puede anular un cobro: el recibo se conserva como anulado y las deudas vuelven a deberse con el interés que habrían generado.

10. **LiquidacionMensual y LiquidacionUnidad:** Expensas de un mes y lo que le toca a cada unidad.

**Ciclo de una liquidación:**
1. Se genera un **borrador** con los gastos del período repartidos por coeficiente, más las multas pendientes y las reservas de cada unidad. Los cargos que aparecen después de publicar un mes pasan a la liquidación siguiente.
2. Mientras es borrador se puede recalcular, si cambiaron los gastos, o anular.
3. Al **publicarla** queda cerrada: ya no se pueden tocar sus gastos, se generan las deudas de cada unidad si se pidió y se manda la expensa en PDF si hay una casilla configurada.

**Mora:** interés simple con la tasa mensual del consorcio (0 % por defecto) en meses de 30 días, sobre el saldo y hasta la fecha del pago. Un cambio de tasa rige desde ese día.

*(Nota: Se emplea Soft Delete lógico en las entidades de ciclo operativo y financiero: `Consorcio`, `Administracion`, `Usuario`, `UnidadFuncional`, `Amenity`, `Infraccion`, `ReservaAmenity`, `PagoPendiente`, `LiquidacionMensual` y `LiquidacionUnidad`. Estas entidades no se eliminan físicamente de la base de datos. La excepción son los borradores de liquidación: al anularlos se borran para liberar el período.)*

## Cómo Ejecutar el Proyecto

### 1. Configuración de Base de Datos y Variables de Entorno
Crea una base de datos en tu servidor MySQL local:
```sql
CREATE DATABASE consorcio;
```
La aplicación se configura a través de variables de entorno. Puedes definirlas en tu IDE o en el sistema operativo. Con el perfil `dev` también puedes copiar `.env.example` como `.env` en la raíz del proyecto y completarlo: Git no lo versiona y las variables de entorno tienen prioridad sobre él. Las variables soportadas son:

| Variable | Perfil `dev` | Sin perfil / `prod` |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/consorcio?...` | **Obligatoria** |
| `DB_USERNAME` | `root` | **Obligatoria** |
| `DB_PASSWORD` | **Obligatoria** | **Obligatoria** |
| `JWT_SECRET` | Aleatorio en cada arranque | **Obligatoria** |

Si falta una variable obligatoria, la aplicación no arranca. `JWT_SECRET` va en Base64 y necesita al menos 256 bits; para generarlo:
```bash
openssl rand -base64 48
```
> El secreto JWT que figuraba en versiones anteriores de `application.properties` es público: no lo reutilices en ningún entorno.

Opcionales en todos los perfiles:
- `JPA_DDL_AUTO` (Por defecto: `validate`; las tablas las crean las migraciones)
- `JWT_EXPIRATION` (Por defecto: `900000` -> 15 minutos): el front renueva el token solo, hasta 30 días
- `APP_URL` (Por defecto: `http://localhost:5173`): dirección pública del front, para los links de los emails
- `ADMIN_EMAIL`, `ADMIN_PASSWORD` (mínimo 8 caracteres), `ADMIN_NOMBRE`, `ADMIN_APELLIDO`, `ADMINISTRACION_NOMBRE`, `CONSORCIO_NOMBRE`: alta inicial, solo con la base sin usuarios
- `MAIL_HOST`, `MAIL_PORT` (587, con STARTTLS), `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` (por defecto, el usuario): casilla desde la que se mandan las invitaciones, los links para recuperar la contraseña y las expensas en PDF al propietario y al inquilino cuando se publica una liquidación. Sin `MAIL_HOST` no se manda nada. Los errores de envío quedan en el log y no frenan la publicación.
- `CORS_ALLOWED_ORIGINS` (Opcional: orígenes del front separados por coma, solo si se sirve desde otro dominio)

Para elegir sobre qué consorcio opera cada petición se envía el header `X-Consorcio-Id`. Sin él se usa el primero asignado al usuario.

### 2. Levantar la Aplicación
Desde la raíz del proyecto, con `DB_PASSWORD` definida (en el entorno o en `.env`), ejecuta:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
En producción se usa `SPRING_PROFILES_ACTIVE=prod` con todas las variables obligatorias.

#### Migraciones
Flyway crea y actualiza las tablas al arrancar, con los archivos de `src/main/resources/db/migration`. Para cambiar el modelo se agrega un archivo nuevo (`V2__descripcion.sql`, `V3__...`); los que ya se aplicaron no se tocan.

**Si tu base es anterior a las migraciones**, hacé un backup y arrancá una sola vez con `JPA_DDL_AUTO=update`: Hibernate agrega lo que falte y la base queda registrada como versión 1. Después sacá la variable.

#### Con Docker
Levanta la base, la API y el front (clonado al lado de este repositorio, o en `FRONT_DIR`). Necesita `DB_PASSWORD` y `JWT_SECRET` en `.env`, y `ADMIN_EMAIL` y `ADMIN_PASSWORD` para el primer ingreso:
```bash
docker compose up -d --build
```
El sitio queda en `http://localhost:8081`. Usa su propia base, en el volumen `consorcio_datos`; `docker compose down` la conserva y `docker compose down -v` la borra.

#### Despliegue
1. Cloná los dos repositorios en el servidor y completá `.env` con claves nuevas.
2. Definí `APP_URL` con la dirección pública del sitio y levantá todo con `docker compose up -d --build`.
3. El sitio solo escucha en el propio servidor: poné adelante un proxy con HTTPS (Caddy, Nginx) que apunte a `127.0.0.1:8081` y mande `Host` y `X-Forwarded-Proto`.
4. Después del primer ingreso, sacá `ADMIN_EMAIL` y `ADMIN_PASSWORD` de `.env`.
5. Para actualizar: backup de la base, `git pull` en los dos repositorios y otra vez el paso 2. Las migraciones corren solas.

### 3. Autenticación y Pruebas
1. Ve a la documentación de **Swagger**: `http://localhost:8080/swagger-ui.html`.
2. La primera vez, con la base vacía, arranca la aplicación con `ADMIN_EMAIL` y `ADMIN_PASSWORD` definidas: se crean la administración, el primer consorcio y su administrador. Si ya hay usuarios, no hacen nada y conviene quitarlas.
3. Haz `POST` a `/api/v1/auth/login` con tus credenciales.
4. Copia el token JWT de la respuesta.
5. En Swagger, haz clic en el botón **"Authorize"** y pega tu token.

## Endpoints Principales
Todos los endpoints inician con `/api/v1`. El ID del Consorcio se obtiene implícitamente del Usuario autenticado para garantizar el aislamiento multi-tenant.

- **Auth:** `POST /api/v1/auth/login`, `/auth/refresh`, `/auth/logout`, `/auth/forgot-password` y `/auth/reset-password`. Cinco contraseñas incorrectas seguidas bloquean el ingreso de ese email por 15 minutos.
- **Consorcios:** `GET, POST, PUT, DELETE /api/v1/consorcios`
- **Users:** `GET, POST, PUT, DELETE /api/v1/users`
- **Unidades Funcionales:** `GET, POST, PUT, DELETE /api/v1/units`, `PATCH /api/v1/units/{id}/assign-owner/{userId}`, `PATCH /api/v1/units/{id}/assign-tenant/{userId}`, `DELETE /api/v1/units/{id}/owner`, `DELETE /api/v1/units/{id}/tenant`
- **Amenities:** `GET, POST, PUT, DELETE /api/v1/amenities`
- **Reservations:** `GET, POST /api/v1/reservations`, `PATCH /api/v1/reservations/{id}/confirm`, `PATCH /api/v1/reservations/{id}/cancel`
- **Infractions:** `GET, POST /api/v1/infractions`, `PATCH /api/v1/infractions/{id}/status`
- **Payments:** `GET, POST /api/v1/payments`
- **Cobros:** `GET, POST /api/v1/collections`, `GET /api/v1/collections/{id}` (recibo), `POST /api/v1/collections/{id}/void` (anular, solo ADMIN)
- **Estado de cuenta:** `GET /api/v1/units/{id}/account`
- **Disponibilidad de un amenity:** `GET /api/v1/amenities/{id}/availability?desde=2026-01-01&hasta=2026-01-31`
- **Proveedores:** `GET, POST, PUT, DELETE /api/v1/providers`
- **Gastos:** `GET, POST, PUT, DELETE /api/v1/expenses`, `POST` (multipart, campo `archivo`) y `GET /api/v1/expenses/{id}/receipt`. Los de un período publicado no se pueden cambiar.
- **Liquidaciones** (con `?consorcioId=`): `GET /api/v1/settlements`, `GET /api/v1/settlements/{periodo}`, `POST /api/v1/settlements/generate` (toma los gastos del período), `PUT` y `DELETE /api/v1/settlements/{id}` (solo borradores), `POST /api/v1/settlements/{id}/publish`. PDF de la expensa de una unidad: `GET /api/v1/settlements/units/{id}/pdf` (con el `id` del detalle; solo publicadas)
- **Lo mío (cualquier rol):** `GET, PUT /api/v1/me`, `PUT /api/v1/me/password`, `GET /api/v1/me/units`, `/me/payments`, `/me/reservations`, `/me/infractions`, `/me/settlements`


## Convenciones de Diseño

### Política de Servicios
La capa de servicios sigue una política uniforme de **interfaz + implementación**:
- Contrato: `*Service`
- Implementación concreta: `*ServiceImpl`

### Convención de Naming (Dominio/API)
Se adopta una convención explícita para evitar ambigüedad:
- **Dominio interno (entidades, DTOs, servicios):** español de negocio (`Consorcio`, `UnidadFuncional`, `PagoPendiente`, etc.).
- **API pública (paths REST):** inglés consistente y estable (`/users`, `/units`, `/settlements`, etc.). `consorcios` queda en español por ser el nombre del dominio.

Esta combinación es intencional y forma parte del estándar del proyecto.

## Pruebas
El proyecto cuenta con testing unitario de la capa de Servicios empleando Mockito para aislar las dependencias (Repositorios).

Para correr los tests:
```bash
mvn verify            # unitarios + integración con H2 en memoria
mvn verify -Pmysql    # lo mismo contra un MySQL real (necesita Docker en marcha)
```
La CI corre las dos variantes en cada push y pull request.
