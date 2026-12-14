# Análisis y diseño — CoWorkHub

**Proyecto:** aplicación web de gestión de una red de coworking.
**Fuente funcional:** [`proyecto_final_spring_boot_r2_coworkhub.md`](../proyecto_final_spring_boot_r2_coworkhub.md).
**Documentos relacionados:** [`README.md`](../README.md), [`auditoria-cumplimiento.md`](auditoria-cumplimiento.md), [`openapi.json`](openapi.json) y [`coworkhub.postman_collection.json`](coworkhub.postman_collection.json).

Este documento reúne el análisis y el diseño del sistema: alcance, actores, casos de uso, glosario, modelo entidad-relación, máquina de estados, reglas de negocio, trazabilidad y decisiones de diseño. Su objetivo es que cada requisito del enunciado pueda rastrearse hasta un endpoint, una clase y una prueba.

---

## 1. Objetivo y alcance

### 1.1 Objetivo

Construir una API REST y una interfaz web para administrar miembros, sedes, salas, equipamiento, servicios adicionales, planes de membresía y reservas de una red de coworking. El sistema debe impedir reservas duplicadas, controlar las horas mensuales de cada plan, aplicar una regla uniforme de cancelación y garantizar que cada usuario acceda solo a lo que le corresponde según su rol y la propiedad del recurso.

### 1.2 Alcance incluido

- Autenticación con usuario y contraseña, JWT stateless de 60 minutos y perfil del usuario autenticado.
- CRUD de catálogos: sedes, salas con equipamiento, equipamiento, servicios adicionales y planes de membresía.
- Registro de miembros junto con su cuenta `MEMBER`, consulta, listado con filtros, actualización, suspensión, reactivación y eliminación.
- Consulta de disponibilidad por sede, fecha, rango horario, capacidad mínima y equipamiento.
- Creación, consulta, listado, modificación de servicios, confirmación, cancelación y finalización de reservas.
- Cálculo de costos por horas incluidas, excedentes con descuento, servicios adicionales y cargos por cancelación.
- Consumo mensual por miembro: horas incluidas, usadas, restantes y excedentes.
- Frontend SPA en HTML, CSS y JavaScript servido por el propio backend.
- Documentación Swagger/OpenAPI, colección Postman/Newman y pruebas automatizadas.

### 1.3 Fuera de alcance

- Cobros reales, pasarelas de pago, facturación electrónica o gestión contable.
- Notificaciones por correo, SMS o mensajería.
- Recuperación de contraseña, refresh tokens, MFA o gestión de sesiones persistidas.
- Multi-tenant, multi-moneda o soporte multi-zona horaria.
- Reportería avanzada, exportación de datos a Excel/PDF o dashboards analíticos.
- Carga de archivos, imágenes de salas o firma digital de contratos.
- Eliminación lógica (*soft delete*), auditoría histórica de cambios y versionado de registros.
- Paginación de listados: el enunciado no la exige y el volumen esperado es de decenas o cientos de registros.
- Aplicación móvil o frontend con framework: se usa JavaScript ES Modules sin dependencias externas.

### 1.4 Supuestos

1. El trabajo es individual y se evalúa contra el enunciado indicado.
2. Las fechas y horas de negocio son locales del servidor; no se modelan zonas horarias por sede.
3. La moneda es única y los importes se manejan con `BigDecimal`, escala 2 y redondeo `HALF_UP`.
4. El mes de consumo es el mes calendario de la fecha de inicio de la reserva.
5. Las reservas `PENDING`, `CONFIRMED` y `COMPLETED` consumen horas; las `CANCELLED` no consumen y liberan las horas del plan.
6. El límite `maxActiveBookings` cuenta reservas `PENDING` y `CONFIRMED` cuyo fin es posterior al instante actual.
7. Un miembro puede existir sin cuenta de usuario; en ese caso un `ADMIN` o `RECEPTIONIST` reserva a su nombre.
8. Los empleados (`ADMIN` y `RECEPTIONIST`) tienen cuenta, pero no plan, no consumen horas y no reservan a su nombre.
9. El nombre de la sede no es único porque RN-11 enumera de forma cerrada los campos únicos; el nombre de la sala sí es único dentro de su sede.
10. La concurrencia se resuelve en la base de datos con bloqueos pesimistas y aislamiento `READ_COMMITTED`; no se implementa una cola distribuida.
11. El secreto JWT tiene un valor por defecto solo para desarrollo y se reemplaza por variable de entorno en producción.
12. El frontend consume la API desde el mismo origen; CORS queda abierto para facilitar el desarrollo local.

---

## 2. Actores y roles

