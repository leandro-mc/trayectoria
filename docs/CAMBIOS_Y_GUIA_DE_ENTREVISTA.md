# Cambios realizados y guía para la entrevista

> Documentación inspirada en las prácticas de IEC 62304 / ISO 14971, aplicada de forma ligera a un proyecto personal. No constituye cumplimiento normativo.

Este documento es para ti, no para el repositorio público: **no está enlazado desde el README**. Explica en lenguaje simple qué se hizo, qué preguntas puede hacer un entrevistador de software médico y qué debes admitir sin rodeos.

## 0. Antes de la entrevista (20 minutos bien usados)

1. **Di claramente cómo se hizo.** Este trabajo lo ejecutó un asistente de IA (Claude) siguiendo tus instrucciones y revisión. Si te preguntan, dilo tal cual: es más creíble que lo contrario, y lo importante es que puedas explicar y defender lo que hay.
2. **Ejecuta las pruebas en tu equipo** (con Docker abierto): `cd backend && ./gradlew test`. Yo no pude correrlas en local; las cifras vienen de GitHub Actions. Verifica que te dan 182 aprobadas, o anota la diferencia.
3. **Lee tres pruebas:** `unit/auth/RefreshTokenUseCaseTest`, `unit/ai/InterviewUseCasesTest` y `unit/jobs/ApplyToJobOfferUseCaseTest`. Fíjate en el patrón Arrange–Act–Assert y en el comentario `// Verifies:`.
4. **Abre la matriz** (`docs/trazabilidad/MATRIZ_TRAZABILIDAD.md`) y sigue un requisito completo: por ejemplo REQ-APP-003 (no postular dos veces) → clase de código → pruebas → riesgo → estado.
5. **Lee dos hallazgos** en `docs/testing/hallazgos.md` (por ejemplo HAL-013 y HAL-019) para poder contar un caso real con sus pasos.
6. **Abre la pestaña Actions** del repositorio y mira una ejecución verde: es la evidencia de que todo corre sin tu equipo.

## 1. Qué se creó o cambió y por qué

Todo está en la rama `feature/quality-hardening`. No se tocó `main` ni `dev`, y **no se cambió el comportamiento de la aplicación**: solo pruebas, documentación y CI.

### CI y README

| Archivo | Qué es | Por qué |
|---|---|---|
| `.github/workflows/ci.yml` | Workflow de GitHub Actions. Comprueba la trazabilidad, compila con JDK 21, corre `./gradlew build` (con Testcontainers), publica los reportes de pruebas y escribe el resumen de resultados como anotaciones. | Que las pruebas corran solas en cada cambio y que haya evidencia pública. |
| `README.md`, `README.es.md` | Sección «Calidad y pruebas», insignia del CI y enlaces a la documentación. | Que quien llegue al repositorio vea cómo se prueba. |

### Pruebas (`backend/src/test/kotlin/com/edumora/trayectoria/`)

| Archivo(s) | Qué verifican | Por qué |
|---|---|---|
| `unit/support/TestSupport.kt` | Utilidades: envoltorios de Mockito para Kotlin, constructores de entidades de ejemplo y `FakeAiGenerationPort` (el doble de la IA). | Poder escribir pruebas sin añadir dependencias y asegurar que **ninguna prueba llama a OpenAI**. |
| `unit/auth/` (5 archivos) | Tokens JWT, login, refresco, registro, validación de los datos de entrada. | La autenticación es lo más sensible de la API. |
| `unit/security/` (5 archivos) | Filtro JWT, carga de usuarios, CORS, BCrypt, y que los controladores tengan sus `@PreAuthorize`. | Control de acceso: que el rol correcto haga lo correcto. |
| `unit/jobs/` (3 archivos) | Postular, cambiar estado, retirar postulación, ofertas y su propietario. | Reglas de negocio centrales y control de propiedad. |
| `unit/ai/` (4 archivos) | Generación de currículo y entrevistas con la IA sustituida; acceso a currículos; el proveedor de Spring AI con un `ChatClient` simulado. | Lo más novedoso y riesgoso del proyecto, sin gastar dinero ni depender de la red. |
| `unit/profiles/` (2 archivos) | Quién puede ver un perfil de candidato; propiedad de experiencia y educación. | Privacidad de datos de personas. |
| `unit/error/`, `unit/config/` | Traducción de errores a códigos HTTP y mensajes seguros; reglas sobre los archivos de configuración. | Que los errores no filtren detalles y que no haya secretos escritos en la configuración. |
| `security/StatelessApiIntegrationTest.kt` | Prueba de integración: la API no crea sesión ni cookies. | Verificar la política *stateless*. |
| Pruebas existentes (13 archivos) | Solo se les añadió el comentario `// Verifies: REQ-…`. | Enlazarlas con la matriz de trazabilidad. |

