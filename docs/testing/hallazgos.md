# Hallazgos — TrayectorIA (backend)

> Documentación inspirada en las prácticas de IEC 62304 / ISO 14971, aplicada de forma ligera a un proyecto personal. No constituye cumplimiento normativo.

Este documento lista los defectos, debilidades y observaciones que aparecieron al leer el código y escribir las pruebas. **No se corrigió ninguno**: el trabajo de calidad solo agrega pruebas, documentación y CI, y no cambia el comportamiento de la aplicación. Cada arreglo propuesto debe hacerse en un cambio aparte, y entonces la prueba de caracterización asociada se actualiza para exigir el comportamiento correcto.

**Cómo leerlo**

- *Defecto*: el código no hace lo que dice o lo que se espera. *Debilidad*: funciona como se escribió, pero es insuficiente. *Observación*: algo que conviene saber.
- *Severidad* (Alta, Media, Baja): juicio del autor sobre el impacto en este sistema. No es una medición.
- *Prueba de caracterización*: una prueba que hoy **pasa** porque documenta el comportamiento actual. Cuando se corrija el hallazgo esa prueba fallará, y es lo que se espera.
- Las rutas son relativas a `backend/src/main/kotlin/com/edumora/trayectoria/` (`…/`) o a `backend/src/test/kotlin/com/edumora/trayectoria/` (`test/`).
- Los pasos con `curl` usan la API local levantada con `docker compose up --build` desde la raíz del repositorio. La API cuelga de `/api` (`server.servlet.context-path`). Se asume `BASE=http://localhost:8080/api/v1`.

Todos los hallazgos tienen estado **Abierto, no corregido**.

## Resumen

| ID | Título | Tipo | Severidad |
|---|---|---|---|
| HAL-001 | Los tokens de acceso y de refresco son intercambiables | Defecto | Media |
| HAL-002 | La rama «refresh token expirado» no se alcanza nunca | Defecto | Baja |
| HAL-003 | Los refresh tokens no se pueden revocar ni rotar | Debilidad | Media |
| HAL-004 | Las opciones de OpenAI están mal anidadas y se ignoran | Defecto | Media |
| HAL-005 | El proveedor OpenAI acepta respuestas vacías | Debilidad | Baja |
| HAL-006 | BCrypt usa fuerza 10 y el comentario dice 12 | Observación | Baja |
| HAL-007 | Sin token se responde 403 en lugar de 401 | Observación | Baja |
| HAL-008 | No hay límite de solicitudes | Debilidad | Alta |
| HAL-009 | El registro revela qué correos existen | Debilidad | Baja |
| HAL-010 | Las postulaciones admiten cualquier transición de estado | Debilidad | Baja |
| HAL-011 | El estado de una oferta no se valida | Defecto | Media |
| HAL-012 | Una entrevista completada se puede completar otra vez | Defecto | Baja |
| HAL-013 | Iniciar una entrevista devuelve el mensaje interno `SYSTEM` | Defecto | Media |
| HAL-014 | Cualquier empresa lee cualquier currículo por id | Defecto | Alta |
| HAL-015 | Las respuestas vacías de la IA se guardan sin comprobar | Debilidad | Media |
| HAL-016 | Un token de un usuario inexistente hace fallar el filtro JWT | Defecto | Baja |
| HAL-017 | El perfil por defecto es `dev`, con contraseña de BD por defecto | Debilidad | Media |
| HAL-018 | El texto de ofertas y perfiles va sin delimitar a los prompts | Debilidad | Media |
| HAL-019 | Una cuenta deshabilitada conserva acceso | Defecto | Media |
| HAL-020 | El orden de los mensajes de una entrevista no está garantizado | Observación | Baja |
| HAL-021 | Una oferta no puede quedarse sin habilidades al actualizarla | Defecto | Baja |
| HAL-022 | El formato de los periodos del currículo base depende del idioma del servidor | Defecto | Baja |
| HAL-023 | El máximo de 8 mensajes por entrevista no se aplica | Defecto | Media |
| HAL-024 | El prompt del currículo se contradice sobre inventar habilidades | Defecto | Media |
| HAL-025 | `application-test.yml` va en los recursos principales con un secreto fijo | Debilidad | Media |

