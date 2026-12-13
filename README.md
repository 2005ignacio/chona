# OpenLodge — Backend Stage 4

API REST del Sistema de Reservas de Alojamiento **OpenLodge** (Grupo 04 — PP1 2026).

- **Stack:** Java 17, Spring Boot 4.1.2, Spring Data JPA, MySQL/MariaDB, springdoc-openapi.
- **Ubicación:** `backend/` dentro del repositorio del frontend de la Tercera Etapa.
- **Frontend integrado:** el sitio de la Tercera Etapa consume esta API desde `js/api.js`.

## Requisitos

1. JDK 17 (`java -version` debe mostrar 17).
2. MySQL o MariaDB (por ejemplo, XAMPP) escuchando en `localhost:3306` con usuario `root` sin contraseña.
3. No hace falta crear la base: la URL usa `createDatabaseIfNotExist=true` y Hibernate crea las tablas (`ddl-auto=update`).

> Si tu MySQL usa otra contraseña, editá `backend/src/main/resources/application.properties`.

## Cómo ejecutar

```bash
cd backend
./mvnw spring-boot:run
```

En Windows:

```bat
cd backend
mvnw.cmd spring-boot:run
```

La API queda disponible en `http://localhost:8080/api`.

- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs

## Datos de ejemplo

`DataInitializer` carga estos datos la primera vez que arranca (solo si las tablas están vacías):

| Rol | Email | Contraseña |
|---|---|---|
| Huésped | `huesped@openlodge.com` | `huesped123` |
| Anfitrión | `anfitrion@openlodge.com` | `anfitrion123` |
| Administrador | `admin@openlodge.com` | `admin123` |

También crea 6 servicios, 5 alojamientos y 5 reservas de ejemplo.

## Tests

```bash
cd backend
./mvnw test
```

Los tests usan **H2 en modo MySQL** (`src/test/resources/application.properties`), por lo que no necesitan una base MySQL levantada. Cubren las reglas de negocio RN-02 a RN-08, autenticación, bloqueo por intentos y baja lógica.

## Autenticación usada por el frontend

No se usa JWT: el login devuelve el usuario y el frontend envía el header `X-Usuario-Id` en cada operación protegida. El backend valida ese actor y su rol en la capa de servicio.

```http
X-Usuario-Id: 1
```

## Endpoints principales

### Auth — `/api/auth`

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/registro` | Registro público (solo HUESPED o ANFITRION) |
| POST | `/api/auth/login` | Login con email y contraseña |

### Usuarios — `/api/usuarios`

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/usuarios/{id}` | Obtener usuario |
| PUT | `/api/usuarios/{id}` | Actualizar perfil (nombre, apellido, teléfono, clave) |
| DELETE | `/api/usuarios/{id}` | Baja lógica de la cuenta |

### Servicios — `/api/servicios`

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/servicios` | Listar servicios con cantidad de alojamientos en uso |
| GET | `/api/servicios/{id}` | Obtener servicio |
| POST | `/api/servicios` | Crear servicio (ADMIN) |
| PUT | `/api/servicios/{id}` | Editar servicio (ADMIN) |
| DELETE | `/api/servicios/{id}` | Baja lógica (ADMIN, bloquea si está en uso — RN-08) |

### Alojamientos — `/api/alojamientos`

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/alojamientos` | Catálogo activo (filtros: `ciudad`, `capacidad`, `precioMax`, `servicio`) |
| GET | `/api/alojamientos/{id}` | Detalle |
| GET | `/api/alojamientos/anfitrion/{idAnfitrion}` | Propiedades del anfitrión |
| POST | `/api/alojamientos` | Publicar propiedad (ANFITRION — RN-03) |
| PUT | `/api/alojamientos/{id}` | Editar propiedad (solo dueño) |
| PUT | `/api/alojamientos/{id}/servicios` | Asociar servicios (N:M) |
| DELETE | `/api/alojamientos/{id}` | Baja lógica (solo dueño) |
| PUT | `/api/alojamientos/{id}/reactivar` | Reactivar propiedad |

### Reservas — `/api/reservas`

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/reservas` | Crear reserva (HUESPED — RN-02/RN-06) |
| GET | `/api/reservas` | Todas las reservas (ADMIN) |
| GET | `/api/reservas/{id}` | Detalle de una reserva |
| GET | `/api/reservas/huesped/{idHuesped}` | Reservas del huésped |
| GET | `/api/reservas/anfitrion/{idAnfitrion}` | Reservas recibidas por el anfitrión |
| PUT | `/api/reservas/{id}` | Modificar fechas (RN-04, ventana de 48 h) |
| DELETE | `/api/reservas/{id}` | Cancelar (RN-05, ventana de 48 h) |
| GET | `/api/reservas/disponibilidad?alojamientoId=&desde=&hasta=` | Consultar disponibilidad |
| GET | `/api/reservas/ocupadas/{idAlojamiento}` | Fechas ocupadas |
| GET | `/api/reservas/alojamientos-disponibles?desde=&hasta=` | Alojamientos libres en un rango |

### Ejemplo de login + reserva

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"huesped@openlodge.com","password":"huesped123"}'

curl -X POST http://localhost:8080/api/reservas \
  -H "Content-Type: application/json" \
  -H "X-Usuario-Id: 1" \
  -d '{"alojamientoId":2,"fechaDesde":"2026-11-20","fechaHasta":"2026-11-23"}'
```

## Formato de errores

Todas las excepciones de negocio devuelven el mismo JSON:

```json
{
  "timestamp": "2026-11-05T10:00:00",
  "status": 409,
  "error": "Conflict",
  "mensaje": "Las fechas seleccionadas ya no están disponibles"
}
```

Códigos usados: `400` regla de negocio, `401` usuario no identificado, `403` rol sin permiso, `404` no encontrado, `409` conflicto de negocio, `500` error interno.

## Estructura

```
backend/
├── pom.xml
├── src/main/java/com/ies/openlodge/
│   ├── config/        # CORS, BCrypt, datos iniciales
│   ├── controller/    # endpoints REST
│   ├── dto/           # requests/responses
│   ├── exception/     # excepciones y manejador global
│   ├── model/         # entidades JPA y enums
│   ├── repository/    # Spring Data JPA
│   └── service/       # reglas de negocio
├── src/main/resources/application.properties
├── src/test/          # tests con H2
└── postman/           # colección para probar la API
```

## Reglas de negocio implementadas

- **RN-02:** fechas válidas, salida posterior al ingreso, máximo 30 días.
- **RN-03:** precio mínimo `5000`, capacidad mínima `1` (configurables).
- **RN-04:** modificación solo hasta 48 h antes del check-in (14:00).
- **RN-05:** cancelación solo hasta 48 h antes del check-in.
- **RN-06:** sin superposición de reservas activas (bloqueo pesimista sobre el alojamiento).
- **RN-07:** solo el anfitrión dueño gestiona su propiedad.
- **RN-08:** no se elimina un servicio asociado a alojamientos activos.
- Bloqueo de cuenta por intentos fallidos y baja lógica de usuarios/alojamientos.