| Actor | Descripción | Puede hacer | No puede hacer |
| :--- | :--- | :--- | :--- |
| `ADMIN` | Empleado con control total del sistema. | Crear, consultar, actualizar y eliminar catálogos; gestionar miembros, cuentas y reservas; confirmar, cancelar y completar reservas. | No tiene plan ni consume horas. No reserva a su nombre. |
| `RECEPTIONIST` | Empleado de recepción. | Gestionar miembros y todas las reservas; consultar catálogos y disponibilidad. | No crea, modifica ni elimina catálogos. No reserva a su nombre ni consume horas. |
| `MEMBER` | Cliente del coworking con plan de membresía. | Consultar catálogos y disponibilidad; crear, consultar, modificar servicios y cancelar **solo sus** reservas; consultar **solo su** consumo. | No accede a datos de otros miembros. No confirma ni completa reservas. No modifica catálogos. |
| Sistema / cliente HTTP | Postman, Newman, Swagger UI, curl o el frontend. | Consumir endpoints públicos o autenticados. | No puede saltarse las reglas de negocio ni los permisos. |

### 2.1 Matriz de permisos

| Recurso / operación | `ADMIN` | `RECEPTIONIST` | `MEMBER` | Público |
| :--- | :---: | :---: | :---: | :---: |
| `POST /auth/login` | Sí | Sí | Sí | Sí |
| `GET /auth/perfil` | Sí | Sí | Sí | No |
| Catálogos: `GET` | Sí | Sí | Sí | No |
| Catálogos: `POST`, `PUT`, `DELETE` | Sí | No | No | No |
| Miembros: listar, crear, actualizar, suspender, activar, eliminar | Sí | Sí | No | No |
| Miembro: consultar uno / consumo | Sí | Sí | Solo el propio | No |
| Disponibilidad: `GET` | Sí | Sí | Sí | No |
| Reservas: crear | Cualquier miembro | Cualquier miembro | Solo a su nombre | No |
| Reservas: consultar / listar | Todas | Todas | Solo las propias | No |
| Reservas: agregar/quitar servicios y cancelar | Todas | Todas | Solo las propias | No |
| Reservas: confirmar / completar | Sí | Sí | No | No |
| `GET /actuator/health` | Sí | Sí | Sí | Sí |
| Swagger UI y `/v3/api-docs` | Sí | Sí | Sí | Sí |

---

## 3. Casos de uso

### 3.1 Catálogo de casos de uso

| ID | Caso de uso | Actores | RF / RN | Endpoint(s) | Resultado esperado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| CU-01 | Iniciar sesión | Todos | RF-11 | `POST /auth/login` | `200` con JWT de 60 minutos, rol y `miembroId` cuando aplica. |
| CU-02 | Consultar perfil | Autenticado | RF-14 | `GET /auth/perfil` | Usuario, rol y `miembroId`. |
| CU-03 | Gestionar sedes | `ADMIN` escribe; todos leen | RF-01, RN-11, RN-12 | `/api/sedes` | CRUD de sedes; no se elimina una sede con salas. |
| CU-04 | Gestionar salas y su equipamiento | `ADMIN` escribe; todos leen | RF-01, RN-11, RN-12 | `/api/salas` | CRUD de salas; nombre único por sede; no se elimina una sala con reservas. |
| CU-05 | Gestionar equipamiento | `ADMIN` escribe; todos leen | RF-01, RN-11, RN-12 | `/api/equipamientos` | CRUD; no se elimina equipamiento asignado a una sala. |
| CU-06 | Gestionar servicios adicionales | `ADMIN` escribe; todos leen | RF-01, RN-11, RN-12 | `/api/servicios-adicionales` | CRUD; no se elimina un servicio usado en reservas. |
| CU-07 | Gestionar planes de membresía | `ADMIN` escribe; todos leen | RF-01, RN-11, RN-12 | `/api/planes` | CRUD; no se elimina un plan con miembros. |
| CU-08 | Registrar miembro y su cuenta | `ADMIN`, `RECEPTIONIST` | RF-02, RN-11 | `POST /api/miembros` | Crea `Member` y `UserAccount` `MEMBER` en una transacción; devuelve `201`. |
| CU-09 | Consultar y listar miembros | `ADMIN`, `RECEPTIONIST`; `MEMBER` solo el propio | RF-02 | `GET /api/miembros`, `GET /api/miembros/{id}` | Listado con filtros `nombre` y `estado`; consulta individual. |
| CU-10 | Actualizar miembro | `ADMIN`, `RECEPTIONIST` | RF-02, RN-11 | `PUT /api/miembros/{id}` | Actualiza nombre, email y plan; email único. |
| CU-11 | Suspender y reactivar miembro | `ADMIN`, `RECEPTIONIST` | RF-02, RN-05 | `PATCH /api/miembros/{id}/suspender`, `.../activar` | Cambia `ACTIVE`/`SUSPENDED`; un suspendido no reserva. |
| CU-12 | Eliminar miembro | `ADMIN`, `RECEPTIONIST` | RF-02, RN-12 | `DELETE /api/miembros/{id}` | Elimina miembro y su cuenta si no tiene reservas; `200` sin cuerpo. |
| CU-13 | Consultar disponibilidad | Autenticado | RF-03 | `GET /api/disponibilidad` | Salas activas libres en sede, fecha y rango, con filtros opcionales. |
| CU-14 | Crear reserva | `ADMIN`, `RECEPTIONIST`, `MEMBER` solo a su nombre | RF-04, RN-01 a RN-07 | `POST /api/reservas` | `201` con costos calculados y servicios aplicados. |
| CU-15 | Consultar y listar reservas | Todos según propiedad | RF-05 | `GET /api/reservas`, `GET /api/reservas/{id}` | Filtros por miembro, sala+fecha o estado. |
| CU-16 | Agregar o quitar servicios | Todos según propiedad | RF-06, RN-10 | `POST /api/reservas/{id}/servicios`, `DELETE /api/reservas/{id}/servicios/{servicioId}` | Solo en `PENDING`; recalcula costos. |
| CU-17 | Confirmar reserva | `ADMIN`, `RECEPTIONIST` | RF-07, RN-09 | `POST /api/reservas/{id}/confirmar` | `PENDING → CONFIRMED`. |
| CU-18 | Cancelar reserva | Todos según propiedad | RF-08, RN-08, RN-09 | `POST /api/reservas/{id}/cancelar` | `200` con `cancellationFee`; libera horas. |
| CU-19 | Completar reserva | `ADMIN`, `RECEPTIONIST` | RF-09, RN-09 | `POST /api/reservas/{id}/completar` | `CONFIRMED → COMPLETED`. |
| CU-20 | Consultar consumo mensual | `ADMIN`, `RECEPTIONIST`; `MEMBER` solo el propio | RF-10 | `GET /api/miembros/{id}/consumo?mes=yyyy-MM` | Horas incluidas, usadas, restantes y excedentes. |
| CU-21 | Verificar salud del servicio | Público | RF-15 | `GET /actuator/health` | `{"status":"UP"}`. |
| CU-22 | Consultar documentación | Público | RF-13 | `/doc/swagger-ui.html`, `/v3/api-docs` | Swagger UI y OpenAPI. |

