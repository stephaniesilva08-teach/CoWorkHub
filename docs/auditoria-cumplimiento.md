# Auditoría de cumplimiento — CoWorkHub

**Fuente de verdad:** `proyecto_final_spring_boot_r2_coworkhub.md`.
**Alcance:** revisión literal de las secciones 1 a 9, del código fuente, de los datos de prueba y de las evidencias de ejecución.
**Resultado global:** conforme tras aplicar las correcciones de la revisión final. No quedan desviaciones conocidas frente al enunciado.

La auditoría se hizo sobre la aplicación en ejecución con MySQL 8, sobre las 40 pruebas automatizadas y sobre la colección de Newman. Cuando el enunciado enumera algo de forma cerrada (por ejemplo, la lista de unicidad de RN-11), esa enumeración se trató como exhaustiva. Cuando no fija un mínimo o un formato, no se añadió una restricción que impidiera una petición válida según el texto.

---

## 1. Hallazgos corregidos durante la auditoría

| # | Hallazgo | Corrección | Archivos |
| :--- | :--- | :--- | :--- |
| 1 | Se exigía que el nombre de la sede fuera único, pero RN-11 no incluye el nombre de la sede en su lista cerrada de unicidad. Esto rechazaba con `409` una petición que el enunciado permite. | Se eliminó la comprobación de unicidad del nombre de sede al crear y actualizar. | `LocationServiceImpl`, `LocationRepository`, `LocationRequest`, `LocationController` |
| 2 | Un `MEMBER` que pedía un miembro o una reserva inexistente recibía `403` antes de que el servicio pudiera responder `404`. | La autorización por propietario deja pasar los identificadores inexistentes para que el servicio devuelva `404`; los recursos existentes de otro miembro siguen devolviendo `403`. | `AuthorizationServiceImpl` |
| 3 | Se imponían mínimos no exigidos por el enunciado: 3 caracteres de usuario, 6 de contraseña, tarifa de sala mayor que cero y `maxActiveBookings` mayor o igual que 1. | Se relajaron: usuario y contraseña solo tienen máximo de columna; tarifa admite `0`; `maxActiveBookings` admite `0`. | `MemberCreateRequest`, `RoomRequest`, `MembershipPlanRequest` |
| 4 | Un elemento `null` dentro de `services` o `equipmentIds` podía terminar en `500`. | Se validan los elementos de las colecciones y se devuelve `400` con el cuerpo uniforme. | `BookingCreateRequest`, `RoomRequest` |
| 5 | La documentación de la sede seguía diciendo que el nombre era único. | Se corrigieron las descripciones de Swagger y del DTO y se regeneró `docs/openapi.json`. | `LocationController`, `LocationRequest`, `docs/openapi.json` |
| 6 | Faltaban pruebas de regresión para los puntos anteriores y para varios bordes del enunciado. | Se añadió `LiteralComplianceAuditTest` con 10 pruebas y `SecurityAuditTest` con 6 pruebas. | `src/test/java/com/coworkhub/presentation/LiteralComplianceAuditTest.java`, `SecurityAuditTest.java` |
| 7 | Un `Content-Type` no soportado (por ejemplo `text/plain`) caía en el manejador genérico y devolvía `500`. | Se mapeó `HttpMediaTypeNotSupportedException` a `400` con código `SOLICITUD_INVALIDA` y el cuerpo uniforme. | `GlobalExceptionHandler`, `LiteralComplianceAuditTest` |
| 8 | `docs/openapi.json` no documentaba ninguna respuesta de éxito. | Se añadieron las anotaciones `ApiOkResponse` y `ApiCreatedResponse` con `useReturnTypeSchema`; el JSON ahora documenta `200` en 37 operaciones y `201` en las 7 creaciones. | `presentation/docs/ApiOkResponse`, `ApiCreatedResponse`, controladores, `docs/openapi.json` |
| 9 | El README mostraba un ejemplo de health con grupos que no coincidía con la respuesta real. | Se corrigió el ejemplo a `{"status":"UP"}`. | `README.md` |
| 10 | RN-06 y el cálculo de RN-07 podían verse afectados por dos altas simultáneas del mismo miembro en salas distintas. | Se añadió un bloqueo pesimista por miembro y una prueba de concurrencia específica. | `MemberRepository`, `BookingServiceImpl`, `BookingConcurrencyTest` |
| 11 | La auditoría anterior afirmaba que `/actuator/health` y las rutas de Swagger formaban parte de las 25 rutas de `openapi.json`, pero no están en ese archivo. | Se corrigió la redacción para distinguir las 25 rutas de la API de los endpoints públicos de salud y documentación. | `docs/auditoria-cumplimiento.md` |
| 12 | La UI ocultaba «Catálogos» a los roles distintos de `ADMIN`, aunque el enunciado permite a `MEMBER` consultarlos. | La vista quedó visible para todos los roles autenticados en modo solo lectura; alta, edición y borrado siguen reservados a `ADMIN`. | `static/js/app.js`, `README.md` |
| 13 | El escenario 7 de Postman dependía de la hora real y podía no producir `409` fuera del horario de la sede. | La colección crea una sede/sala 24 h y calcula la reserva con 75 min de anticipación, por lo que siempre devuelve `409 RN-08`. | `docs/coworkhub.postman_collection.json` |

