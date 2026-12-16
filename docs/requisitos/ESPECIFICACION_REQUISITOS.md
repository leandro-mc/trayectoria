# Especificación de requisitos — TrayectorIA (backend)

> Documentación inspirada en las prácticas de IEC 62304 / ISO 14971, aplicada de forma ligera a un proyecto personal. No constituye cumplimiento normativo.

## 1. Propósito y alcance

Este documento lista los requisitos **que el código del backend ya implementa**. No es una especificación previa al desarrollo: se derivó leyendo el código existente y cada requisito apunta a la clase o endpoint donde se implementa. Si el código no hace algo, aquí no aparece como requisito; las ausencias detectadas están en la sección 5.

- Alcance: `backend/` (API REST en Kotlin + Spring Boot). El frontend queda fuera.
- Los IDs son estables: si un requisito deja de aplicar, se marca como obsoleto, no se reutiliza su ID.
- El estado de verificación de cada requisito (Verificado, Parcial, Sin cobertura) no está aquí sino en [`docs/trazabilidad/MATRIZ_TRAZABILIDAD.md`](../trazabilidad/MATRIZ_TRAZABILIDAD.md).
- Los riesgos asociados están en [`docs/riesgos/ANALISIS_RIESGOS.md`](../riesgos/ANALISIS_RIESGOS.md).

**Convenciones**

- Ruta base del código: `backend/src/main/kotlin/com/edumora/trayectoria/` (en las tablas se escribe `…/` en su lugar).
- Prioridad: **Alta** (seguridad, integridad de datos o regla central del negocio), **Media** (funcionalidad importante), **Baja** (comodidad o configuración).
- Cada prueba automatizada referencia sus requisitos con un comentario `// Verifies: REQ-XXX-NNN`.

## 2. Requisitos funcionales

### 2.1 Autenticación (AUTH)

| ID | Descripción verificable | Prioridad | Origen |
|---|---|---|---|
| REQ-AUTH-001 | El registro de candidato crea un usuario con el rol `ROLE_CANDIDATE` y un perfil de candidato con nombre y apellido, y devuelve token de acceso, token de refresco, email y rol `CANDIDATE`. | Alta | `…/application/usecase/auth/RegisterCandidateUseCase.kt`; `POST /v1/auth/register/candidate` |
| REQ-AUTH-002 | El registro de empresa crea un usuario con el rol `ROLE_COMPANY` y un perfil de empresa con su nombre, y devuelve tokens, email y rol `COMPANY`. | Alta | `…/application/usecase/auth/RegisterCompanyUseCase.kt`; `POST /v1/auth/register/company` |
| REQ-AUTH-003 | Registrar un email que ya existe se rechaza con 409 (`ConflictException`) y no se crea ningún usuario ni perfil. | Alta | `RegisterCandidateUseCase`, `RegisterCompanyUseCase` |
| REQ-AUTH-004 | La contraseña se guarda solo como hash producido por el `PasswordEncoder` (BCrypt); nunca en texto plano. | Alta | `RegisterCandidateUseCase`, `RegisterCompanyUseCase`; `…/infrastructure/security/config/SecurityConfig.kt` (`passwordEncoder`) |
| REQ-AUTH-005 | El registro rechaza con 400 un email vacío o con formato inválido, una contraseña de menos de 8 caracteres y nombres o razón social vacíos. | Alta | `…/web/dto/request/auth/RegisterCandidateRequest.kt`, `RegisterCompanyRequest.kt`; `@Valid` en `…/web/controller/AuthController.kt` |
| REQ-AUTH-006 | El login con credenciales válidas devuelve token de acceso, token de refresco, email y rol. | Alta | `…/application/usecase/auth/LoginUseCase.kt`; `POST /v1/auth/login` |
| REQ-AUTH-007 | El login con credenciales inválidas responde 401 con el mensaje genérico `Invalid credentials`, sin revelar si el email existe. | Alta | `LoginUseCase`; `…/shared/exception/GlobalExceptionHandler.kt` |
| REQ-AUTH-008 | El token de acceso es un JWT firmado con HMAC cuyo `subject` es el email y que lleva las autoridades en el claim `authorities`; el token de refresco lleva el mismo `subject` sin autoridades. Cada token dura lo configurado para él en el servicio. | Alta | `…/infrastructure/security/jwt/JwtService.kt` (duraciones desde las propiedades `jwt.expiration-ms` y `jwt.refresh-expiration-ms`) |
| REQ-AUTH-009 | Un token firmado con otra clave, manipulado, mal formado o expirado no se considera válido y no autentica la petición. | Alta | `JwtService.isTokenValid`; `…/infrastructure/security/jwt/JwtAuthenticationFilter.kt` |
| REQ-AUTH-010 | Un token de refresco válido se canjea por un nuevo par de tokens para el mismo usuario; el rol se lee de la base de datos. | Alta | `…/application/usecase/auth/RefreshTokenUseCase.kt`; `POST /v1/auth/refresh` |
| REQ-AUTH-011 | Un token de refresco mal formado, con firma incorrecta o expirado se rechaza con 401 y no se emiten tokens. | Alta | `RefreshTokenUseCase` |
| REQ-AUTH-012 | Una cuenta con `enabled = false` se carga como deshabilitada y bloqueada; el handler responde 401 `Account is disabled` o `Account is locked`. | Media | `…/infrastructure/security/service/UserDetailsServiceImpl.kt`; `GlobalExceptionHandler` |
| REQ-AUTH-013 | Con una cabecera `Authorization: Bearer` válida, el filtro establece la autenticación con las autoridades leídas de la base de datos; sin cabecera, sin prefijo `Bearer` o con token inválido, la petición continúa sin autenticar. | Alta | `JwtAuthenticationFilter` |