### 3.2 Flujo principal: crear reserva (CU-14)

1. El cliente envía `POST /api/reservas` con `roomId`, `memberId`, `startTime`, `endTime`, `attendees` y servicios opcionales.
2. El filtro JWT valida el token y carga el `AuthenticatedUser`.
3. `@PreAuthorize` comprueba el rol y, si es `MEMBER`, que `memberId` sea el propio o venga vacío.
4. El controlador resuelve el `memberId` efectivo y valida el DTO con `@Valid`.
5. `BookingServiceImpl.create` valida RN-02 (mismo día, 30 min–8 h, múltiplos de 30 min) y RN-03 (futura y con al menos 1 h de anticipación).
6. Se bloquea la sala con `SELECT ... FOR UPDATE` para serializar solicitudes concurrentes sobre la misma sala.
7. Se valida el horario de la sede (RN-03), que la sala esté activa y que los asistentes no superen la capacidad (RN-04).
8. Se bloquea el miembro con `SELECT ... FOR UPDATE` para proteger RN-06 y el cálculo de horas.
9. Se valida que el miembro esté `ACTIVE` (RN-05) y que no haya alcanzado `maxActiveBookings` (RN-06).
10. Se comprueba que no exista otra reserva `PENDING`/`CONFIRMED` que se cruce (RN-01).
11. Se crean la reserva y sus `BookingItem`, guardando `appliedUnitPrice` como precio vigente (RN-07).
12. Se recalculan `roomCost`, `servicesCost` y `totalCost`; se persiste y se devuelve `201` con el DTO de salida.
13. Cualquier fallo de negocio se traduce al cuerpo uniforme con `409` y el código de la regla; los datos inválidos devuelven `400`.

### 3.3 Flujo principal: cancelar reserva (CU-18)

1. El cliente envía `POST /api/reservas/{id}/cancelar`.
2. Se valida el token y la propiedad del recurso (o rol `ADMIN`/`RECEPTIONIST`).
3. Se carga la reserva con sus detalles; si no existe, `404`.
4. Si el estado no es `PENDING` ni `CONFIRMED`, se devuelve `409 RN-09`.
5. Se obtiene el instante actual desde el bean `Clock`.
6. Si faltan menos de 2 h o la reserva ya empezó, se devuelve `409 RN-08`.
7. Si faltan entre 2 h y 24 h, `cancellationFee = roomCost × 0,50`.
8. Si faltan 24 h o más, `cancellationFee = 0`.
9. La reserva pasa a `CANCELLED`; al excluirse de los estados facturables, sus horas vuelven a estar disponibles para el plan.
10. Se devuelve `200` con el DTO de la reserva y el cargo calculado.

### 3.4 Flujo principal: consultar consumo (CU-20)

1. El cliente consulta `GET /api/miembros/{id}/consumo?mes=yyyy-MM`.
2. Se valida el token, el rol y, para `MEMBER`, que el `id` sea el propio.
3. Si el miembro no existe, `404`; si el mes no tiene formato `yyyy-MM`, `400`.
4. Se obtienen las reservas `PENDING`, `CONFIRMED` y `COMPLETED` del miembro cuyo inicio cae en el mes.
5. Se suman los minutos y se convierten a horas con dos decimales.
6. Se calculan horas incluidas del plan, usadas, restantes (`max(incluidas − usadas, 0)`) y excedentes (`max(usadas − incluidas, 0)`).