---

## 2. Sección 1 — Usuarios y roles

| Rol | Comportamiento verificado | Evidencia |
| :--- | :--- | :--- |
| `ADMIN` | Único rol que crea, actualiza y elimina catálogos (sedes, salas, equipamiento, servicios y planes). También gestiona miembros y reservas. | `@PreAuthorize("hasRole('ADMIN')")` en los cinco controladores de catálogos; prueba «Solo ADMIN modifica catálogos». |
| `RECEPTIONIST` | Gestiona miembros y todas las reservas. Consulta catálogos y disponibilidad con token. | `hasAnyRole('ADMIN', 'RECEPTIONIST')` en miembros y reservas; prueba de permisos. |
| `MEMBER` | Consulta catálogos y disponibilidad; crea, consulta, modifica servicios y cancela solo sus reservas; consulta solo su consumo. | `AuthorizationServiceImpl` (`isOwnMember`, `isOwnBooking`, `canCreateForMember`, `effectiveMemberFilter`); vista de catálogos en solo lectura; pruebas RN-13 y escenario 9. |

* Un miembro y su cuenta se crean juntos en `POST /api/miembros`; `Member` y `UserAccount` están unidos 1 a 1 con `cascade` y `orphanRemoval`.
* Los miembros de `import.sql` sin cuenta siguen existiendo y pueden recibir reservas de un empleado.
* El estado `SUSPENDED` impide reservar (RN-05) y el empleado no tiene plan ni consume horas.

---

## 3. Sección 2 — Modelo de datos

Se verificaron las nueve entidades, sus tablas y sus atributos:

| Entidad | Tabla | Verificación |
| :--- | :--- | :--- |
| `Location` | `locations` | `name`, `city`, `address`, `openingTime`, `closingTime`; `1 -> N Room`. |
| `Room` | `rooms` | `name`, `type`, `capacity`, `hourlyRate`, `active`; `N <-> N Equipment` mediante `room_equipment`; restricción única `(location_id, name)`. |
| `Equipment` | `equipment` | `name`. |
| `MembershipPlan` | `membership_plans` | `name`, `includedHoursPerMonth`, `overageDiscount`, `maxActiveBookings`; `1 -> N Member`. |
| `Member` | `members` | `documentNumber`, `fullName`, `email`, `status`; `1 <-> 1 UserAccount`. |
| `UserAccount` | `user_accounts` | `username`, `password` BCrypt, `role`. |
| `Booking` | `bookings` | `startTime`, `endTime`, `attendees`, `status`, `roomCost`, `servicesCost`, `totalCost`, `cancellationFee`; `N -> 1 Room`, `N -> 1 Member`, `1 -> N BookingItem`. |
| `AdditionalService` | `additional_services` | `name`, `unitPrice`; `1 -> N BookingItem`. |
| `BookingItem` | `booking_items` | `quantity`, `appliedUnitPrice`; `cascade` y `orphanRemoval` desde `Booking`. |