### 2.2 Control de acceso por rol (ROLE)

| ID | Descripción verificable | Prioridad | Origen |
|---|---|---|---|
| REQ-ROLE-001 | Las rutas `/v1/candidates/**`, `/v1/saved-offers/**` y `/v1/interviews/**` son solo para `CANDIDATE`; `/v1/companies/**` es solo para `COMPANY`; el rol contrario recibe 403. | Alta | `…/infrastructure/security/config/SecurityConfig.kt` (`securityFilterChain`) |
| REQ-ROLE-002 | Una ruta protegida sin token válido se rechaza y no devuelve datos (hoy con 403, ver hallazgo en `docs/testing/hallazgos.md`). | Alta | `SecurityConfig` (`anyRequest().authenticated()`) |
| REQ-ROLE-003 | Son públicas, sin autenticación: los endpoints de registro, login y refresh; `GET /v1/job-offers` y `GET /v1/job-offers/{id}`; `GET /v1/skills`; `GET /v1/images/{id}`; `GET /v1/companies/{id}`; Swagger/OpenAPI y `/actuator/health`. | Media | `SecurityConfig` |
| REQ-ROLE-004 | Los controladores con endpoints protegidos por rol los marcan además con `@PreAuthorize` (segunda capa, a nivel de clase o de método). | Media | `…/web/controller/*Controller.kt` |
| REQ-ROLE-005 | Una empresa solo puede ver el perfil de un candidato que postuló a una de sus ofertas; en otro caso recibe 403 antes de saber si el candidato existe. | Alta | `…/application/usecase/GetPublicProfileUseCase.kt` (`candidate`); `GET /v1/candidates/{id}` |
| REQ-ROLE-006 | Un candidato solo accede a sus propios currículos (por id, último por oferta y base); si pide el de otro candidato recibe 403. | Alta | `…/application/usecase/ai/GetCurriculaUseCase.kt`, `GetBaseCurriculumUseCase.kt` |

### 2.3 Ofertas de trabajo (JOB)

| ID | Descripción verificable | Prioridad | Origen |
|---|---|---|---|
| REQ-JOB-001 | El listado público devuelve solo ofertas en estado `ACTIVE` y permite filtrar por modalidad, tipo, habilidad y palabra clave. | Alta | `…/application/usecase/joboffer/JobOfferUseCase.kt` (`listActive`); `…/infrastructure/persistence/repository/JobOfferSpecification.kt`; `GET /v1/job-offers` |
| REQ-JOB-002 | Una empresa crea una oferta asociada a su propio perfil de empresa, con las habilidades indicadas; una oferta nueva queda en estado `ACTIVE`. | Alta | `JobOfferUseCase.create`; `…/infrastructure/persistence/entity/JobOfferEntity.kt`; `POST /v1/job-offers` |
| REQ-JOB-003 | El título de la oferta es obligatorio; sin él la petición se rechaza con 400. | Media | `…/web/dto/request/joboffer/CreateJobOfferRequest.kt` |
| REQ-JOB-004 | Solo la empresa propietaria puede actualizar, cambiar el estado, eliminar o consultar las instrucciones de entrevista de una oferta; otra empresa recibe 403. | Alta | `JobOfferUseCase` (`verifyOwnership`) |
| REQ-JOB-005 | El propietario puede cambiar el estado de su oferta; el nuevo estado se guarda y se devuelve. | Media | `JobOfferUseCase.changeStatus`; `PATCH /v1/job-offers/{id}/status` |