---

## 4. Glosario

| Término | Definición |
| :--- | :--- |
| **ADMIN** | Rol con control total; único que escribe catálogos. |
| **BCrypt** | Algoritmo de hash con sal usado para almacenar contraseñas; nunca se guardan en texto plano. |
| **Booking / Reserva** | Uso de una sala por un miembro en un rango horario, con asistentes, servicios y costos. |
| **BookingItem** | Detalle de un servicio adicional dentro de una reserva; guarda cantidad y precio aplicado. |
| **Cargo por cancelación** | Importe que se cobra al cancelar: 0 % con ≥24 h, 50 % del costo de sala entre 24 h y 2 h, y cancelación prohibida con <2 h. |
| **Catálogo** | Datos maestros del sistema: sedes, salas, equipamiento, servicios adicionales y planes. |
| **Clock** | Bean que encapsula el reloj del sistema para poder fijar la hora en pruebas. |
| **Consumo mensual** | Horas incluidas, usadas, restantes y excedentes de un miembro en un mes calendario. |
| **DTO** | Objeto de transferencia de datos; en este proyecto se implementa como `record` y nunca se exponen entidades. |
| **Equipamiento** | Recurso físico asignable a salas (proyector, pizarra, videoconferencia, monitor). |
| **Excedente** | Horas usadas por encima de las incluidas en el plan; se cobran con descuento. |
| **Horas incluidas** | Horas mensuales que el plan cubre sin costo adicional. |
| **JWT** | Token firmado que identifica al usuario y su rol; vence a los 60 minutos. |
| **Miembro** | Cliente del coworking con plan, documento, email y estado; puede tener o no cuenta de usuario. |
| **Overage discount** | Porcentaje de descuento aplicado al precio de las horas excedentes. |
| **PENDING** | Reserva creada pero todavía no confirmada; permite modificar servicios. |
| **CONFIRMED** | Reserva confirmada por un empleado; ya no admite cambios de servicios. |
| **COMPLETED** | Reserva finalizada; consume horas y conserva sus costos. |
| **CANCELLED** | Reserva cancelada; no consume horas y registra el cargo si corresponde. |
| **Plan de membresía** | Contrato que define horas incluidas, descuento por excedente y máximo de reservas activas. |
| **RECEPTIONIST** | Empleado que gestiona miembros y reservas, sin modificar catálogos. |
| **Sala** | Espacio reservable de una sede, con tipo, capacidad, tarifa y equipamiento. |
| **Sede / Location** | Ubicación física del coworking con horario de apertura y cierre. |
| **Servicio adicional** | Prestación extra contratable en una reserva (catering, grabación, soporte). |
| **Solapamiento** | Cruce real entre dos rangos horarios; si un rango termina justo cuando empieza otro, no hay solapamiento. |
| **RN** | Regla de negocio numerada del enunciado. |
| **RF** | Requisito funcional numerado del enunciado. |
| **Bloqueo pesimista** | `SELECT ... FOR UPDATE` que serializa el acceso concurrente a una sala o a un miembro. |
| **N+1** | Problema de rendimiento que ejecuta una consulta por cada relación; se evita con `@EntityGraph`. |

---

## 5. Modelo de datos

### 5.1 Diagrama entidad-relación

```mermaid
erDiagram
    LOCATIONS {
        bigint id PK
        varchar name
        varchar city
        varchar address
        time opening_time
        time closing_time
    }

    ROOMS {
        bigint id PK
        varchar name
        varchar type
        int capacity
        decimal hourly_rate
        boolean active
        bigint location_id FK
    }

    EQUIPMENT {
        bigint id PK
        varchar name UK
    }

    ROOM_EQUIPMENT {
        bigint room_id PK,FK
        bigint equipment_id PK,FK
    }

    MEMBERSHIP_PLANS {
        bigint id PK
        varchar name UK
        int included_hours_per_month
        decimal overage_discount
        int max_active_bookings
    }

    MEMBERS {
        bigint id PK
        varchar document_number UK
        varchar full_name
        varchar email UK
        varchar status
        bigint membership_plan_id FK
        bigint user_account_id FK,UK
    }

    USER_ACCOUNTS {
        bigint id PK
        varchar username UK
        varchar password
        varchar role
    }

    BOOKINGS {
        bigint id PK
        datetime start_time
        datetime end_time
        int attendees
        varchar status
        decimal room_cost
        decimal services_cost
        decimal total_cost
        decimal cancellation_fee
        bigint room_id FK
        bigint member_id FK
    }

    ADDITIONAL_SERVICES {
        bigint id PK
        varchar name UK
        decimal unit_price
    }

    BOOKING_ITEMS {
        bigint id PK
        int quantity
        decimal applied_unit_price
        bigint booking_id FK
        bigint additional_service_id FK
    }

    LOCATIONS ||--o{ ROOMS : contiene
    ROOMS }o--o{ EQUIPMENT : "se equipa con"
    MEMBERSHIP_PLANS ||--o{ MEMBERS : asigna
    MEMBERS ||--o| USER_ACCOUNTS : "tiene cuenta"
    ROOMS ||--o{ BOOKINGS : recibe
    MEMBERS ||--o{ BOOKINGS : realiza
    BOOKINGS ||--o{ BOOKING_ITEMS : incluye
    ADDITIONAL_SERVICES ||--o{ BOOKING_ITEMS : "se cobra en"
```