Enumeraciones: `RoomType` (`MEETING_ROOM`, `PRIVATE_OFFICE`, `DESK`), `MemberStatus` (`ACTIVE`, `SUSPENDED`), `BookingStatus` (`PENDING`, `CONFIRMED`, `COMPLETED`, `CANCELLED`) y `Role` (`ADMIN`, `RECEPTIONIST`, `MEMBER`). Todas coinciden exactamente con la Tabla 3.

---

## 4. Sección 3 — Reglas de negocio

| Regla | Implementación | Evidencia |
| :--- | :--- | :--- |
| **RN-01** | Bloqueo pesimista sobre la sala (`findByIdForUpdate`) y consulta de cruce `startTime < otroFin AND endTime > otroInicio` para `PENDING`/`CONFIRMED`. Los extremos que coinciden no se cruzan. | Escenarios 2, 3 y 13; `BookingConcurrencyTest`. |
| **RN-02** | Mismo día, duración entre 30 min y 8 h, múltiplo de 30 min y segundos/nanosegundos en cero. | Escenario 4 y pruebas de aceptación. |
| **RN-03** | Inicio futuro con al menos 60 min de anticipación y rango dentro de `openingTime`/`closingTime` de la sede. | Escenario 4. |
| **RN-04** | Sala `active = true` y `attendees <= capacity`. | Prueba RN-04. |
| **RN-05** | Solo miembros `ACTIVE` pueden reservar. | Prueba de miembro suspendido. |
| **RN-06** | Cuenta de reservas `PENDING`/`CONFIRMED` del miembro y compara con `maxActiveBookings`. | Prueba RN-06. |
| **RN-07** | Horas incluidas del mes sin costo; excedente a `hourlyRate * (1 - overageDiscount)`; servicios a `quantity * unitPrice` con `appliedUnitPrice` congelado. | Escenario 1 y prueba de consumo. |
| **RN-08** | Cancelación con 24 h o más: cargo `0`. Entre 24 h y 2 h: 50 % de `roomCost`. Menos de 2 h o reserva iniciada: `409 RN-08`. Las reservas `CANCELLED` no consumen horas. | Escenarios 5, 6 y 7. |
| **RN-09** | `PENDING -> CONFIRMED -> COMPLETED`; `PENDING`/`CONFIRMED -> CANCELLED`; cualquier otra transición devuelve `409 RN-09`. | Escenario 8 y pruebas de aceptación. |
| **RN-10** | Solo se agregan o quitan servicios en estado `PENDING`; se recalcula `servicesCost` y `totalCost`. | Prueba RN-10. |
| **RN-11** | Únicos: documento, email y usuario del miembro; nombre de sala dentro de su sede; nombre de equipamiento, servicio y plan. El nombre de la sede **no** es único. | Prueba de duplicados y prueba de nombres de sede repetidos. |
| **RN-12** | No se elimina una sede con salas, un plan con miembros, una sala o miembro con reservas, un equipamiento asignado a una sala ni un servicio usado en reservas. | Escenario 11 y prueba RN-12. |
| **RN-13** | Permisos por rol y por propietario con `@PreAuthorize` y `AuthorizationServiceImpl`. | Escenario 9, prueba RN-13 y prueba de catálogos. |

---

## 5. Sección 4 — Requisitos funcionales