### 2.4 Postulaciones (APP)

| ID | Descripción verificable | Prioridad | Origen |
|---|---|---|---|
| REQ-APP-001 | Un candidato puede postular a una oferta `ACTIVE`; se crea una postulación en estado `PENDING` ligada al candidato y a la oferta. | Alta | `…/application/usecase/jobapplication/ApplyToJobOfferUseCase.kt`; `POST /v1/job-offers/{id}/apply` |
| REQ-APP-002 | No se puede postular a una oferta que no está `ACTIVE`; se responde 422 y no se guarda nada. | Alta | `ApplyToJobOfferUseCase` |
| REQ-APP-003 | Un candidato no puede postular dos veces a la misma oferta; se responde 409. | Alta | `ApplyToJobOfferUseCase`; restricción única en `…/entity/JobApplicationEntity.kt` |
| REQ-APP-004 | El currículo adjunto a una postulación debe pertenecer al candidato; si no, se responde 404 y no se guarda nada. | Alta | `ApplyToJobOfferUseCase` (`findByIdAndCandidateUserId`) |
| REQ-APP-005 | Solo la empresa dueña de la oferta puede cambiar el estado de una postulación (403 en otro caso); los estados admitidos son `VIEWED`, `IN_REVIEW`, `ACCEPTED` y `REJECTED`. | Alta | `…/application/usecase/jobapplication/UpdateApplicationStatusUseCase.kt`; `…/web/dto/request/application/UpdateApplicationStatusRequest.kt` |
| REQ-APP-006 | Un candidato solo puede retirar su propia postulación (403 si no es suya) y no puede retirarla si ya está `ACCEPTED` o `REJECTED` (422). | Alta | `…/application/usecase/jobapplication/DeleteApplicationUseCase.kt` |
| REQ-APP-007 | Una empresa solo puede listar las postulaciones de sus propias ofertas (403 en otro caso). | Alta | `…/application/usecase/jobapplication/GetJobApplicationsUseCase.kt` |

### 2.5 Currículos con IA (AI)

| ID | Descripción verificable | Prioridad | Origen |
|---|---|---|---|
| REQ-AI-001 | Generar un currículo para una oferta construye el prompt con los datos del perfil y de la oferta y llama solo al puerto `AiGenerationPort` (`generateJson`), nunca a un proveedor concreto. | Alta | `…/application/usecase/ai/GenerateCurriculumUseCase.kt`; `…/application/port/output/AiGenerationPort.kt`; `POST /v1/curricula/generate` |
| REQ-AI-002 | Si la respuesta de la IA no es un JSON válido con la estructura de `CurriculumContent`, se lanza `InternalException` (500) y no se guarda ningún currículo. | Alta | `GenerateCurriculumUseCase` |
| REQ-AI-003 | El currículo generado se guarda ligado al candidato y a la oferta, marcado como generado por IA (`isAiGenerated = true`). | Alta | `GenerateCurriculumUseCase`; `…/entity/GeneratedCurriculumEntity.kt` |
| REQ-AI-004 | Si el perfil del candidato o la oferta no existen, se responde 404 y no se llama a la IA. | Media | `GenerateCurriculumUseCase` |
| REQ-AI-005 | Si el proveedor de IA falla, el error se propaga y no se guarda ningún currículo. | Alta | `GenerateCurriculumUseCase`; `…/infrastructure/ai/provider/*.kt` |
| REQ-AI-006 | El currículo base (sin IA) se arma de forma determinista a partir del perfil: habilidades en orden alfabético, periodos con formato `MMM yyyy – …` y `isAiGenerated = false`; no se guarda. | Media | `GetBaseCurriculumUseCase`; `GET /v1/curricula/base/{candidateId}` |
| REQ-AI-007 | El proveedor Gemini convierte en `InternalException` los errores HTTP, las respuestas sin texto, los prompts bloqueados y la ausencia de clave, y en modo JSON pide JSON y quita las cercas de Markdown. | Alta | `…/infrastructure/ai/provider/GeminiProvider.kt` |
| REQ-AI-008 | El proveedor basado en Spring AI (OpenAI) convierte cualquier fallo del cliente en `InternalException("AI service unavailable…")` y limpia las cercas de Markdown en modo JSON. | Alta | `…/infrastructure/ai/provider/SpringAiProvider.kt` |
| REQ-AI-009 | El proveedor de IA se elige con la propiedad `app.ai.provider` (`openai` por defecto, `gemini` opcional); los casos de uso no cambian. | Media | `@ConditionalOnProperty` en `SpringAiProvider` y `GeminiProvider` |