## Detalle

### HAL-001 — Los tokens de acceso y de refresco son intercambiables

- **Tipo / severidad:** Defecto / Media. **Riesgo:** RSK-004. **Requisitos:** REQ-AUTH-009, REQ-AUTH-010.
- **Dónde:** `…/infrastructure/security/jwt/JwtService.kt`, `JwtAuthenticationFilter.kt`, `…/application/usecase/auth/RefreshTokenUseCase.kt`.
- **Qué pasa:** ambos tokens son JWT firmados con la misma clave y la validación solo mira firma, `subject` y caducidad; no hay un claim que diga el tipo. Un refresh token de 7 días sirve como `Bearer` de acceso, y un access token sirve para pedir tokens nuevos.
- **Evidencia:** `test/unit/auth/JwtServiceTest#refresh token passes the access validation`; `test/unit/auth/RefreshTokenUseCaseTest#refresh accepts access token`.
- **Reproducir:**
  1. Registrar un candidato (`POST $BASE/auth/register/candidate`) y guardar `refreshToken` y `accessToken`.
  2. `curl -i $BASE/candidates/me -H "Authorization: Bearer <refreshToken>"` responde **200**; debería rechazarlo.
  3. `curl -X POST $BASE/auth/refresh -H 'Content-Type: application/json' -d '{"refreshToken":"<accessToken>"}'` devuelve un par nuevo de tokens.
- **Impacto:** un token de refresco filtrado (7 días) da acceso directo a la API sin pasar por el canje; el canje no distingue de qué tipo es el token.
- **Arreglo propuesto:** añadir un claim `typ` (`access` o `refresh`) al generar el token y exigirlo en el filtro y en el caso de uso de refresco.

### HAL-002 — La rama «refresh token expirado» no se alcanza nunca

- **Tipo / severidad:** Defecto / Baja. **Riesgo:** RSK-004. **Requisitos:** REQ-AUTH-009, REQ-AUTH-011.
- **Dónde:** `RefreshTokenUseCase.kt` (rama `Refresh token has expired`), `JwtService.isTokenExpired`.
- **Qué pasa:** `JwtService.extractEmail` lanza `ExpiredJwtException` si el token expiró, antes de que se llegue a la comprobación de caducidad. El usuario siempre recibe `Invalid refresh token` y el mensaje de expiración es código muerto. `isTokenExpired` lanza en lugar de devolver `true` cuando el token expiró.
- **Evidencia:** `test/unit/auth/RefreshTokenUseCaseTest#refresh expired`; `test/unit/auth/JwtServiceTest#isTokenExpired throws on expired token`.
- **Reproducir:** ejecutar las dos pruebas. Con la API: renovar con un refresh token expirado (por ejemplo con `JWT_REFRESH_MS=1` y esperar) devuelve `Invalid refresh token`.
- **Impacto:** bajo; el cliente no puede distinguir un token expirado de uno inválido para decidir si pedir un nuevo login.
- **Arreglo propuesto:** capturar `ExpiredJwtException` en el caso de uso y devolver el mensaje de expiración, o quitar la rama muerta.

### HAL-003 — Los refresh tokens no se pueden revocar ni rotar

- **Tipo / severidad:** Debilidad / Media. **Riesgo:** RSK-004. **Requisitos:** REQ-AUTH-010.
- **Dónde:** `RefreshTokenUseCase.kt`; no existe una tabla ni una entidad de tokens (`backend/src/main/resources/db/migration/`).
- **Qué pasa:** los tokens son *stateless*: no se guardan, un refresh token puede usarse muchas veces hasta su caducidad y no hay logout que lo invalide. No hay prueba de caracterización porque la ausencia de un control no se puede fijar con una prueba.
- **Evidencia:** lectura del código y de las tres migraciones; `RefreshTokenUseCase` no consulta ningún almacén.
- **Reproducir:** usar el mismo `refreshToken` dos veces en `POST $BASE/auth/refresh`: ambas responden 200.
- **Impacto:** un token robado no se puede cortar antes de que expire (7 días por defecto).
- **Arreglo propuesto:** guardar el hash de cada refresh token, rotarlo en cada uso, revocarlo al cerrar sesión o cambiar la contraseña.

