# Informe de pruebas — TrayectorIA (backend)

> Documentación inspirada en las prácticas de IEC 62304 / ISO 14971, aplicada de forma ligera a un proyecto personal. No constituye cumplimiento normativo.

Este informe recoge los resultados **reales** de la última ejecución completa. Los números salen de los reportes JUnit de esa ejecución en GitHub Actions; no se estimó ninguno. El plan está en [`PLAN_DE_PRUEBAS.md`](PLAN_DE_PRUEBAS.md).

## 1. Ejecución

| Dato | Valor |
|---|---|
| Comando | `./gradlew build --no-daemon --console=plain` en `backend/` (el workflow `Backend CI`), más `python3 scripts/check_traceability.py` |
| Dónde | GitHub Actions, `ubuntu-latest`, JDK 21 (Temurin), Docker del runner para Testcontainers |
| Ejecución | run `49983989161` del workflow `Backend CI` |
| Commit | `15f7ddb` de la rama `feature/quality-hardening` |
| Fecha | 2026-12-17 05:28 UTC (2026-12-16 23:28 hora de Costa Rica) |
| Duración | `./gradlew build`: 2 min 1 s; el trabajo completo: 2 min 18 s |
| Resultado | **Éxito** |

## 2. Resultados

| Total | Aprobadas | Fallidas | Con error | Omitidas |
|---|---|---|---|---|
| 182 | 182 | 0 | 0 | 0 |

| Nivel | Pruebas |
|---|---|
| Integración (Testcontainers + PostgreSQL) | 32 |
| Unitarias previas (`GeminiProviderTest`, `ImageProcessorTest`, `CloudinaryImageStorageTest`) | 17 |
| Unitarias nuevas (paquete `unit`) | 133 |

La comprobación de trazabilidad de esa misma ejecución:

```text
Requirements: 62 | with tests: 61 | declared 'Sin cobertura': 1 ['REQ-PROF-005']
Traceability OK: specification, tests and matrix agree.
```

Estado de los 62 requisitos según la [matriz](../trazabilidad/MATRIZ_TRAZABILIDAD.md): **49 Verificado**, **12 Parcial**, **1 Sin cobertura**. Son recuentos de filas, no cobertura de código.

### Salida real (resumen por clase de la ejecución)

Texto copiado de las anotaciones que el propio workflow genera a partir de los reportes JUnit (`build/test-results/test/*.xml`). Los nombres son los `@DisplayName` de cada clase; el tiempo es de esa ejecución.

```text
Total: 182 | Passed: 182 | Failed: 0 | Errors: 0 | Skipped: 0
com.edumora.trayectoria.ai.GeminiProviderTest: tests=7 failures=0 errors=0 skipped=0 time=0.75s
POST /v1/auth/login: tests=3 failures=0 errors=0 skipped=0 time=1.25s
POST /v1/auth/refresh: tests=2 failures=0 errors=0 skipped=0 time=0.16s
POST api/v1/auth/register/candidate: tests=3 failures=0 errors=0 skipped=0 time=0.30s
POST /v1/auth/register/company: tests=1 failures=0 errors=0 skipped=0 time=0.11s
Auth API: tests=0 failures=0 errors=0 skipped=0 time=0.00s
com.edumora.trayectoria.candidate.CandidateProfileIntegrationTest$Education: tests=1 failures=0 errors=0 skipped=0 time=0.16s
com.edumora.trayectoria.candidate.CandidateProfileIntegrationTest$Languages: tests=1 failures=0 errors=0 skipped=0 time=0.16s
Work Experience: tests=1 failures=0 errors=0 skipped=0 time=0.21s
Candidate Profile API: tests=2 failures=0 errors=0 skipped=0 time=0.33s
Cloudinary image storage: tests=4 failures=0 errors=0 skipped=0 time=0.10s
Profile image processing: tests=6 failures=0 errors=0 skipped=0 time=0.97s
Profile Images API: tests=3 failures=0 errors=0 skipped=0 time=1.03s
Job Offer — Full Application Flow: tests=3 failures=0 errors=0 skipped=0 time=1.25s
Public Profiles API: tests=3 failures=0 errors=0 skipped=0 time=0.62s
Saved Offers API: tests=1 failures=0 errors=0 skipped=0 time=0.35s
Security — Access Control: tests=7 failures=0 errors=0 skipped=0 time=0.41s
Security — Stateless API: tests=1 failures=0 errors=0 skipped=0 time=0.12s
Curriculum access and base curriculum (unit): tests=11 failures=0 errors=0 skipped=0 time=0.10s
GenerateCurriculumUseCase (unit, AI provider replaced by a fake): tests=11 failures=0 errors=0 skipped=0 time=0.07s
Interview use cases (unit, AI provider replaced by a fake): tests=16 failures=0 errors=0 skipped=0 time=0.05s
SpringAiProvider (unit, ChatClient replaced by a mock): tests=5 failures=0 errors=0 skipped=0 time=0.27s
JwtService (unit): tests=10 failures=0 errors=0 skipped=0 time=0.01s
LoginUseCase (unit): tests=2 failures=0 errors=0 skipped=0 time=0.00s
RefreshTokenUseCase (unit): tests=6 failures=0 errors=0 skipped=0 time=0.01s
Registration use cases (unit): tests=4 failures=0 errors=0 skipped=0 time=0.27s
Request DTO validation (unit): tests=9 failures=0 errors=0 skipped=0 time=0.04s
Configuration files (unit): tests=6 failures=0 errors=0 skipped=0 time=0.02s
GlobalExceptionHandler (unit): tests=6 failures=0 errors=0 skipped=0 time=0.17s
Application management use cases (unit): tests=9 failures=0 errors=0 skipped=0 time=0.02s
ApplyToJobOfferUseCase (unit): tests=6 failures=0 errors=0 skipped=0 time=0.01s
JobOfferUseCase (unit): tests=9 failures=0 errors=0 skipped=0 time=0.02s
Education and work experience, ownership of entries (unit): tests=4 failures=0 errors=0 skipped=0 time=0.01s
GetPublicProfileUseCase, access to candidate profiles (unit): tests=2 failures=0 errors=0 skipped=0 time=0.00s
Controller @PreAuthorize annotations (unit): tests=4 failures=0 errors=0 skipped=0 time=0.00s
JwtAuthenticationFilter (unit): tests=7 failures=0 errors=0 skipped=0 time=0.02s
SecurityConfig beans (unit): tests=3 failures=0 errors=0 skipped=0 time=0.35s
UserDetailsServiceImpl (unit): tests=3 failures=0 errors=0 skipped=0 time=0.00s
```

