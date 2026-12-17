# Plan de pruebas — TrayectorIA (backend)

> Documentación inspirada en las prácticas de IEC 62304 / ISO 14971, aplicada de forma ligera a un proyecto personal. No constituye cumplimiento normativo.

## 1. Objetivo y alcance

Verificar que el backend (`backend/`, Kotlin + Spring Boot) cumple los requisitos de [`ESPECIFICACION_REQUISITOS.md`](../requisitos/ESPECIFICACION_REQUISITOS.md) y que los controles de los riesgos de [`ANALISIS_RIESGOS.md`](../riesgos/ANALISIS_RIESGOS.md) hacen lo que dicen. El estado de cada requisito está en la [matriz de trazabilidad](../trazabilidad/MATRIZ_TRAZABILIDAD.md); los resultados de la última ejecución, en el [informe de pruebas](INFORME_DE_PRUEBAS.md); los defectos encontrados, en [`hallazgos.md`](hallazgos.md).

**Dentro del alcance:** autenticación y tokens, control de acceso por rol y por propietario, ofertas, postulaciones, currículos y entrevistas con IA (con el proveedor sustituido), gestión de errores, perfiles, ofertas guardadas, imágenes, configuración y migraciones de base de datos.

## 2. Niveles de prueba

| Nivel | Qué verifica | Herramientas | Base de datos | Red |
|---|---|---|---|---|
| Unitaria | Lógica de un caso de uso o servicio aislado: reglas de negocio, validaciones, errores. | JUnit 5, Mockito (la que trae `spring-boot-starter-test`), un doble de prueba del puerto de IA (`FakeAiGenerationPort`), validador real de Bean Validation. | No | No |
| Integración | La aplicación completa con el pipeline de seguridad, los controladores, JPA y las migraciones sobre una base real. | JUnit 5, Spring Boot Test + MockMvc, Testcontainers con PostgreSQL 16. | Sí (contenedor) | No |

**Dónde están.** Unitarias nuevas: `backend/src/test/kotlin/com/edumora/trayectoria/unit/` (por tema: `auth`, `security`, `jobs`, `ai`, `profiles`, `error`, `config`, `support`). Unitarias previas: `ai/GeminiProviderTest`, `images/ImageProcessorTest`, `images/CloudinaryImageStorageTest`. Integración: las clases `*IntegrationTest`, que heredan de `BaseIntegrationTest`.

**Convenciones**

- Estructura Arrange–Act–Assert, un comportamiento por prueba, y nombres que describen el comportamiento.
- Nombres de prueba y código en inglés; documentación en español.
- Cada prueba lleva `// Verifies: REQ-XXX-NNN`. `scripts/check_traceability.py` comprueba que esos IDs existan y que la matriz sea coherente con ellos.
- Las pruebas **nunca** llaman a OpenAI, a Gemini ni a Cloudinary: la IA se sustituye por `FakeAiGenerationPort` (o por un `ChatClient` simulado), y Cloudinary por doubles HTTP.
- *Pruebas de caracterización*: donde el código tiene un defecto o una debilidad conocidos, una prueba, marcada en su nombre como `Finding HAL-xxx`, fija el comportamiento actual. Cuando se corrija el defecto, la prueba debe cambiarse para exigir el comportamiento correcto.
- Para objetos no se usan `any()` ni `eq()` de Mockito directamente, porque devuelven `null` y Kotlin lo rechaza en parámetros no nulos (`anyString()` sí, porque devuelve una cadena vacía); `unit/support/TestSupport.kt` ofrece los envoltorios `anyOf` y `eqTo`. No se añadió ninguna dependencia.

## 3. Qué no se prueba, y por qué

