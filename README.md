# CoWorkHub

Aplicación web de gestión de una red de coworking desarrollada con **Java 21**, **Spring Boot 4.1.3**, **MySQL 8** y un frontend en **HTML, CSS y JavaScript**. Permite administrar sedes, salas, equipamiento, servicios adicionales, planes de membresía, miembros y reservas, con autenticación JWT y control de acceso por rol y propietario.

**Integrante:** stephaniesilva — trabajo individual.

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

## Requisitos previos

- **JDK 21** (`java -version`).
- **MySQL 8** instalado localmente o **Docker**.
- No es necesario instalar Maven: el proyecto incluye `mvnw` / `mvnw.cmd`.

## Instalación

1. Clone el repositorio y sitúese en la raíz del proyecto.
2. Verifique que usa **JDK 21**: `java -version`.
3. No hace falta instalar Maven: el repositorio incluye `mvnw` (Linux/macOS) y `mvnw.cmd` (Windows).
4. Prepare MySQL con la [Opción A](#opción-a--mysql-instalado) o la [Opción B](#opción-b--docker).
5. El frontend no se compila ni se instala aparte: los archivos de `src/main/resources/static` se sirven desde el propio Spring Boot.

Los datos de prueba iniciales se cargan desde `src/main/resources/import.sql` en cada arranque con `ddl-auto=create`.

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

## Ejecución

### Backend

Desde la raíz del repositorio:

```bash
./mvnw spring-boot:run
```

En Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

También se puede empaquetar y ejecutar el JAR:

```bash
./mvnw clean package
java -jar target/coworkhub-0.0.1-SNAPSHOT.jar
```

### Frontend

El frontend se sirve automáticamente desde Spring Boot; no requiere un servidor aparte:

- **Frontend:** <http://localhost:8080/>
- **API REST:** <http://localhost:8080/api/...>

## Usuarios de prueba

| Usuario | Contraseña | Rol | `miembroId` |
| :--- | :--- | :--- | :---: |
| `admin` | `admin123` | `ADMIN` | — |
| `recepcion` | `recepcion123` | `RECEPTIONIST` | — |
| `ana` | `ana123` | `MEMBER` | 1 |
| `carlos` | `carlos123` | `MEMBER` | 2 |

## Roles y permisos

| Rol | Permisos principales |
| :--- | :--- |
| `ADMIN` | Todo. Único rol que crea, actualiza y elimina catálogos (sedes, salas, equipamiento, servicios y planes). También gestiona miembros y reservas. |
| `RECEPTIONIST` | Gestiona miembros y todas las reservas. Puede consultar catálogos y disponibilidad, pero no modificarlos. |
| `MEMBER` | Consulta catálogos y disponibilidad. Crea, ve, modifica y cancela **solo sus** reservas. Ve **solo su** consumo. Recibe `403` al intentar acceder a datos de otro miembro. |

## Swagger UI

La documentación interactiva está disponible con la aplicación en ejecución en:

**<http://localhost:8080/doc/swagger-ui.html>**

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