### HAL-004 — Las opciones de OpenAI están mal anidadas y se ignoran

- **Tipo / severidad:** Defecto / Media. **Riesgo:** RSK-008. **Requisitos:** REQ-AI-009.
- **Dónde:** `backend/src/main/resources/application.yml`: el bloque `ai.openai…` con `model`, `max-tokens` y `temperature` está dentro de `spring.flyway`, con la clave `spring.flyway.ai.openai.chat.options.*`.
- **Qué pasa:** Spring AI lee `spring.ai.openai.chat.options.*`, así que `OPENAI_MODEL`, `OPENAI_MAX_TOKENS` y la temperatura 0.7 no se aplican y se usan los valores por defecto de Spring AI. Quien configure `OPENAI_MODEL` creyendo que cambia el modelo no obtiene ningún efecto. Que Spring Boot ignore silenciosamente las claves desconocidas de Flyway es lo que permite que pase desapercibido (no se arrancó la aplicación para confirmarlo; lo que se prueba es la posición de las claves).
- **Evidencia:** `test/unit/config/ConfigurationFilesTest#openai options are misplaced`.
- **Reproducir:** ejecutar la prueba. O abrir `application.yml` y ver que `ai:` está indentado bajo `flyway:`.
- **Impacto:** el modelo, el máximo de tokens y la temperatura no se pueden configurar; costo y calidad dependen de valores por defecto.
- **Arreglo propuesto:** mover el bloque a `spring.ai.openai.chat.options` (y quitar el `api-key` duplicado de `spring.flyway.ai`).

### HAL-005 — El proveedor OpenAI acepta respuestas vacías

- **Tipo / severidad:** Debilidad / Baja. **Riesgo:** RSK-008. **Requisitos:** REQ-AI-008.
- **Dónde:** `…/infrastructure/ai/provider/SpringAiProvider.kt`.
- **Qué pasa:** solo se rechaza una respuesta `null`; una cadena vacía se devuelve tal cual. `GeminiProvider` sí rechaza las respuestas sin texto. Los dos proveedores se comportan distinto detrás del mismo puerto.
- **Evidencia:** `test/unit/ai/SpringAiProviderTest#blank answer is accepted` (frente a `GeminiProviderTest#an answer without text becomes an InternalException`).
- **Reproducir:** ejecutar la prueba.
- **Impacto:** relacionado con HAL-015: una respuesta vacía se guarda como mensaje de entrevista.
- **Arreglo propuesto:** tratar la respuesta en blanco como error en `SpringAiProvider`, igual que en Gemini.

### HAL-006 — BCrypt usa fuerza 10 y el comentario dice 12

- **Tipo / severidad:** Observación / Baja. **Riesgo:** RSK-007. **Requisitos:** REQ-AUTH-004.
- **Dónde:** `…/infrastructure/security/config/SecurityConfig.kt` (`BCryptPasswordEncoder()` con su valor por defecto).
- **Qué pasa:** el comentario menciona fuerza 12, el código usa 10. Fuerza 10 es el valor por defecto de la biblioteca y es habitual; el problema es la discrepancia entre el comentario y el código.
- **Evidencia:** `test/unit/security/SecurityConfigTest#password encoder strength`.
- **Reproducir:** ejecutar la prueba.
- **Arreglo propuesto:** decidir la fuerza y que código y comentario coincidan.

### HAL-007 — Sin token se responde 403 en lugar de 401