| RF | Estado | Dónde se cumple |
| :--- | :--- | :--- |
| RF-01 | Cumple | CRUD de sedes, salas, equipamiento, servicios y planes. |
| RF-02 | Cumple | Registro de miembro + cuenta, consulta, listado con `nombre`/`estado`, actualización, suspensión, activación y eliminación. |
| RF-03 | Cumple | `GET /api/disponibilidad` con sede, fecha, rango, capacidad mínima y equipamiento. |
| RF-04 | Cumple | `POST /api/reservas` con servicios y costo calculado. |
| RF-05 | Cumple | Consulta individual y listado por miembro, sala+fecha o estado. |
| RF-06 | Cumple | Alta y baja de servicios solo en `PENDING`, con recálculo. |
| RF-07 | Cumple | `POST /api/reservas/{id}/confirmar`. |
| RF-08 | Cumple | `POST /api/reservas/{id}/cancelar` con RN-08 y `cancellationFee`. |
| RF-09 | Cumple | `POST /api/reservas/{id}/completar`. |
| RF-10 | Cumple | `GET /api/miembros/{id}/consumo?mes=yyyy-MM` con incluidas, usadas, restantes y excedentes. |
| RF-11 | Cumple | `POST /auth/login` devuelve JWT con vencimiento de 3600 s. |
| RF-12 | Cumple | JWT obligatorio salvo rutas públicas; permisos por rol y propietario. |
| RF-13 | Cumple | Swagger UI agrupado y `docs/openapi.json`. |
| RF-14 | Cumple | `GET /auth/perfil` devuelve usuario, rol y `miembroId`. |
| RF-15 | Cumple | `GET /actuator/health` devuelve exactamente `{"status":"UP"}`. |

---

## 6. Sección 5 — Endpoints y respuestas

Se verificaron las 25 rutas (44 operaciones) de `docs/openapi.json`. El JSON exportado contiene únicamente las rutas de la API; `/actuator/health`, `/doc/swagger-ui.html` y `/v3/api-docs` son públicos y se comprobaron en ejecución, pero no forman parte del documento OpenAPI.

* Autenticación: `/auth/login` y `/auth/perfil`.
* Catálogos: `/api/sedes`, `/api/salas`, `/api/equipamientos`, `/api/servicios-adicionales`, `/api/planes`, cada uno con `GET` lista, `GET /{id}`, `POST`, `PUT /{id}` y `DELETE /{id}`. `/api/salas` acepta `?sedeId=`.
* Miembros: lista con `?nombre=&estado=`, consulta, alta, actualización, suspender, activar, eliminar y consumo.
* Disponibilidad: `/api/disponibilidad` con `sedeId`, `fecha`, `horaInicio`, `horaFin`, `capacidadMinima` y `equipamientoIds`.
* Reservas: alta, consulta, listado con filtros, servicios, confirmar, cancelar y completar.

Códigos y cuerpo:

* `201` al crear, `200` en el resto de éxitos y `200` sin cuerpo en los `DELETE`.
* Cada operación documenta su respuesta exitosa: 37 operaciones con `200` y las 7 creaciones con `201`, usando el esquema del tipo de retorno.
* `400` para datos faltantes, formato inválido o `Content-Type` no soportado, `401` sin token o con token alterado/vencido, `403` sin permiso, `404` para recursos inexistentes y `409` para reglas de negocio o duplicados.
* Todos los errores usan el mismo cuerpo `{ "error", "codigo", "timestamp" }`, incluidos los `401`, los `403` generados por seguridad y el `400` de `Content-Type`.

La prueba «Formato de error uniforme en 400, 401, 403, 404 y 409» comprueba las tres propiedades en cada caso; la prueba «Content-Type no soportado devuelve 400 uniforme, no 500» cubre el caso de negativa de contenido.

---

## 7. Sección 6 — Requisitos técnicos y módulos