### Documentación y script

| Archivo | Qué es | Por qué |
|---|---|---|
| `docs/requisitos/ESPECIFICACION_REQUISITOS.md` | 62 requisitos con ID, prioridad y el código donde se implementan. | Saber qué debe hacer el sistema de forma comprobable. |
| `docs/trazabilidad/MATRIZ_TRAZABILIDAD.md` | Cada requisito → implementación → pruebas → riesgo → estado, con las brechas. | Mostrar qué está probado y qué no. |
| `scripts/check_traceability.py` | Falla si pruebas, requisitos y matriz se contradicen. Corre primero en el CI. | Que la matriz no mienta ni se quede vieja sin que se note. |
| `docs/riesgos/ANALISIS_RIESGOS.md` | 15 riesgos con escala 1–3, controles existentes (con archivo o prueba), brechas, controles propuestos y riesgo residual. | Pensar qué puede salir mal, con evidencia. |
| `docs/testing/PLAN_DE_PRUEBAS.md` | Alcance, niveles, lo que no se prueba y por qué, entorno, criterios de entrada y salida. | Decir cómo se prueba y hasta dónde. |
| `docs/testing/INFORME_DE_PRUEBAS.md` | Resultados reales de la última ejecución (182 de 182) y limitaciones. | Evidencia, no promesas. |
| `docs/testing/hallazgos.md` | 25 defectos o debilidades con pasos para reproducirlos. Ninguno corregido. | Lo que se encontró, sin arreglarlo en silencio. |

## 2. Diez preguntas que podrían hacerte

Las respuestas son cortas y solo se apoyan en lo que se hizo.

**1. ¿Qué es una matriz de trazabilidad y por qué la hiciste?**
Es una tabla que conecta cada requisito con el código que lo implementa y con las pruebas que lo verifican. Sirve para responder dos preguntas: «¿está probado esto?» y «¿para qué es esta prueba?». La mía tiene 62 requisitos: 49 verificados, 12 parciales y 1 sin cobertura (las estadísticas de empresa). Las brechas están escritas, no escondidas.

**2. ¿Cómo sabes que la matriz es cierta?**
No me fío de la memoria: cada prueba lleva un comentario `// Verifies: REQ-…`, y un script comprueba en el CI que los IDs existan, que ningún requisito «verificado» se quede sin prueba y que la lista de pruebas de la matriz coincida con el código. Lo que el script no puede saber es si la *descripción* de un requisito sigue siendo cierta; eso depende de una revisión humana.

**3. ¿Por qué escribiste estas pruebas y no otras?**
Las elegí por riesgo: autenticación y tokens, control de acceso por rol y por propietario, reglas de postulación y la integración con la IA, que mueve datos personales y puede dar resultados erróneos. No busqué un porcentaje de cobertura: busqué que las reglas que más daño pueden hacer estén comprobadas.

**4. Dices que hay pruebas que pasan aunque el código tiene un defecto. ¿Cómo es eso?**
Son pruebas de caracterización: fijan lo que el código hace hoy y su nombre dice «Finding HAL-xxx». Por ejemplo, que un refresh token se acepte como token de acceso. La prueba pasa, y precisamente por eso hay que leerla junto al hallazgo. Cuando se corrija el defecto, esa prueba fallará y se cambiará para exigir lo correcto. La regla era no cambiar el comportamiento de la aplicación, y esta es la forma de dejar el problema documentado sin arreglarlo a escondidas.

**5. ¿Qué cobertura de código tienes?**
No la sé, porque el proyecto no la mide (no hay JaCoCo) y no quise agregar un plugin sin justificarlo. Lo que sí puedo decir son los recuentos de requisitos por estado y que hay 182 pruebas pasando. Medir la cobertura sería uno de los siguientes pasos.