### 5.2 Entidades, atributos y restricciones

| Entidad / tabla | Atributos principales | Restricciones |
| :--- | :--- | :--- |
| `Location` / `locations` | `id`, `name`, `city`, `address`, `openingTime`, `closingTime` | PK `id`; todos los campos `NOT NULL`; `name` hasta 120, `city` 80, `address` 200. El nombre no es único. |
| `Room` / `rooms` | `id`, `name`, `type`, `capacity`, `hourlyRate`, `active`, `locationId` | PK `id`; `location_id` FK `NOT NULL`; `hourly_rate` `DECIMAL(10,2)`; `capacity ≥ 1` en DTO; único `(location_id, name)`. |
| `Equipment` / `equipment` | `id`, `name` | PK `id`; `name` único, hasta 100. |
| `room_equipment` | `room_id`, `equipment_id` | PK compuesta; FKs a `rooms` y `equipment`. |
| `MembershipPlan` / `membership_plans` | `id`, `name`, `includedHoursPerMonth`, `overageDiscount`, `maxActiveBookings` | PK `id`; `name` único; `overage_discount` `DECIMAL(5,2)` entre 0 y 100. |
| `Member` / `members` | `id`, `documentNumber`, `fullName`, `email`, `status`, `membershipPlanId`, `userAccountId` | PK `id`; `document_number` y `email` únicos; `membership_plan_id` FK `NOT NULL`; `user_account_id` FK único y nullable. |
| `UserAccount` / `user_accounts` | `id`, `username`, `password`, `role` | PK `id`; `username` único; `password` BCrypt hasta 120; `role` enum en texto. |
| `Booking` / `bookings` | `id`, `startTime`, `endTime`, `attendees`, `status`, `roomCost`, `servicesCost`, `totalCost`, `cancellationFee`, `roomId`, `memberId` | PK `id`; FKs `NOT NULL`; importes `DECIMAL(10,2)`; índices por sala/estado/tiempo y por miembro/estado/tiempo. |
| `AdditionalService` / `additional_services` | `id`, `name`, `unitPrice` | PK `id`; `name` único; `unit_price` `DECIMAL(10,2)`. |
| `BookingItem` / `booking_items` | `id`, `quantity`, `appliedUnitPrice`, `bookingId`, `additionalServiceId` | PK `id`; FKs `NOT NULL`; `applied_unit_price` congela el precio del servicio al agregarlo. |

### 5.3 Relaciones y configuración JPA

| Relación | Anotación | Lado dueño | `fetch` | `cascade` / `orphanRemoval` |
| :--- | :--- | :--- | :--- | :--- |
| `Location 1 → N Room` | `@OneToMany(mappedBy = "location")` | `Room.location` | `LAZY` | No |
| `Room N ↔ N Equipment` | `@ManyToMany` + `@JoinTable(name = "room_equipment")` | `Room.equipment` | `LAZY` | No |
| `MembershipPlan 1 → N Member` | `@OneToMany(mappedBy = "membershipPlan")` | `Member.membershipPlan` | `LAZY` | No |
| `Member 1 ↔ 1 UserAccount` | `@OneToOne` en `Member` y `mappedBy` en `UserAccount` | `Member.userAccount` | `LAZY` | `CascadeType.ALL` + `orphanRemoval = true` |
| `Booking N → 1 Room` | `@ManyToOne` | `Booking.room` | `LAZY` | No |
| `Booking N → 1 Member` | `@ManyToOne` | `Booking.member` | `LAZY` | No |
| `Booking 1 → N BookingItem` | `@OneToMany(mappedBy = "booking")` | `Booking.items` | `LAZY` | `CascadeType.ALL` + `orphanRemoval = true` |
| `AdditionalService 1 → N BookingItem` | `@ManyToOne` | `BookingItem.additionalService` | `LAZY` | No |

Otras decisiones de persistencia:

- `@GeneratedValue(strategy = GenerationType.IDENTITY)` en todas las entidades.
- `@Enumerated(EnumType.STRING)` para `RoomType`, `MemberStatus`, `BookingStatus` y `Role`; así la base guarda nombres legibles y estables.
- `@Column(name = "...")` explícito para fijar los nombres en `snake_case` que espera `import.sql`.
- `@EntityGraph` en los repositorios de salas, miembros y reservas para cargar relaciones en una sola consulta y evitar N+1.
- `@Lock(LockModeType.PESSIMISTIC_WRITE)` en `RoomRepository.findByIdForUpdate` y `MemberRepository.findByIdForUpdate` para RN-01, RN-06 y RN-07 bajo concurrencia.
- Índices explícitos: `idx_bookings_room_status_time`, `idx_bookings_member_status_time`, `idx_rooms_location_active`, `idx_members_status` e `idx_members_full_name`.
- No hay borrado en cascada desde catálogos: RN-12 se valida en los servicios antes de eliminar, para no perder reservas ni datos históricos.