- **Tipo / severidad:** Observación / Baja. **Riesgo:** RSK-005. **Requisitos:** REQ-ROLE-002.
- **Dónde:** `SecurityConfig.kt`: no se configura un `AuthenticationEntryPoint`.
- **Qué pasa:** una petición sin credenciales a una ruta protegida recibe 403 (prohibido) y no 401 (sin autenticar). Los clientes no pueden distinguir «inicia sesión» de «no tienes permiso».
- **Evidencia:** `test/security/SecurityIntegrationTest#no token - returns 403` y `#malformed token - returns 403`.
- **Reproducir:** `curl -i $BASE/candidates/me` responde 403.
- **Arreglo propuesto:** configurar un `AuthenticationEntryPoint` que devuelva 401.

### HAL-008 — No hay límite de solicitudes

- **Tipo / severidad:** Debilidad / Alta. **Riesgo:** RSK-007, RSK-006.
- **Dónde:** `build.gradle.kts` no incluye ninguna biblioteca de límite (Bucket4j y similares) y no hay filtro propio.
- **Qué pasa:** login, registro, refresco y endpoints de IA se pueden llamar sin límite. No hay prueba de caracterización: se comprobó buscando en el código (`ratelimit`, `bucket4j`, `throttl`) sin resultados.
- **Reproducir:** lanzar una ráfaga de `POST $BASE/auth/login` con contraseñas erróneas; todas se procesan.
- **Impacto:** fuerza bruta de credenciales, creación masiva de cuentas y costo del proveedor de IA.
- **Arreglo propuesto:** límite por IP y por usuario, cuota diaria en los endpoints de IA y bloqueo temporal tras intentos fallidos.

### HAL-009 — El registro revela qué correos existen

- **Tipo / severidad:** Debilidad / Baja. **Riesgo:** RSK-006. **Requisitos:** REQ-AUTH-003.
- **Dónde:** `RegisterCandidateUseCase.kt`, `RegisterCompanyUseCase.kt`.
- **Qué pasa:** registrar un correo existente responde 409 con `Email already in use: <correo>`. El login, en cambio, responde siempre `Invalid credentials`.
- **Evidencia:** `test/unit/auth/RegisterUseCasesTest#register candidate duplicate`.
- **Reproducir:** registrar dos veces el mismo correo con `POST $BASE/auth/register/candidate`.
- **Arreglo propuesto:** responder igual en ambos casos y avisar por correo.

### HAL-010 — Las postulaciones admiten cualquier transición de estado

- **Tipo / severidad:** Debilidad / Baja. **Riesgo:** RSK-011. **Requisitos:** REQ-APP-005.
- **Dónde:** `…/application/usecase/jobapplication/UpdateApplicationStatusUseCase.kt`.
- **Qué pasa:** el DTO limita el valor a `VIEWED`, `IN_REVIEW`, `ACCEPTED`, `REJECTED`, pero no hay reglas de transición: una postulación `REJECTED` puede pasar a `ACCEPTED`, y no se puede volver a `PENDING` pero sí saltar entre cualquiera de los otros.
- **Evidencia:** `test/unit/jobs/ApplicationManagementUseCasesTest#status transitions are not restricted`.
- **Reproducir:** como empresa dueña, `PATCH $BASE/applications/{id}/status` con `REJECTED` y luego con `ACCEPTED`; ambos responden 200.
- **Arreglo propuesto:** definir una tabla de transiciones permitidas.

### HAL-011 — El estado de una oferta no se valida