### 2.6 Entrevistas simuladas (INT)

| ID | Descripción verificable | Prioridad | Origen |
|---|---|---|---|
| REQ-INT-001 | Iniciar una entrevista sobre una oferta existente crea una entrevista `IN_PROGRESS`, guarda el resumen de la oferta como mensaje `SYSTEM` y el saludo de la IA como mensaje `ASSISTANT`. | Alta | `…/application/usecase/ai/StartInterviewUseCase.kt`; `POST /v1/interviews` |
| REQ-INT-002 | Las respuestas de detalle de una entrevista no incluyen los mensajes con rol `SYSTEM` (contexto interno). | Alta | `…/application/usecase/ai/GetInterviewsUseCase.kt`, `CompleteInterviewUseCase.kt`, `StartInterviewUseCase.kt` |
| REQ-INT-003 | Enviar un mensaje exige una entrevista propia que no esté `COMPLETED` (422 si lo está), y el contenido no puede estar vacío ni superar 2000 caracteres. | Alta | `…/application/usecase/ai/SendInterviewMessageUseCase.kt`; `…/web/dto/request/ai/SendMessageRequest.kt` |
| REQ-INT-004 | Con el octavo mensaje del candidato, el prompt indica a la IA que debe cerrar la entrevista; antes no. | Media | `SendInterviewMessageUseCase` (`maxUserMessages`); `…/infrastructure/ai/prompts/InterviewPrompts.kt` |
| REQ-INT-005 | Completar una entrevista genera el feedback con la IA; si el JSON es válido la entrevista pasa a `COMPLETED` con `completedAt`, y si no lo es se lanza `InternalException` y la entrevista no cambia. | Alta | `CompleteInterviewUseCase`; `PATCH /v1/interviews/{id}/complete` |
| REQ-INT-006 | Un candidato solo puede ver y usar sus propias entrevistas; las de otro candidato no se encuentran. | Alta | `GetInterviewsUseCase`, `SendInterviewMessageUseCase`, `CompleteInterviewUseCase` (consultas por `candidateUserId`) |

### 2.7 Perfiles, ofertas guardadas e imágenes (PROF, SAVE, IMG)

| ID | Descripción verificable | Prioridad | Origen |
|---|---|---|---|
| REQ-PROF-001 | Un candidato consulta y actualiza su propio perfil y agrega, lista y elimina su experiencia, educación e idiomas. | Media | `…/application/usecase/candidate/GetCandidateProfileUseCase.kt`, `UpdateCandidateProfileUseCase.kt`; `GET/PUT /v1/candidates/me`; `/v1/candidates/me/experience`, `/education`, `/languages` |
| REQ-PROF-002 | Solo el dueño puede modificar o borrar sus entradas de experiencia y de educación; si no es suya se responde 403. | Alta | `…/application/usecase/candidate/WorkExperienceUseCase.kt`, `EducationUseCase.kt` |
| REQ-PROF-003 | Un candidato no puede agregar el mismo idioma dos veces; se responde 409. | Baja | `…/application/usecase/candidate/CandidateLanguageUseCase.kt` |
| REQ-PROF-004 | El perfil público de una empresa es visible sin autenticación, sin su email, y lista solo sus ofertas activas. | Media | `GetPublicProfileUseCase.company`; `GET /v1/companies/{id}` |
| REQ-PROF-005 | Una empresa consulta las estadísticas de sus ofertas activas y postulaciones (totales y pendientes) calculadas solo con sus propios datos. | Baja | `…/application/usecase/company/GetStatsUseCase.kt`; `GET /v1/companies/me/stats` |
| REQ-SAVE-001 | Un candidato puede guardar, consultar y quitar ofertas guardadas; guardar una oferta ya guardada responde 409 y guardar una oferta inexistente responde 404. | Baja | `…/application/usecase/SavedOfferUseCase.kt`; `/v1/saved-offers/**` |
| REQ-IMG-001 | Las imágenes de perfil deben ser JPG, PNG, GIF o WebP de hasta 5 MB y con dimensiones razonables; se reorientan según EXIF y se reducen a un máximo de 512 px por lado. | Media | `…/infrastructure/storage/ImageProcessor.kt` |
| REQ-IMG-002 | Solo un candidato puede subir su foto y solo una empresa su logo; la imagen se sirve públicamente por id. | Media | `…/application/usecase/UploadProfileImageUseCase.kt`; `PATCH /v1/candidates/me/avatar`, `PATCH /v1/companies/me/logo`; `GET /v1/images/{id}` |
| REQ-IMG-003 | Las imágenes se guardan en Cloudinary solo si están configuradas las tres claves; si no, se guardan en la base de datos. | Baja | `…/infrastructure/storage/ImageStorageConfig.kt`, `CloudinaryImageStorage.kt`, `DatabaseImageStorage.kt` |