| Requisito | Verificación |
| :--- | :--- |
| Java 21, Spring Boot 4.1.x, Maven, MySQL 8 | `pom.xml` fija Java 21 y Spring Boot 4.1.3; el proyecto arranca con `./mvnw spring-boot:run` contra MySQL 8. |
| Conexión MySQL en `application.properties` | URL, usuario, contraseña y driver `mysql-connector-j`; valores por defecto `localhost:3306/coworkhub`. |
| `import.sql` obligatorio con `ddl-auto=create` | `spring.jpa.hibernate.ddl-auto=create`; el archivo se ejecuta en cada arranque. |
| Datos mínimos de la Tabla 14 | 2 sedes, 6 salas (1 inactiva, con equipamiento), 4 equipamientos, 3 servicios, 3 planes, 5 miembros (1 suspendido), 4 usuarios (ADMIN, RECEPTIONIST y 2 MEMBER vinculados) y 15 reservas en los cuatro estados, varias con servicios. |
| Sentencias y BCrypt en `import.sql` | Una sentencia por línea, terminadas en `;`, en orden de claves foráneas y con contraseñas BCrypt. |
| Módulo 01 | DTO como `record`, `Optional`, streams, inyección por constructor y Actuator. |
| Módulo 02 | Servicios interfaz + implementación, `@Configuration` con `Clock` y `PasswordEncoder`, `@Value`, `@Primary` y `@PostConstruct` de validación. |
| Módulo 03 | Entidades JPA y repositorios con consultas derivadas. |
| Módulo 04 | Relaciones con lado dueño, `LAZY` en colecciones, `cascade`, `orphanRemoval`, `import.sql` y `@EntityGraph` para evitar N+1. |
| Módulo 05 | Capas `presentation`, `business`, `persistence`; `@Valid` en entradas; DTO de salida; `@Transactional` en escrituras. |
| Módulo 06 | Swagger UI con grupos, descripciones, ejemplos, errores y `Authorize`; `openapi.json` exportado. |
| Módulo 07 | Excepciones propias, `@RestControllerAdvice` y cuerpo único; las reglas de negocio no responden `500`. |
| Módulo 08 | Seguridad stateless con JWT, BCrypt, roles/propietario con `@PreAuthorize` y `401`/`403` con cuerpo uniforme. Basic Auth fue el paso intermedio del módulo; la cadena final solo acepta JWT. |

---

## 8. Sección 7 — Escenarios de aceptación

Los 14 escenarios de la Tabla 16 están cubiertos por JUnit y por la colección de Postman/Newman:

| # | Escenario | Evidencia |
| :--- | :--- | :--- |
| 1 | Reserva con 2 servicios | `201` y costo calculado |
| 2 | Cruce de horario | `409 RN-01` |
| 3 | Fin que coincide con otro inicio | `201` |
| 4 | 45 min o fuera de horario | `409` |
| 5 | Cancelación con 30 h | `200`, cargo `0` |
| 6 | Cancelación con 5 h | `200`, cargo 50 % |
| 7 | Cancelación con 1 h | `409 RN-08`; la colección usa una sede 24 h para que el resultado no dependa de la hora de ejecución |
| 8 | Confirmar cancelada | `409 RN-09` |
| 9 | Miembro consulta reserva ajena | `403` |
| 10 | Sin token o token alterado | `401` |
| 11 | Eliminar sala con reservas | `409 RN-12` |
| 12 | Sede sin nombre | `400` |
| 13 | Dos solicitudes simultáneas | Una `201` y otra `409` |
| 14 | Miembros suspendidos | `200` solo suspendidos |

La colección `docs/coworkhub.postman_collection.json` se ejecutó completa con Newman: **28 peticiones, 56 aserciones, 0 fallos**.

---

## 9. Sección 8 — Entregables