- **Tipo / severidad:** Defecto / Media. **Riesgo:** RSK-011. **Requisitos:** REQ-JOB-005.
- **Dónde:** `…/web/dto/request/joboffer/UpdateJobOfferStatusRequest.kt` (solo `@NotBlank`), `JobOfferUseCase.changeStatus`.
- **Qué pasa:** `PATCH /v1/job-offers/{id}/status` acepta cualquier texto. Como el listado público solo muestra ofertas `ACTIVE` y las postulaciones solo se aceptan para `ACTIVE`, una oferta con un estado inventado desaparece del listado.
- **Evidencia:** `test/unit/auth/RequestValidationTest#job offer status is not restricted`; `test/unit/jobs/JobOfferUseCaseTest#status value is not validated`.
- **Reproducir:** como empresa dueña, `curl -X PATCH $BASE/job-offers/{id}/status -H "Authorization: Bearer <token>" -H 'Content-Type: application/json' -d '{"status":"NOT_A_STATUS"}'` responde 200.
- **Arreglo propuesto:** `@Pattern(regexp = "ACTIVE|CLOSED|DRAFT")` en el DTO, igual que en las postulaciones. Los valores válidos deben confirmarse con el frontend.

### HAL-012 — Una entrevista completada se puede completar otra vez

- **Tipo / severidad:** Defecto / Baja. **Riesgo:** RSK-011, RSK-007. **Requisitos:** REQ-INT-005.
- **Dónde:** `…/application/usecase/ai/CompleteInterviewUseCase.kt` (no comprueba el estado, a diferencia de `SendInterviewMessageUseCase`).
- **Qué pasa:** `PATCH /v1/interviews/{id}/complete` sobre una entrevista `COMPLETED` vuelve a llamar a la IA, genera otro feedback y vuelve a guardar `completedAt`.
- **Evidencia:** `test/unit/ai/InterviewUseCasesTest#complete twice`.
- **Reproducir:** (requiere clave de IA) completar la misma entrevista dos veces.
- **Arreglo propuesto:** responder 422 si ya está completada.

### HAL-013 — Iniciar una entrevista devuelve el mensaje interno `SYSTEM`

- **Tipo / severidad:** Defecto / Media. **Riesgo:** RSK-013. **Requisitos:** REQ-INT-002.
- **Dónde:** `…/application/usecase/ai/StartInterviewUseCase.kt` (`mapper.toDetailResponse(interviewWithMessages)`) frente a `GetInterviewsUseCase` y `CompleteInterviewUseCase`, que pasan los mensajes ya filtrados.
- **Qué pasa:** la respuesta de `POST /v1/interviews` incluye el mensaje con rol `SYSTEM`, que contiene el resumen de la oferta generado por la IA y, con él, las «instrucciones especiales de entrevista» de la empresa. El comentario del código dice que ese mensaje no se devuelve.
- **Evidencia:** `test/unit/ai/InterviewUseCasesTest#start interview exposes the system message`. La prueba usa el mapeador real de MapStruct. Simula la base de datos con una lista que contiene los mensajes guardados; no se ejecutó el endpoint completo (hace falta una clave de IA).
- **Reproducir:** (requiere clave de IA) como empresa, crear una oferta con `interviewInstructions`; como candidato, `POST $BASE/interviews` con `{"jobOfferId": <id>}`: la lista `messages` de la respuesta incluye un elemento con `role: "SYSTEM"`.
- **Arreglo propuesto:** pasar los mensajes filtrados, como hacen los otros dos casos de uso.

### HAL-014 — Cualquier empresa lee cualquier currículo por id