| Fuera del alcance | Motivo |
|---|---|
| Frontend (`frontend/`) | Es otro componente con otras herramientas; este plan cubre solo el backend. Lo que dependa de la interfaz (por ejemplo el aviso de «generado por IA») queda sin verificar. |
| Pruebas extremo a extremo con navegador | Requieren el frontend y un entorno completo. No se hizo. |
| Carga, rendimiento y concurrencia | El código no define requisitos de rendimiento ni de disponibilidad, y no se ha montado un entorno para medirlos. |
| Llamadas reales a OpenAI, Gemini o Cloudinary | Cuestan dinero, no son deterministas y exigen claves. Se prueba el comportamiento propio con dobles; **no** se prueba la calidad de las respuestas de la IA. |
| Pruebas de penetración y análisis de dependencias | Fuera del alcance de este trabajo; el análisis de riesgos lo declara. |
| Migraciones con datos existentes | Las pruebas de integración parten de una base vacía (riesgo RSK-009). |
| Cobertura de código | El proyecto no mide cobertura (no hay JaCoCo). Añadirlo requeriría un plugin nuevo; queda como propuesta. |
| Endpoints de voz (`/v1/interviews/voice/*`) y estadísticas de empresa | No se escribieron pruebas. Las estadísticas figuran como *Sin cobertura* (REQ-PROF-005); la voz no tiene requisito. |

## 4. Entorno

| Elemento | Valor |
|---|---|
| Lenguaje y versión | Kotlin, JDK 21 (Temurin) |
| Framework | Spring Boot 3.5.11 |
| Construcción | Gradle 8.14.4 (wrapper) |
| Base de datos en integración | PostgreSQL 16 (`postgres:16-alpine`) con Testcontainers; **Docker debe estar disponible** |
| Perfil de Spring | `test` (`application-test.yml`) |
| Ejecución automática | GitHub Actions, `ubuntu-latest` (trae Docker), workflow `.github/workflows/ci.yml` |

**Cómo ejecutarlas**

```bash
cd backend
./gradlew test      # solo las pruebas
./gradlew build     # compila y ejecuta las pruebas
python3 scripts/check_traceability.py   # desde la raíz del repositorio
```

El informe HTML queda en `backend/build/reports/tests/test/index.html`.

## 5. Criterios de entrada y de salida

**Entrada** (para ejecutar el conjunto completo)

1. El código compila.
2. Docker está disponible (para las pruebas de integración).
3. La especificación contiene los IDs de requisito que las pruebas referencian.

**Salida** (para dar una ejecución por buena)

1. `./gradlew build` termina sin pruebas fallidas, con errores ni omitidas.
2. `scripts/check_traceability.py` termina con éxito.
3. Todo requisito *Sin cobertura*, *Parcial* o con hallazgo asociado figura así en la matriz y en [`hallazgos.md`](hallazgos.md).
4. Los hallazgos nuevos están registrados con sus pasos para reproducirlos.

El CI aplica los criterios 1 y 2 en cada `push` y `pull request` que toque `backend/`, `docs/` o `scripts/`. Los criterios 3 y 4 son revisión humana; **no hay umbral de cobertura** ni otra puerta automática de calidad.

## 6. Cómo se mantiene al cambiar el código

- Un requisito nuevo: agregarlo a la especificación, escribir la prueba con su `// Verifies:` y regenerar o editar la fila de la matriz.
- Un hallazgo corregido: cambiar su prueba de caracterización para que exija el comportamiento correcto y marcar el hallazgo como cerrado.
- Un cambio de comportamiento sin prueba nueva debería hacer fallar al menos una prueba existente; si no la hace, falta una prueba.

## 7. Riesgos del propio plan

- **Pruebas de caracterización.** Pasan aunque el comportamiento sea incorrecto; solo son útiles si se leen junto a `hallazgos.md`.
- **Dobles de prueba.** Las pruebas unitarias simulan la base de datos y la IA; un fallo de integración entre capas solo lo detecta una prueba de integración, y esas son pocas (32).
- **Deriva de la documentación.** La matriz y la especificación están escritas a mano; el script solo detecta contradicciones con las pruebas, no que una descripción deje de ser cierta.