**6. ¿Qué diferencia hay entre verificación y validación, y cuál hiciste?**
Verificación es comprobar que construimos el sistema *bien* respecto a sus requisitos; validación es comprobar que construimos el sistema *correcto* para los usuarios. Hice verificación: pruebas automáticas contra requisitos. **No hice validación**: no hay pruebas con usuarios reales ni se evaluó la calidad de las respuestas de la IA.

**7. ¿Qué riesgos quedan y cuáles son los más graves?**
Quedan cuatro altos: el envío de datos personales al proveedor de IA (RSK-003), tokens que no se pueden revocar (RSK-004), falta de límite de solicitudes (RSK-007) y que al iniciar una entrevista se devuelve el contexto interno de la empresa (RSK-013). Cada uno tiene controles propuestos y ninguno está resuelto. Las probabilidades y severidades son juicios míos con una escala de 1 a 3, no datos medidos.

**8. ¿Cumple tu proyecto con IEC 62304 o ISO 14971?**
No, y no lo afirmo. Tomé ideas de esas normas y las apliqué en pequeño: requisitos con ID, trazabilidad, análisis de riesgos con controles y riesgo residual. Faltan cosas esenciales de verdad: clasificación de seguridad del software, gestión de componentes de terceros (SOUP), control formal de cambios, revisiones independientes, proceso de liberación y gestión de la configuración. Lo que hice es un ejercicio honesto a escala personal.

**9. La IA es un componente que no controlas. ¿Cómo la trataste?**
La tratamos como una dependencia externa que puede fallar o equivocarse. El código ya la aislaba detrás de un puerto (`AiGenerationPort`), y eso permitió probar con un doble de prueba y estar seguro de que ninguna prueba llama a OpenAI. Probé lo que es mío: qué se envía (por ejemplo, que el correo y el teléfono no salen), qué se guarda, qué pasa si el proveedor falla o responde algo que no es JSON. **No** probé la calidad de lo que diría un modelo real.

**10. ¿Qué encontraste y qué falta por hacer?**
Encontré 25 hallazgos y no corregí ninguno a propósito. Tres que explicaría: HAL-013 (al iniciar una entrevista se devuelve un mensaje interno con las instrucciones de la empresa), HAL-014 (una empresa puede leer currículos de candidatos que no postularon a sus ofertas, según las anotaciones del controlador) y HAL-019 (una cuenta deshabilitada conserva acceso con un token vigente). Con más tiempo haría esto: arreglar los hallazgos en cambios separados, medir cobertura, agregar pruebas de integración de las rutas por rol que faltan, probar migraciones con datos y poner límites de solicitudes.

## 3. Limitaciones que debes admitir sin rodeos

1. **No es cumplimiento normativo.** Está inspirado en las normas, no las cumple (pregunta 8).
2. **Los requisitos se derivaron del código ya escrito**, no al revés. Eso permite verificar que el código hace lo que dice, pero **no puede detectar un requisito que falte**: si el sistema debería hacer algo que nadie programó, esta documentación no lo ve.
3. **Cobertura de código sin medir.** No tengo un porcentaje.
4. **Las cifras vienen de GitHub Actions.** Quien hizo este trabajo no pudo ejecutar `./gradlew test` en local ni descargar los logs completos del CI; por eso el workflow escribe los totales como anotaciones. Las 182 pruebas pasaron en una ejecución por commit; no se repitió para buscar pruebas intermitentes.
5. **25 hallazgos siguen abiertos.** Y varias pruebas pasan porque documentan un comportamiento débil.
6. **Las probabilidades y severidades del análisis de riesgos son estimaciones propias**, sin datos de uso real.
7. **No se revisó el frontend ni el despliegue real.** Cosas como el aviso de «generado por IA» o el uso de HTTPS no están verificadas.
8. **Solo 32 pruebas de integración.** El resto son unitarias con dobles, así que un fallo de integración entre capas puede no verse. REQ-ROLE-001 está probado solo en algunas rutas.
9. **La matriz se generó con un script auxiliar que no está en el repositorio.** Hoy en el repositorio solo hay el script que *verifica* la matriz; si añades requisitos, la edición de la matriz es manual.
10. **No se probó la calidad de las respuestas de la IA ni se hizo validación con usuarios.**
11. **Hay un hallazgo cuyo recorrido completo por HTTP no se ejecutó** (HAL-014): se dedujo leyendo las reglas de URL y las anotaciones `@PreAuthorize`, y la prueba cubre el caso de uso.