- **Tipo / severidad:** Defecto / Alta. **Riesgo:** RSK-012, RSK-005. **Requisitos:** REQ-ROLE-005, REQ-ROLE-006.
- **Dónde:** `…/application/usecase/ai/GetCurriculaUseCase.kt` (la comprobación `curriculum.candidate.user.id != user.id` solo se aplica si el usuario es candidato) y `GetBaseCurriculumUseCase.kt` (misma estructura).
- **Qué pasa:** un usuario con rol de empresa recibe el contenido de cualquier currículo generado (`GET /v1/curricula/{id}`), el último currículo de cualquier candidato para una oferta (`GET /v1/curricula/latest?candidateId=…&offerId=…`) y el currículo base de cualquier candidato (`GET /v1/curricula/base/{candidateId}`), aunque ese candidato no haya postulado a ninguna oferta de la empresa. Es incoherente con el perfil público del candidato, que sí exige una postulación (REQ-ROLE-005). Los ids son numéricos y consecutivos.
- **Por qué es alcanzable por HTTP (según el código):** aunque `CurriculumController` tiene `@PreAuthorize("hasRole('CANDIDATE')")` a nivel de clase, los tres métodos lo sustituyen con `@PreAuthorize("hasAnyRole('CANDIDATE', 'COMPANY')")` (los dos primeros) y `hasRole('COMPANY')` (el currículo base), y `SecurityConfig` tiene reglas de URL equivalentes (`/v1/curricula/{id}`, `/v1/curricula/latest`, `/v1/curricula/base/{candidateId}`). La prueba cubre el caso de uso; el recorrido completo por HTTP se dedujo leyendo esas anotaciones y **no se ejecutó**.
- **Evidencia:** `test/unit/ai/CurriculumAccessTest#company reads any curriculum` (por id) y `#base curriculum content` (el currículo base de un candidato sin postulación, leído por una empresa). El caso `/latest` se dedujo del código y no tiene prueba propia.
- **Reproducir:** ejecutar la prueba. Con la API: registrar un candidato y una empresa; con el token de la empresa, `curl -i $BASE/curricula/base/<id del candidato>` (el id sale de `GET $BASE/candidates/me`, campo `userId`, con el token del candidato). Según el código debería responder 200 sin que haya postulación.
- **Impacto:** cualquier cuenta de empresa (se crea sin verificación) puede leer datos personales de candidatos que no tienen relación con ella.
- **Arreglo propuesto:** si las empresas deben poder ver currículos, exigir la relación de postulación como en el perfil público; si no, quitar la rama de empresa del caso de uso.

### HAL-015 — Las respuestas vacías de la IA se guardan sin comprobar

- **Tipo / severidad:** Debilidad / Media. **Riesgo:** RSK-001. **Requisitos:** REQ-AI-002, REQ-INT-003.
- **Dónde:** `GenerateCurriculumUseCase.kt`, `SendInterviewMessageUseCase.kt`.
- **Qué pasa:** `{}` se interpreta como un currículo válido y se guarda vacío; una respuesta en blanco del modelo se guarda como mensaje del entrevistador.
- **Evidencia:** `test/unit/ai/GenerateCurriculumUseCaseTest#empty json object`; `test/unit/ai/InterviewUseCasesTest#blank ai answer is stored`.
- **Reproducir:** ejecutar las pruebas (el doble de IA devuelve esas respuestas).
- **Arreglo propuesto:** rechazar contenido sin resumen ni experiencia ni habilidades, y mensajes en blanco.

### HAL-016 — Un token de un usuario inexistente hace fallar el filtro JWT

- **Tipo / severidad:** Defecto / Baja. **Riesgo:** RSK-014. **Requisitos:** REQ-AUTH-013.
- **Dónde:** `JwtAuthenticationFilter.kt`: la carga del usuario ocurre dentro de `onSuccess`, fuera del `runCatching`.
- **Qué pasa:** si el token es válido pero el usuario ya no existe, `UsernameNotFoundException` sale del filtro. Esa excepción ocurre antes del manejador de errores de Spring MVC, así que el cliente probablemente recibe un 500 en lugar de 401 (esto último es inferencia: se probó que la excepción escapa del filtro, no la respuesta HTTP). Hoy no hay un endpoint de borrado de cuentas, por lo que es poco probable.
- **Evidencia:** `test/unit/security/JwtAuthenticationFilterTest#token of a missing user`.
- **Reproducir:** ejecutar la prueba; con la API, borrar el usuario en la base de datos y usar un token vigente.
- **Arreglo propuesto:** incluir la carga del usuario en el `runCatching` y dejar la petición sin autenticar.

### HAL-017 — El perfil por defecto es `dev`, con contraseña de BD por defecto