### 5.4 Enumeraciones

| Enumeración | Valores | Uso |
| :--- | :--- | :--- |
| `RoomType` | `MEETING_ROOM`, `PRIVATE_OFFICE`, `DESK` | Tipo de sala. |
| `MemberStatus` | `ACTIVE`, `SUSPENDED` | Estado del miembro; solo `ACTIVE` reserva. |
| `BookingStatus` | `PENDING`, `CONFIRMED`, `COMPLETED`, `CANCELLED` | Ciclo de vida de la reserva. |
| `Role` | `ADMIN`, `RECEPTIONIST`, `MEMBER` | Rol de la cuenta. |

### 5.5 Datos de prueba

`src/main/resources/import.sql` se ejecuta en cada arranque con `spring.jpa.hibernate.ddl-auto=create` y carga:

| Datos | Cantidad |
| :--- | ---: |
| Sedes | 2 |
| Salas | 6 (1 inactiva, todas con equipamiento) |
| Equipamiento | 4 |
| Servicios adicionales | 3 |
| Planes | 3 |
| Miembros | 5 (1 suspendido) |
| Usuarios | 4 (`ADMIN`, `RECEPTIONIST` y 2 `MEMBER` vinculados) |
| Reservas | 15 en los cuatro estados |
| Ítems de reserva | 11, distribuidos en reservas con servicios |

Las fechas se calculan con `CURDATE() ± INTERVAL n DAY` para que las reservas futuras sigan siendo futuras en cada ejecución. Las contraseñas están codificadas con BCrypt.

---

## 6. Máquina de estados de la reserva

```mermaid
stateDiagram-v2
    [*] --> PENDING : POST /api/reservas
    PENDING --> CONFIRMED : POST /api/reservas/{id}/confirmar
    CONFIRMED --> COMPLETED : POST /api/reservas/{id}/completar
    PENDING --> CANCELLED : POST /api/reservas/{id}/cancelar (RN-08)
    CONFIRMED --> CANCELLED : POST /api/reservas/{id}/cancelar (RN-08)
    COMPLETED --> [*]
    CANCELLED --> [*]
```

Reglas asociadas:

- Confirmar solo desde `PENDING`.
- Completar solo desde `CONFIRMED`.
- Cancelar solo desde `PENDING` o `CONFIRMED`.
- Cualquier otra transición devuelve `409 RN-09`.
- Los servicios solo se agregan o quitan mientras la reserva está `PENDING` (`409 RN-10` en otro estado).
- Una reserva `CANCELLED` no consume horas; una `COMPLETED` sí.

---

## 7. Reglas de negocio y su implementación

| Regla | Implementación | Pruebas / evidencia |
| :--- | :--- | :--- |
| **RN-01** | `BookingRepository.existsOverlappingBooking` (`startTime < otroFin AND endTime > otroInicio`) + bloqueo pesimista de sala en `RoomRepository.findByIdForUpdate`. | Escenarios 2, 3 y 13; `BookingConcurrencyTest`. |
| **RN-02** | `BookingServiceImpl.validateTemporalRules`: mismo día, 30 min–8 h, múltiplo de 30 min, segundos/nanos en cero. | Escenario 4; `AcceptanceScenariosTest`. |
| **RN-03** | `validateTemporalRules` (futura y ≥60 min) + `validateLocationSchedule` (apertura/cierre). | Escenario 4. |
| **RN-04** | `validateRoomAndCapacity`: sala activa y `attendees ≤ capacity`. | `inactiveRoomAndCapacityAreEnforced`. |
| **RN-05** | `validateMemberEligibility`: `status == ACTIVE`. | `suspendedMemberCannotBook`. |
| **RN-06** | `countByMemberIdAndStatusInAndEndTimeAfter` + bloqueo pesimista del miembro. | `maxActiveBookingsIsEnforced`; `simultaneousBookingsForSameMemberRespectPlanLimit`. |
| **RN-07** | `recalculateCosts`, `recalculateServicesAndTotal` y `DiscountedOverageRateCalculator`. | Escenario 1; `monthlyConsumptionIsCalculated`. |
| **RN-08** | `BookingServiceImpl.cancel`: 0 % ≥24 h, 50 % `roomCost` entre 2 h y 24 h, `409` con <2 h. | Escenarios 5, 6 y 7. |
| **RN-09** | `confirm`, `cancel` y `complete` con validación estricta de estado. | Escenario 8; `SecurityAuditTest`. |
| **RN-10** | `addService` y `removeService` exigen `PENDING`. | `servicesOnlyChangeWhilePending`. |
| **RN-11** | Validaciones de duplicados en servicios + restricciones `UNIQUE` en entidades. | `duplicateRulesReturnConflictExceptLocationName`; `locationNamesAreNotGloballyUnique`. |
| **RN-12** | Validaciones previas en todos los `delete` de catálogos y miembros. | Escenario 11; `deleteRulesAreEnforced`. |
| **RN-13** | `@PreAuthorize` + `AuthorizationServiceImpl` (rol, propiedad y filtro efectivo). | Escenario 9; `memberCannotOperateOnAnotherMembersData`; `SecurityAuditTest`. |