| Entregable | Estado |
| :--- | :--- |
| Repositorio con un commit por fase | Commits `0f41c80` (fase 1), `d0d7611` (fase 2), `83fe1bb` (fase 3), `21bb942` (fase 4), `b5db1c5` (fase 5) y `571b3b7` (primera auditoría). La revisión final se consolidó en el commit de cierre de la entrega. |
| `src/main/resources/import.sql` | Presente y conforme a la Tabla 14. |
| Colección de Postman/Insomnia con los 14 escenarios | `docs/coworkhub.postman_collection.json`. |
| `docs/openapi.json` | Exportado desde `/v3/api-docs`, 25 rutas y 44 operaciones. |
| `docs/diseno.md` | Análisis y diseño: alcance, actores, casos de uso, glosario, modelo entidad-relación, estados, trazabilidad y decisiones. |
| `README.md` | Nombre, descripción, autor, tecnologías, requisitos, MySQL instalado o Docker, variables de entorno, ejecución, usuarios de prueba, roles y Swagger UI. |

---

## 10. Sección 9 — Criterios de evaluación

| Criterio | Cobertura en el proyecto |
| :--- | :--- |
| Modelo JPA (20 %) | Nueve entidades, relaciones, enumeraciones, repositorios y `import.sql`. |
| Reglas de negocio (30 %) | RN-01 a RN-13 con servicios transaccionales y pruebas dedicadas. |
| Arquitectura y calidad (15 %) | Separación en capas, DTO, interfaces de servicio, inyección por constructor, configuración centralizada, `@EntityGraph` para evitar N+1 e índices compuestos para las consultas de solapamiento y disponibilidad. |
| Excepciones y códigos HTTP (10 %) | Excepciones propias, `@RestControllerAdvice` y cuerpo uniforme. |
| Seguridad (15 %) | JWT stateless, BCrypt, roles y propietario con `@PreAuthorize`, `401`/`403`. |
| Swagger, README y pruebas (10 %) | Swagger agrupado, OpenAPI exportado, README completo, 40 pruebas JUnit y colección Newman. |

---

## 11. Evidencias de verificación

| Comprobación | Resultado |
| :--- | :--- |
| `./mvnw test` | 40 pruebas, 0 fallos, 0 errores (`CoWorkHubApplicationTests` 1, `AcceptanceScenariosTest` 21, `BookingConcurrencyTest` 2, `LiteralComplianceAuditTest` 10, `SecurityAuditTest` 6). |
| `GET /actuator/health` | `{"status":"UP"}` |
| `GET /v3/api-docs` | `200`, 25 rutas y 44 operaciones; `docs/openapi.json` regenerado. |
| `GET /` | `200 text/html` |
| `GET /css/styles.css` y `/js/app.js` | `200` con el tipo correcto. |
| `GET /doc/swagger-ui.html` | Redirección a la UI y `200 text/html` final. |
| Login `admin/admin123` | `200`, rol `ADMIN`. |
| Login `recepcion/recepcion123` | `200`, rol `RECEPTIONIST`. |
| Login `ana/ana123` | `200`, rol `MEMBER`, `miembroId=1`. |
| Login `carlos/carlos123` | `200`, rol `MEMBER`, `miembroId=2`. |
| Newman | 28 peticiones, 56 aserciones, 0 fallos. |

---

## 12. Notas de interpretación

* RN-11 se aplicó como lista cerrada: solo son únicos los campos que enumera. Por eso el nombre de la sede puede repetirse.
* Los límites de longitud de los DTO coinciden con las columnas de la base de datos y no contradicen el enunciado; protegen el almacenamiento.
* Las validaciones de capacidad y cantidad mínimas son reglas de dominio coherentes con «asistentes» y «cantidad»; el enunciado no fija un valor explícito para ellas.
* La colección de Newman modifica la base de desarrollo; reiniciar la aplicación con `ddl-auto=create` restaura `import.sql`.
* La colección crea datos aislados por corrida (plan, miembro, sede 24 h y sala) para que los 14 escenarios sean repetibles y el escenario 7 no dependa de la hora real.
* Basic Auth se implementó como paso intermedio del módulo 08; la entrega final mantiene únicamente JWT stateless. RF-12 exige JWT en los endpoints protegidos, por lo que no se habilita el acceso con credenciales básicas.