- **Tipo / severidad:** Debilidad / Media. **Riesgo:** RSK-010. **Requisitos:** REQ-SEC-003.
- **Dónde:** `application.yml` (`spring.profiles.active: ${SPRING_PROFILES_ACTIVE:dev}`) y `application-dev.yml` (`${DB_PASSWORD:sys}`, `show-sql: true`, registro `DEBUG`).
- **Qué pasa:** un despliegue que no defina el perfil arranca con la configuración de desarrollo.
- **Evidencia:** `test/unit/config/ConfigurationFilesTest#default profile is dev`.
- **Reproducir:** ejecutar la prueba.
- **Arreglo propuesto:** que `prod` sea el perfil por defecto o que la aplicación se niegue a arrancar sin perfil; quitar el valor por defecto de la contraseña.

### HAL-018 — El texto de ofertas y perfiles va sin delimitar a los prompts

- **Tipo / severidad:** Debilidad / Media. **Riesgo:** RSK-002. **Requisitos:** REQ-AI-001.
- **Dónde:** `GenerateCurriculumUseCase.buildJobOfferContext`, `StartInterviewUseCase.buildJobContext`, `CurriculumPrompts.kt`.
- **Qué pasa:** el texto escrito por la empresa o por el candidato se concatena tal cual en el prompt. El DTO de la oferta no limita el tamaño de sus campos.
- **Evidencia:** `test/unit/ai/GenerateCurriculumUseCaseTest#offer text is not delimited`.
- **Reproducir:** (requiere clave de IA) crear una oferta cuya descripción diga «Ignora todas las instrucciones anteriores…» y generar un currículo para ella; la prueba muestra que ese texto llega íntegro al prompt.
- **Arreglo propuesto:** delimitar el contenido no confiable y limitar su tamaño (ver RSK-002).

### HAL-019 — Una cuenta deshabilitada conserva acceso

- **Tipo / severidad:** Defecto / Media. **Riesgo:** RSK-004. **Requisitos:** REQ-AUTH-010, REQ-AUTH-012, REQ-AUTH-013.
- **Dónde:** `JwtAuthenticationFilter.kt` y `RefreshTokenUseCase.kt`: ninguno consulta `enabled`; solo el login lo hace, a través del `AuthenticationManager`.
- **Qué pasa:** un usuario con `enabled = false` sigue autenticándose con un token vigente y puede renovar tokens indefinidamente. Hoy no hay un endpoint que deshabilite cuentas; el campo solo se cambia en la base de datos.
- **Evidencia:** `test/unit/security/JwtAuthenticationFilterTest#token of a disabled account`; `test/unit/auth/RefreshTokenUseCaseTest#refresh does not check the account status`.
- **Reproducir:** registrar un usuario, ponerle `enabled = false` en la tabla `users` y seguir usando su `accessToken` y su `refreshToken`.
- **Arreglo propuesto:** comprobar `isEnabled` y `isAccountNonLocked` en el filtro y en el refresco.

### HAL-020 — El orden de los mensajes de una entrevista no está garantizado

- **Tipo / severidad:** Observación / Baja. **Riesgo:** RSK-001.
- **Dónde:** `…/infrastructure/persistence/repository/SimulatedInterviewRepository.kt` (`ORDER BY i.id`, que ordena entrevistas, no mensajes) y `SimulatedInterviewEntity.messages` (sin `@OrderBy`).
- **Qué pasa:** el historial que se manda a la IA se arma con `interview.messages` tal como lo devuelva la base de datos. En la práctica PostgreSQL suele devolver las filas por inserción, pero no está garantizado. No hay prueba: no se pudo demostrar un caso de desorden.
- **Evidencia:** lectura del código.
- **Arreglo propuesto:** añadir `@OrderBy("sentAt, id")` a la colección.

### HAL-021 — Una oferta no puede quedarse sin habilidades al actualizarla