---

## 8. Trazabilidad de requisitos funcionales

| RF | Endpoint(s) | Capa de negocio | Prueba / evidencia |
| :--- | :--- | :--- | :--- |
| RF-01 | `/api/sedes`, `/api/salas`, `/api/equipamientos`, `/api/servicios-adicionales`, `/api/planes` | `LocationServiceImpl`, `RoomServiceImpl`, `EquipmentServiceImpl`, `AdditionalServiceCatalogServiceImpl`, `MembershipPlanServiceImpl` | `onlyAdminCanWriteCatalogs`, `duplicateRulesReturnConflictExceptLocationName`, `deleteRulesAreEnforced`. |
| RF-02 | `/api/miembros` y subrutas | `MemberServiceImpl` | `specPermittedEdgeValuesAreAccepted`, `deletingMemberWithoutBookingsRemovesItsAccount`, `scenario14_filterSuspendedMembers`. |
| RF-03 | `GET /api/disponibilidad` | `AvailabilityServiceImpl` | `availabilityExcludesOccupiedRooms`. |
| RF-04 | `POST /api/reservas` | `BookingServiceImpl.create` | Escenario 1. |
| RF-05 | `GET /api/reservas`, `GET /api/reservas/{id}` | `BookingServiceImpl.findById` / `findFiltered` | Escenario 9; pruebas de permisos. |
| RF-06 | `POST/DELETE /api/reservas/{id}/servicios` | `BookingServiceImpl.addService` / `removeService` | `servicesOnlyChangeWhilePending`. |
| RF-07 | `POST /api/reservas/{id}/confirmar` | `BookingServiceImpl.confirm` | Escenario 8 (transición inválida); flujo feliz en la colección Postman. |
| RF-08 | `POST /api/reservas/{id}/cancelar` | `BookingServiceImpl.cancel` | Escenarios 5, 6 y 7. |
| RF-09 | `POST /api/reservas/{id}/completar` | `BookingServiceImpl.complete` | `SecurityAuditTest` (permisos); flujo feliz verificado en ejecución. |
| RF-10 | `GET /api/miembros/{id}/consumo` | `MemberServiceImpl.getMonthlyConsumption` | `monthlyConsumptionIsCalculated`. |
| RF-11 | `POST /auth/login` | `AuthServiceImpl.login`, `JwtService` | `loginAndProfileWork`; comprobación de 3600 s. |
| RF-12 | Todos los endpoints protegidos | `SecurityConfig`, `JwtAuthenticationFilter`, `@PreAuthorize` | Escenario 10; `SecurityAuditTest`. |
| RF-13 | `/doc/swagger-ui.html`, `/v3/api-docs` | `OpenApiConfig`, anotaciones de controladores | `docs/openapi.json` (25 rutas, 44 operaciones). |
| RF-14 | `GET /auth/perfil` | `AuthServiceImpl.getProfile` | `loginAndProfileWork`. |
| RF-15 | `GET /actuator/health` | Actuator | `{"status":"UP"}` en ejecución. |

---

## 9. Arquitectura

### 9.1 Capas y dependencias

```text
com.coworkhub
├── presentation
│   ├── controller   → expone REST, valida DTO, aplica @PreAuthorize
│   ├── docs         → anotaciones comunes de Swagger
│   └── exception    → @RestControllerAdvice y error uniforme
├── business
│   ├── dto          → records de entrada y salida
│   ├── exception    → excepciones propias
│   └── service      → interfaces + implementaciones @Transactional
├── persistence
│   ├── entity       → entidades JPA
│   └── repository   → Spring Data JPA
└── config           → seguridad, OpenAPI, beans, CORS y web
```

La dependencia va de `presentation` → `business` → `persistence`. Los controladores nunca devuelven entidades: siempre DTO de salida. Los servicios no conocen HTTP: lanzan excepciones de negocio que el `@RestControllerAdvice` traduce a códigos HTTP.

### 9.2 Transacciones y concurrencia

- Todas las escrituras usan `@Transactional`; las lecturas usan `@Transactional(readOnly = true)`.
- La creación de reservas usa `Isolation.READ_COMMITTED` y bloquea primero la sala y después el miembro.
- El bloqueo de sala serializa dos solicitudes para el mismo horario (RN-01).
- El bloqueo de miembro serializa dos reservas simultáneas del mismo miembro en salas distintas (RN-06 y cálculo de horas).
- `Clock` se inyecta como bean para que las pruebas puedan fijar la hora de RN-03 y RN-08.

### 9.3 Seguridad