## 3. Requisitos de gestión de errores (ERR)

| ID | Descripción verificable | Prioridad | Origen |
|---|---|---|---|
| REQ-ERR-001 | Las excepciones de dominio se traducen a su código HTTP: `BadRequest` 400, `Unauthorized` 401, `Forbidden` 403, `NotFound` 404, `Conflict` 409, `UnprocessableEntity` 422 e `Internal` 500, con el cuerpo `ErrorResponse` (marca de tiempo, estado, error y mensaje). `InternalException` no tiene handler propio: llega al handler general y el cliente recibe el mensaje genérico de REQ-ERR-002. | Alta | `…/shared/exception/GlobalExceptionHandler.kt`, `Exceptions.kt`, `ErrorResponse.kt` |
| REQ-ERR-002 | Una excepción inesperada responde 500 con el mensaje genérico `An unexpected error occurred`, sin exponer el mensaje ni la clase de la excepción. | Alta | `GlobalExceptionHandler.handleGeneral` |
| REQ-ERR-003 | Un fallo de validación de un DTO responde 400 con `Validation failed` y un detalle `campo: mensaje` por cada error. | Media | `GlobalExceptionHandler.handleValidation` |

## 4. Requisitos no funcionales y de seguridad (SEC, DATA)

| ID | Descripción verificable | Prioridad | Origen |
|---|---|---|---|
| REQ-SEC-001 | La API no usa sesión HTTP (política `STATELESS`) y tiene CSRF deshabilitado porque la autenticación va en una cabecera con JWT. | Alta | `SecurityConfig.securityFilterChain` |
| REQ-SEC-002 | CORS solo admite una lista fija de orígenes, los métodos `GET`, `POST`, `PUT`, `PATCH`, `DELETE` y `OPTIONS`, y permite credenciales. | Media | `SecurityConfig.corsConfigurationSource` |
| REQ-SEC-003 | En `application.yml` el secreto JWT (`jwt.secret`) y la contraseña de la base de datos (`spring.datasource.password`) se leen de variables de entorno sin valor literal por defecto, y las claves de proveedores externos (OpenAI, Gemini, Cloudinary) solo tienen como valor por defecto uno vacío o el marcador `sk-not-configured`. | Alta | `backend/src/main/resources/application.yml` |
| REQ-DATA-001 | El esquema de la base de datos se gestiona con migraciones Flyway versionadas (V1 a V3) y en las pruebas se valida contra las entidades (`ddl-auto: validate`). | Alta | `backend/src/main/resources/db/migration/`; `backend/src/main/resources/application-test.yml` |

## 5. Ausencias detectadas (no son requisitos)

Lo siguiente **no existe en el código** y por eso no tiene ID de requisito. Se registra para que no se confunda con un control implementado. El detalle y su tratamiento están en el análisis de riesgos y en `docs/testing/hallazgos.md`.

- **Control no implementado:** límite de solicitudes (rate limiting) en login, registro, refresco y endpoints de IA. No hay librería ni filtro para ello.
- **Control no implementado:** revocación o rotación de tokens de refresco. Los tokens son *stateless* y no se guardan en base de datos.
- **Control no implementado:** distinción entre token de acceso y de refresco. Ambos son JWT con la misma clave y la validación no mira el tipo.
- **Control no implementado:** validación de los valores de `status` de una oferta (`ACTIVE`, `CLOSED`, `DRAFT`) y de las transiciones de estado de una postulación.
- **Control no implementado:** delimitación o saneamiento del texto de ofertas y de perfiles antes de insertarlo en los prompts de IA.
- **Riesgo de configuración:** el perfil activo por defecto es `dev` (`SPRING_PROFILES_ACTIVE:dev` en `application.yml`) y `application-dev.yml` define una contraseña de base de datos por defecto (`${DB_PASSWORD:sys}`), además de `show-sql: true` y registro `DEBUG`. Si un despliegue olvida fijar el perfil, usa esos valores.
- **Control no implementado:** auditoría de accesos o de cambios (no hay registro de auditoría).