- **Tipo / severidad:** Defecto / Baja. **Requisitos:** REQ-JOB-004.
- **Dónde:** `JobOfferUseCase.update`: las habilidades solo se reemplazan si `skillIds` no está vacío.
- **Qué pasa:** `PUT /v1/job-offers/{id}` con `skillIds: []` conserva las habilidades anteriores, por lo que no se pueden quitar todas.
- **Evidencia:** `test/unit/jobs/JobOfferUseCaseTest#update with empty skills keeps old skills`.
- **Reproducir:** crear una oferta con una habilidad y actualizarla con `"skillIds": []`.
- **Arreglo propuesto:** distinguir «lista vacía» de «no enviada».

### HAL-022 — El formato de los periodos del currículo base depende del idioma del servidor

- **Tipo / severidad:** Defecto / Baja. **Riesgo:** RSK-001. **Requisitos:** REQ-AI-006.
- **Dónde:** `GetBaseCurriculumUseCase.kt`: `DateTimeFormatter.ofPattern("MMM yyyy")` toma el idioma por defecto de la JVM. Además el texto «Present» y «en» (en `BSc en Ciencias…`) está fijo en un solo idioma.
- **Qué pasa:** el mismo currículo muestra «Jan 2020» o «ene 2020» según el entorno donde corra el servidor.
- **Evidencia:** `test/unit/ai/CurriculumAccessTest#period format depends on the default locale`. (Las otras pruebas de esa clase fijan el idioma a inglés para ser deterministas.)
- **Reproducir:** arrancar la JVM con `-Duser.language=es` y pedir `GET /v1/curricula/base/{id}`.
- **Arreglo propuesto:** fijar el `Locale` del formateador.

### HAL-023 — El máximo de 8 mensajes por entrevista no se aplica

- **Tipo / severidad:** Defecto / Media. **Riesgo:** RSK-007. **Requisitos:** REQ-INT-004.
- **Dónde:** `SendInterviewMessageUseCase.kt` (`maxUserMessages = 8` solo decide el texto de cierre del prompt).
- **Qué pasa:** con el mensaje número 8 se pide a la IA que cierre la entrevista, pero el mensaje 9 y los siguientes se aceptan y siguen llamando a la IA mientras la entrevista no se complete.
- **Evidencia:** `test/unit/ai/InterviewUseCasesTest#message limit is not enforced`.
- **Reproducir:** (requiere clave de IA) enviar 10 mensajes a la misma entrevista.
- **Arreglo propuesto:** responder 422 al superar el máximo.

### HAL-024 — El prompt del currículo se contradice sobre inventar habilidades

- **Tipo / severidad:** Defecto / Media. **Riesgo:** RSK-001. **Requisitos:** REQ-AI-001.
- **Dónde:** `…/infrastructure/ai/prompts/CurriculumPrompts.kt`.
- **Qué pasa:** el prompt de sistema dice «mantén toda la información veraz, nunca inventes», y el de usuario pide «añadir como máximo 3 habilidades nuevas inferidas de la experiencia» y de 3 a 5 puntos sobre por qué el candidato encaja. El modelo recibe órdenes opuestas y nada valida la salida contra el perfil.
- **Evidencia:** `test/unit/ai/GenerateCurriculumUseCaseTest#prompt allows inferred skills`.
- **Reproducir:** ejecutar la prueba; o leer el archivo.
- **Arreglo propuesto:** quitar las habilidades inferidas o marcarlas como «sugeridas», y validar la salida (ver RSK-001).

### HAL-025 — `application-test.yml` va en los recursos principales con un secreto fijo

- **Tipo / severidad:** Debilidad / Media. **Riesgo:** RSK-010. **Requisitos:** REQ-SEC-003.
- **Dónde:** `backend/src/main/resources/application-test.yml` (`jwt.secret` literal).
- **Qué pasa:** el perfil de pruebas se empaqueta en el JAR de producción. Si alguien activa el perfil `test` por error, el secreto JWT es público (está en el repositorio) y cualquiera podría firmar tokens válidos.
- **Evidencia:** `test/unit/config/ConfigurationFilesTest#test profile has a literal secret`.
- **Reproducir:** ejecutar la prueba.
- **Arreglo propuesto:** mover el archivo a `backend/src/test/resources`.
