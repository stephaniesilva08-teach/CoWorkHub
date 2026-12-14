# CoWorkHub

Aplicación web de gestión de una red de coworking desarrollada con **Java 21**, **Spring Boot 4.1.3**, **MySQL 8** y un frontend en **HTML, CSS y JavaScript**. Permite administrar sedes, salas, equipamiento, servicios adicionales, planes de membresía, miembros y reservas, aplicando autenticación JWT, control de acceso por rol/propietario y las reglas de negocio del proyecto.

**Integrante:** stephaniesilva — trabajo individual.

---

## Contenido

- [Tecnologías](#tecnologías)
- [Arquitectura](#arquitectura)
- [Diseño y análisis](#diseño-y-análisis)
- [Requisitos previos](#requisitos-previos)
- [Preparar MySQL](#preparar-mysql)
- [Configuración mediante variables de entorno](#configuración-mediante-variables-de-entorno)
- [Instalación](#instalación)
- [Ejecutar el proyecto](#ejecutar-el-proyecto)
- [Usuarios de prueba](#usuarios-de-prueba)
- [Roles y permisos](#roles-y-permisos)
- [Frontend](#frontend)
- [Swagger UI y OpenAPI](#swagger-ui-y-openapi)
- [Postman / Newman](#postman--newman)
- [Pruebas automatizadas](#pruebas-automatizadas)
- [Reglas de negocio implementadas](#reglas-de-negocio-implementadas)
- [Evidencias de funcionamiento](#evidencias-de-funcionamiento)
- [Solución de problemas](#solución-de-problemas)

---

## Tecnologías

| Capa | Tecnología |
| :--- | :--- |
| Lenguaje | Java 21 |
| Framework | Spring Boot 4.1.3 (Web MVC, Validation, Data JPA, Security, Actuator) |
| Persistencia | Hibernate/JPA + MySQL 8 (`mysql-connector-j`) |
| Seguridad | Spring Security stateless + JWT (JJWT 0.13.0) + BCrypt |
| Documentación | springdoc-openapi 3.2.1 / Swagger UI |
| Frontend | HTML5, CSS3 y JavaScript ES Modules (sin framework) |
| Pruebas | JUnit 5, MockMvc, H2 en modo MySQL, Newman/Postman |
| Build | Maven Wrapper (`mvnw`) |

## Arquitectura

El backend respeta la separación en tres capas:

```text
src/main/java/com/coworkhub
├── presentation
│   ├── controller       # Controladores REST, @Valid, @PreAuthorize
│   ├── docs             # Anotaciones comunes de Swagger
│   └── exception        # @RestControllerAdvice y cuerpo de error único
├── business
│   ├── dto              # DTOs de entrada/salida como record
│   ├── exception        # Excepciones propias de negocio
│   └── service          # Interfaces + implementaciones @Transactional
├── persistence
│   ├── entity           # Entidades JPA
│   └── repository       # Repositorios Spring Data
└── config               # Seguridad, OpenAPI, beans y configuración web
```

- Los controladores nunca devuelven entidades: solo DTOs de salida.
- Las escrituras están anotadas con `@Transactional`.
- Las reglas de negocio lanzan excepciones propias que se traducen a `400`, `401`, `403`, `404` o `409`; ninguna regla de negocio responde `500`.
- El frontend está en `src/main/resources/static` y consume la misma API REST.

## Diseño y análisis

El análisis y el diseño completos están en [`docs/diseno.md`](docs/diseno.md):

- Objetivo, alcance incluido/fuera de alcance y supuestos.
- Actores, roles y matriz de permisos.
- 22 casos de uso con actor, requisito y endpoint asociado.
- Flujos principales de crear reserva, cancelar reserva y consultar consumo.
- Glosario del dominio.
- Diagrama entidad-relación, tablas, restricciones y configuración JPA.
- Máquina de estados de la reserva.
- Trazabilidad de las reglas RN-01 a RN-13 y de los requisitos RF-01 a RF-15 hacia clases y pruebas.
- Arquitectura, concurrencia, seguridad, errores HTTP, rendimiento, decisiones y limitaciones.

## Requisitos previos

- **JDK 21** (`java -version`).
- **MySQL 8** instalado localmente o **Docker**.
- No es necesario instalar Maven: el proyecto incluye `mvnw` / `mvnw.cmd`.
- Opcional: Postman o Newman para ejecutar la colección de escenarios.

## Preparar MySQL

La aplicación usa por defecto:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/coworkhub?useSSL=false&allowPublicKeyRetrieval=true&connectionTimeZone=LOCAL
spring.datasource.username=coworkhub
spring.datasource.password=coworkhub
```

### Opción A — MySQL instalado

Conéctese como administrador y ejecute:

```sql
CREATE DATABASE coworkhub CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'coworkhub'@'localhost' IDENTIFIED BY 'coworkhub';
GRANT ALL PRIVILEGES ON coworkhub.* TO 'coworkhub'@'localhost';
FLUSH PRIVILEGES;
```

> Si se usa un puerto distinto de `3306`, cambie también la URL mediante `SPRING_DATASOURCE_URL`.

### Opción B — Docker

```bash
docker run -d --name coworkhub-mysql \
  -e MYSQL_DATABASE=coworkhub \
  -e MYSQL_USER=coworkhub \
  -e MYSQL_PASSWORD=coworkhub \
  -e MYSQL_ROOT_PASSWORD=root \
  -p 3306:3306 \
  -v coworkhub-datos:/var/lib/mysql \
  mysql:8.4
```

Espere a que el contenedor esté listo:

```bash
docker logs -f coworkhub-mysql
# buscar: ready for connections
```

Comandos útiles:

```bash
docker ps
docker stop coworkhub-mysql
docker start coworkhub-mysql
docker exec -it coworkhub-mysql mysql -u coworkhub -p coworkhub
```

Si el puerto `3306` está ocupado, use por ejemplo `-p 3307:3306` y ajuste `SPRING_DATASOURCE_URL` con el puerto `3307`.

> **Importante:** `spring.jpa.hibernate.ddl-auto=create` está activo. En cada arranque Hibernate elimina y recrea las tablas y luego ejecuta `src/main/resources/import.sql` con los datos de prueba. Por eso los datos vuelven siempre al estado inicial. No use `create` en producción.

## Configuración mediante variables de entorno

Todas tienen un valor por defecto para desarrollo:

| Variable | Valor por defecto | Descripción |
| :--- | :--- | :--- |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/coworkhub?...` | URL JDBC de MySQL |
| `SPRING_DATASOURCE_USERNAME` | `coworkhub` | Usuario de la base |
| `SPRING_DATASOURCE_PASSWORD` | `coworkhub` | Contraseña de la base |
| `COWORKHUB_JWT_SECRET` | Clave de desarrollo incluida | Secreto HMAC para firmar JWT (mínimo 256 bits) |
| `COWORKHUB_JWT_EXPIRATION_MINUTES` | `60` | Vigencia del token en minutos |

Ejemplo con una base en el puerto `3307` y un secreto propio:

```bash
export SPRING_DATASOURCE_URL='jdbc:mysql://localhost:3307/coworkhub?useSSL=false&allowPublicKeyRetrieval=true&connectionTimeZone=LOCAL'
export SPRING_DATASOURCE_USERNAME=coworkhub
export SPRING_DATASOURCE_PASSWORD=coworkhub
export COWORKHUB_JWT_SECRET='UnaClaveLargaYSecretaDeAlMenos256BitsParaProduccion2026'
```

## Instalación

1. Clone el repositorio y sitúese en la raíz del proyecto.
2. Verifique que usa **JDK 21**: `java -version`.
3. No hace falta instalar Maven: el repositorio incluye `mvnw` (Linux/macOS) y `mvnw.cmd` (Windows).
4. Prepare MySQL con la [Opción A](#opción-a--mysql-instalado) o la [Opción B](#opción-b--docker).
5. El frontend no se compila ni se instala aparte: los archivos de `src/main/resources/static` se sirven desde el propio Spring Boot.

Los datos de prueba iniciales se cargan desde `src/main/resources/import.sql` en cada arranque con `ddl-auto=create`.

## Ejecutar el proyecto

Desde la raíz del repositorio:

```bash
./mvnw spring-boot:run
```

En Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

La aplicación queda disponible en:

- **Frontend:** <http://localhost:8080/>
- **API REST:** <http://localhost:8080/api/...>
- **Swagger UI:** <http://localhost:8080/doc/swagger-ui.html>
- **OpenAPI JSON:** <http://localhost:8080/v3/api-docs>
- **Health:** <http://localhost:8080/actuator/health>

También se puede empaquetar y ejecutar el JAR:

```bash
./mvnw clean package
java -jar target/coworkhub-0.0.1-SNAPSHOT.jar
```

## Usuarios de prueba

| Usuario | Contraseña | Rol | `miembroId` |
| :--- | :--- | :--- | :---: |
| `admin` | `admin123` | `ADMIN` | — |
| `recepcion` | `recepcion123` | `RECEPTIONIST` | — |
| `ana` | `ana123` | `MEMBER` | 1 |
| `carlos` | `carlos123` | `MEMBER` | 2 |

El resto de miembros de `import.sql` (Laura, Diego y Sofía) no tienen cuenta; el `ADMIN` o `RECEPTIONIST` reserva a su nombre. Sofía está en estado `SUSPENDED`.

### Iniciar sesión con curl

```bash
curl -s -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"ana","password":"ana123"}'
```

Respuesta esperada (el token cambia en cada login):

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "type": "Bearer",
  "expiresInSeconds": 3600,
  "username": "ana",
  "role": "MEMBER",
  "miembroId": 1
}
```

Use el token en los endpoints protegidos:

```bash
TOKEN="<pegar-token>"
curl -s http://localhost:8080/auth/perfil -H "Authorization: Bearer $TOKEN"
```

## Roles y permisos

| Rol | Permisos principales |
| :--- | :--- |
| `ADMIN` | Todo. Único rol que crea, actualiza y elimina catálogos (sedes, salas, equipamiento, servicios y planes). También gestiona miembros y reservas. |
| `RECEPTIONIST` | Gestiona miembros y todas las reservas. Puede consultar catálogos y disponibilidad, pero no modificarlos. |
| `MEMBER` | Consulta catálogos y disponibilidad. Crea, ve, modifica y cancela **solo sus** reservas. Ve **solo su** consumo. Recibe `403` al intentar acceder a datos de otro miembro. |

La autorización se aplica con `@PreAuthorize` en los controladores. La propiedad del recurso se valida con el bean `authorizationService`, que compara el `miembroId` del JWT con el dueño del miembro o de la reserva.

Basic Auth se usó solo como paso intermedio del módulo 08. La entrega final es **JWT stateless**: los endpoints protegidos exigen `Authorization: Bearer <token>` y no aceptan credenciales básicas, en línea con RF-12.

## Frontend

El frontend es una SPA ligera servida por el propio Spring Boot:

- `src/main/resources/static/index.html`
- `src/main/resources/static/css/styles.css`
- `src/main/resources/static/js/api.js` (cliente HTTP y manejo del JWT)
- `src/main/resources/static/js/app.js` (vistas y operaciones)

Incluye:

- Login con JWT y persistencia de sesión en `localStorage`.
- Dashboard adaptado al rol.
- Búsqueda de disponibilidad por sede, fecha, horario, capacidad y equipamiento.
- Gestión de reservas: crear con servicios, ver detalle, agregar/quitar servicios, confirmar, completar y cancelar.
- Gestión de miembros: registrar, editar, suspender, activar, eliminar y consultar consumo.
- Catálogos: consulta en solo lectura para todos los roles autenticados y CRUD exclusivo para `ADMIN`.

El frontend se sirve en <http://localhost:8080/>.

## Swagger UI y OpenAPI

- **Swagger UI:** <http://localhost:8080/doc/swagger-ui.html>
- **OpenAPI combinado:** <http://localhost:8080/v3/api-docs>
- **Archivo exportado:** [`docs/openapi.json`](docs/openapi.json)

La documentación incluye:

- Descripción general, servidor local y esquema de seguridad `bearerAuth` (botón **Authorize**).
- Grupos de endpoints:
  - `01 - Autenticacion y plataforma`: `/v3/api-docs/01-autenticacion`
  - `02 - Catalogos`: `/v3/api-docs/02-catalogos`
  - `03 - Miembros y consumo`: `/v3/api-docs/03-miembros`
  - `04 - Disponibilidad`: `/v3/api-docs/04-disponibilidad`
  - `05 - Reservas`: `/v3/api-docs/05-reservas`
- Anotaciones `@Operation`, `@Parameter`, `@Tag` y ejemplos en los DTOs.
- Respuestas de error `400`, `401`, `403`, `404` y `409` con el esquema `ErrorResponse`.

Para usar **Authorize**:

1. Ejecute `POST /auth/login` desde Swagger o curl.
2. Copie el valor de `token` (sin la palabra `Bearer`).
3. Pulse **Authorize**, pegue el token y confirme.
4. Los endpoints protegidos enviarán `Authorization: Bearer <token>`.

Para regenerar el archivo exportado con la aplicación en ejecución:

```bash
curl -fsS http://localhost:8080/v3/api-docs -o docs/openapi.json
```

## Postman / Newman

La colección está en:

```text
docs/coworkhub.postman_collection.json
```

Incluye una carpeta de preparación y los **14 escenarios de aceptación** de la Tabla 16, con aserciones automáticas. La colección crea un plan, un miembro y una sede/sala 24 h aislados para que sea repetible, para que los costos de sala sean visibles y para que la cancelación con 1 h siempre produzca `409 RN-08`.

### Importar en Postman

1. Abra Postman → **Import** → seleccione `docs/coworkhub.postman_collection.json`.
2. Verifique la variable `baseUrl` (por defecto `http://localhost:8080`).
3. Ejecute la colección completa con **Run collection**.

Las fechas se calculan automáticamente con la hora actual. El escenario 7 (cancelar con menos de 2 horas) requiere que la hora local permita una reserva dentro del horario de la sede; fuera de esa ventana la colección lo informa y valida el cargo del 50%.

### Ejecutar con Newman

```bash
npx newman run docs/coworkhub.postman_collection.json
```

### Escenario 13: concurrencia real

Postman ejecuta las peticiones de forma secuencial. Para demostrar la concurrencia real (una respuesta `201` y otra `409`), el proyecto incluye la prueba JUnit `BookingConcurrencyTest`, que dispara dos hilos contra el mismo horario y verifica que el bloqueo pesimista de la sala serialice las solicitudes:

```bash
./mvnw -Dtest=BookingConcurrencyTest test
```

También puede abrir las solicitudes **Solicitud A** y **Solicitud B** del escenario 13 en dos ventanas de Postman y enviarlas al mismo tiempo.

## Pruebas automatizadas

```bash
./mvnw test
```

Resultado actual:

```text
Tests run: 40, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Detalle:

| Prueba | Cobertura |
| :--- | :--- |
| `AcceptanceScenariosTest` | Escenarios 1–12 y 14, login/perfil, permisos de catálogos y reglas adicionales (21 pruebas) |
| `LiteralComplianceAuditTest` | Unicidad de RN-11, DELETE sin cuerpo, RN-12, 403/404, formato de error, `Content-Type` no soportado y valores límite permitidos (10 pruebas) |
| `SecurityAuditTest` | Token ausente/vencido, 403 por rol y propiedad, y endpoints públicos (6 pruebas) |
| `BookingConcurrencyTest` | Escenario 13 y RN-06 con dos solicitudes simultáneas (2 pruebas) |
| `CoWorkHubApplicationTests` | Carga del contexto Spring Boot (1 prueba) |

Las pruebas usan H2 en modo MySQL y un perfil `test`, por lo que no requieren MySQL ni modifican la base de desarrollo. La colección Postman/Newman complementa las pruebas con peticiones HTTP reales contra MySQL.

## Reglas de negocio implementadas

| Código | Implementación |
| :--- | :--- |
| RN-01 | Cruce de reservas `PENDING`/`CONFIRMED` bloqueado con consulta de solapamiento y bloqueo pesimista `SELECT ... FOR UPDATE` sobre la sala. |
| RN-02 | Duración entre 30 min y 8 h, múltiplos de 30 min, mismo día. |
| RN-03 | Horario de la sede, reserva futura y al menos 1 h de anticipación. |
| RN-04 | Sala activa y asistentes dentro de la capacidad. |
| RN-05 | Solo miembros `ACTIVE` pueden reservar. |
| RN-06 | Límite de reservas activas futuras según `maxActiveBookings`. |
| RN-07 | Horas incluidas sin costo; excedentes con descuento del plan; servicios con precio vigente. |
| RN-08 | Cancelación ≥24 h sin cargo; entre 24 h y 2 h cobra 50% de la sala; <2 h o reserva iniciada devuelve `409`. |
| RN-09 | Transiciones `PENDING → CONFIRMED → COMPLETED` y `PENDING/CONFIRMED → CANCELLED`. |
| RN-10 | Servicios modificables solo en estado `PENDING`. |
| RN-11 | Unicidad de documento, email y usuario del miembro; nombre de sala dentro de su sede; y nombres de equipamiento, servicio y plan. El nombre de la sede no es único. |
| RN-12 | No se elimina nada en uso; se devuelve `409`. |
| RN-13 | Roles y propiedad del recurso aplicados con `@PreAuthorize`. |

Formato uniforme de error:

```json
{
  "error": "La sala ya esta reservada en ese horario",
  "codigo": "RN-01",
  "timestamp": "2026-12-12T13:00:00Z"
}
```

## Evidencias de funcionamiento

Verificado contra MySQL 8 con la aplicación en ejecución:

| Evidencia | Resultado |
| :--- | :--- |
| Frontend en `/` | `200 OK` y carga `index.html`, CSS y JS |
| Swagger UI `/doc/swagger-ui.html` | Redirección `302` a la UI y carga correcta |
| OpenAPI `/v3/api-docs` | `200 OK`, 25 rutas, 44 operaciones, respuestas `200/201`, grupos y esquema `bearerAuth` |
| Health `/actuator/health` | `{"status":"UP"}` |
| Login `ana/ana123` | `200 OK`, JWT de 3600 s, rol `MEMBER`, `miembroId=1` |
| Reserva con 2 servicios | `201 Created`, costo calculado (sala 70 + servicios 55 = 125) |
| Cruce de horario | `409 Conflict`, código `RN-01` |
| Reservas contiguas | `201 Created` en ambas |
| Cancelación ≥24 h | `200 OK`, `cancellationFee=0` |
| Cancelación entre 2 h y 24 h | `200 OK`, cargo del 50% de la sala |
| Cancelación con <2 h | `409 Conflict`, código `RN-08` |
| Consulta de reserva ajena por `MEMBER` | `403 Forbidden`, `ACCESO_DENEGADO` |
| Sin token / token alterado | `401 Unauthorized`, `NO_AUTORIZADO` |
| Eliminar sala en uso | `409 Conflict`, código `RN-12` |
| Sede sin nombre | `400 Bad Request`, código `VALIDACION` |
| Filtro `?estado=SUSPENDED` | `200 OK`, solo miembros suspendidos |
| `./mvnw test` | 40 pruebas, 0 fallos |
| Newman (colección completa) | 28 peticiones, 56 aserciones, 0 fallos |

Ejemplo de verificación rápida:

```bash
curl -s http://localhost:8080/actuator/health
# {"status":"UP"}

TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"ana","password":"ana123"}' | jq -r .token)

curl -s http://localhost:8080/api/reservas -H "Authorization: Bearer $TOKEN"
```

## Solución de problemas

| Problema | Causa / solución |
| :--- | :--- |
| `Communications link failure` | MySQL no está corriendo o la URL/puerto no coincide. Verifique `docker ps` o el servicio local. |
| `Access denied for user 'coworkhub'` | El usuario o la contraseña no coinciden con los de `application.properties` o las variables de entorno. |
| Los datos vuelven a aparecer como al inicio | Es el comportamiento esperado de `ddl-auto=create`: cada arranque ejecuta `import.sql`. |
| `401` al usar Swagger | Pegue solo el token en **Authorize**, sin `Bearer`. |
| `403` con un usuario `MEMBER` | El miembro intenta acceder a una reserva, miembro o consumo ajenos. |
| El puerto `8080` está ocupado | Detenga el proceso anterior o arranque con `--server.port=8081` (y ajuste `baseUrl` en Postman). |
| El token vence | Solicite uno nuevo en `/auth/login`; la vigencia es de 60 minutos. |

---

**Repositorio:** proyecto final Spring Boot R2 — CoWorkHub.