El detalle por prueba (cada nombre, resultado y tiempo) está en el artefacto `backend-test-reports` de la ejecución y en las anotaciones «Test cases» de su check run.

## 3. Cómo se llegó a esa cifra

| Commit | Qué cambió | Pruebas | Resultado |
|---|---|---|---|
| `3ea37a4` | Línea base, sin pruebas nuevas | 48 | 48 aprobadas |
| `cc2cafc` | Lote 1 de pruebas unitarias | 96 | 96 aprobadas |
| `2b6c488` | Lote 2 de pruebas unitarias | 179 | **178 aprobadas, 1 fallida** |
| `44b6a6e` | Corrección de la prueba fallida | 179 | 179 aprobadas |
| `bbc9b52` | Tres pruebas de caracterización más | 182 | 182 aprobadas |
| `15f7ddb` | Solo documentación | 182 | 182 aprobadas |

La única falla fue un error **de la propia prueba** (`InterviewUseCasesTest#start interview`): al volver a definir un `save` simulado, Mockito ejecutó la respuesta anterior con un valor de relleno y la lista registrada tenía un elemento de más. No era un defecto de la aplicación y se corrigió en `44b6a6e`.

La línea base de 48 pruebas tardaba unos 2 min 33 s en `./gradlew build` en su primera ejecución en Actions (commit `0ee54b8`). Las 134 pruebas nuevas, casi todas unitarias, no alargaron de forma notable el tiempo total.

## 4. Hallazgos

Las pruebas y la lectura del código dejaron **25 hallazgos abiertos**, ninguno corregido a propósito (ver [`hallazgos.md`](hallazgos.md)). 21 de ellos tienen una prueba de caracterización (marcada `Finding HAL-xxx` en su nombre) que hoy pasa documentando el comportamiento; los otros cuatro (HAL-003, HAL-007, HAL-008 y HAL-020) se basan en la lectura del código o en una prueba de integración que ya existía.

Que las 182 pruebas pasen **no** significa que no haya defectos: significa que el comportamiento actual coincide con lo que las pruebas afirman, y varias de ellas afirman a propósito comportamientos débiles.

## 5. Limitaciones conocidas

1. **No se midió cobertura de código.** El proyecto no usa JaCoCo y este trabajo no añadió dependencias ni plugins. Por eso este informe no da ningún porcentaje. Lo más cercano es el recuento de requisitos por estado (sección 2).
2. **No ejecuté `./gradlew test` en un entorno local.** El entorno donde se hizo el trabajo no tiene Docker ni acceso a los repositorios de Gradle y Maven. Todas las cifras vienen de GitHub Actions. Para repetirlo en un equipo con Docker: `cd backend && ./gradlew test`.
3. **No pude descargar los logs completos de Actions** (el almacenamiento de logs estaba bloqueado desde ese entorno). Por eso el workflow escribe los totales y los errores como anotaciones del check run, que sí se pueden leer por la API.
4. **Una sola ejecución por commit.** No se repitió para detectar pruebas intermitentes. Las pruebas unitarias no dependen del reloj ni de la red, salvo que `GetBaseCurriculumUseCase` usa el idioma del servidor (HAL-022); esas pruebas fijan el idioma a inglés.
5. **Las pruebas con IA usan dobles.** Verifican la lógica propia (qué se envía, qué se guarda, cómo se manejan los errores), no la calidad ni la veracidad de lo que un modelo real respondería.
6. **Pocas pruebas de integración (32).** Las reglas de acceso por rol están probadas por ruta solo en las rutas de `/v1/candidates/me`, `/v1/companies/me`, crear oferta y postular (REQ-ROLE-001 figura como Parcial).
7. **Sin pruebas de frontend, extremo a extremo, carga ni penetración.**
8. **Las pruebas de caracterización fallarán a propósito** cuando se corrija el hallazgo correspondiente y habrá que actualizarlas.