- `SecurityConfig` define una cadena stateless, sin formularios, sin Basic Auth final y sin sesión.
- `JwtAuthenticationFilter` lee `Authorization: Bearer`, valida firma y expiración, y carga el usuario.
- `CustomUserDetailsService` convierte `UserAccount` en `AuthenticatedUser` con rol y `miembroId`.
- Las contraseñas se almacenan con BCrypt.
- `@EnableMethodSecurity` habilita `@PreAuthorize`; la propiedad del recurso se resuelve con `authorizationService`.
- `RestAuthenticationEntryPoint` y `RestAccessDeniedHandler` devuelven `401` y `403` con el mismo cuerpo de error.
- Basic Auth existió como paso intermedio del módulo 08 y quedó reemplazado por JWT en la entrega final, tal como exige RF-12.

### 9.4 Errores y códigos HTTP

| Situación | Código | `codigo` |
| :--- | ---: | :--- |
| Creación exitosa | `201` | — |
| Consulta, actualización, cancelación o `DELETE` exitoso | `200` | — |
| DTO inválido, parámetro faltante o `Content-Type` no soportado | `400` | `VALIDACION` / `SOLICITUD_INVALIDA` |
| Sin token, token alterado o vencido | `401` | `NO_AUTORIZADO` |
| Rol o propietario incorrecto | `403` | `ACCESO_DENEGADO` |
| Recurso inexistente | `404` | `RECURSO_NO_ENCONTRADO` |
| Regla de negocio o duplicado | `409` | `RN-xx` |
| Error inesperado | `500` | `ERROR_INTERNO` |

El cuerpo es siempre `{"error", "codigo", "timestamp"}`, con `timestamp` en UTC (`Instant`).

### 9.5 Rendimiento

- `@EntityGraph` evita N+1 en listados y consultas de detalle.
- Índices compuestos para las consultas de solapamiento y de disponibilidad.
- Bloqueos pesimistas acotados a la sala y al miembro, no a toda la tabla.
- Listados sin paginación por decisión de alcance; si el volumen crece, el siguiente paso sería añadir `Pageable` sin cambiar el contrato básico.

---

## 10. Decisiones de diseño relevantes

1. **RN-11 se interpreta como lista cerrada:** solo son únicos los campos enumerados; por eso el nombre de la sede puede repetirse, pero el de la sala no dentro de la misma sede.
2. **404 antes que 403 para recursos inexistentes:** un `MEMBER` que pide un id que no existe recibe `404`; si existe y es de otro miembro, recibe `403`.
3. **El cargo por cancelación se calcula sobre `roomCost`:** es el costo de la sala ya calculado con las horas incluidas y el descuento del plan.
4. **El precio del servicio se congela:** `appliedUnitPrice` guarda el precio vigente al agregarlo, de modo que un cambio futuro del catálogo no altera reservas históricas.
5. **No se borra nada en uso:** las validaciones de RN-12 están en los servicios, no solo en las FKs, para devolver `409` con un mensaje claro.
6. **El frontend es parte del mismo artefacto:** Spring Boot sirve `static/` en `/`, sin un servidor Node separado.
7. **Los listados no paginan:** el enunciado no lo exige; se prioriza un contrato simple y se documentan índices para las consultas críticas.
8. **La hora se inyecta:** `Clock` permite probar anticipación y cancelación sin depender del reloj real.
9. **Basic Auth fue un paso intermedio:** la seguridad final es JWT stateless; el historial de Git conserva la evolución del módulo 08.
10. **El secreto JWT se externaliza:** el valor por defecto es solo para desarrollo y se reemplaza con `COWORKHUB_JWT_SECRET`.

---

## 11. Limitaciones conocidas

- No se implementa paginación; los listados devuelven todos los registros que cumplen el filtro.
- No se modelan zonas horarias por sede; se asume la hora local del servidor.
- No hay auditoría histórica de cambios ni borrado lógico.
- La concurrencia depende del motor MySQL y de sus bloqueos; en H2 las pruebas usan el mismo mecanismo con un comportamiento equivalente para el escenario probado.
- La colección Newman modifica la base de desarrollo; reiniciar con `ddl-auto=create` restaura `import.sql`.

---

## 12. Referencias

- Enunciado: [`proyecto_final_spring_boot_r2_coworkhub.md`](../proyecto_final_spring_boot_r2_coworkhub.md).
- README: [`README.md`](../README.md).
- Auditoría de cumplimiento: [`auditoria-cumplimiento.md`](auditoria-cumplimiento.md).
- OpenAPI exportado: [`openapi.json`](openapi.json).
- Colección Postman/Newman: [`coworkhub.postman_collection.json`](coworkhub.postman_collection.json).
- Entidades: `src/main/java/com/coworkhub/persistence/entity`.
- Repositorios: `src/main/java/com/coworkhub/persistence/repository`.
- Servicios: `src/main/java/com/coworkhub/business/service`.
- Controladores: `src/main/java/com/coworkhub/presentation/controller`.
- Pruebas: `src/test/java/com/coworkhub/presentation`.
