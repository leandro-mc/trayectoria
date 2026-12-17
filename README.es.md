# TrayectorIA

> Read in English: [README.md](README.md)

[![Backend CI](https://github.com/leandro-mc/trayectoria/actions/workflows/backend-ci.yml/badge.svg)](https://github.com/leandro-mc/trayectoria/actions/workflows/backend-ci.yml) [![Frontend CI](https://github.com/leandro-mc/trayectoria/actions/workflows/frontend-ci.yml/badge.svg)](https://github.com/leandro-mc/trayectoria/actions/workflows/frontend-ci.yml) [![Compose smoke test](https://github.com/leandro-mc/trayectoria/actions/workflows/compose-smoke.yml/badge.svg)](https://github.com/leandro-mc/trayectoria/actions/workflows/compose-smoke.yml)

**Plataforma de networking laboral con IA** que conecta candidatos con empresas. Los candidatos arman su perfil, obtienen un CV generado con IA a medida de una oferta y practican entrevistas simuladas; las empresas publican ofertas y gestionan postulaciones.

Este monorepo contiene las dos partes del proyecto, conservando el historial completo de commits de cada una:

| Carpeta | Qué es | Stack |
|---|---|---|
| [`backend/`](backend) | API REST, seguridad, integración con IA y persistencia | Kotlin, Java 21, Spring Boot 3.5, Spring AI, PostgreSQL, Gradle |
| [`frontend/`](frontend) | Cliente web para candidatos y empresas | Next.js 16, React 19, TypeScript, Tailwind CSS 4, shadcn/ui |

## Capturas

La aplicación corriendo en local con sus datos de ejemplo (las personas y empresas son ficticias).

<img src="docs/screenshots/job-search.png" alt="Búsqueda de empleos con la lista de ofertas junto a la seleccionada">
<p align="center"><sub><b>Búsqueda de empleos</b>: filtros, lista y detalle en la misma pantalla.</sub></p>

<table>
  <tr>
    <td width="50%" valign="top"><img src="docs/screenshots/candidate-dashboard.png" alt="Inicio del candidato con totales y gráficas"><br><sub><b>Inicio del candidato</b>: estado de las postulaciones, actividad semanal y habilidades más pedidas.</sub></td>
    <td width="50%" valign="top"><img src="docs/screenshots/company-dashboard.png" alt="Inicio de la empresa con totales y gráficas"><br><sub><b>Inicio de la empresa</b>: postulaciones recibidas y ofertas con más postulantes.</sub></td>
  </tr>
  <tr>
    <td width="50%" valign="top"><img src="docs/screenshots/ai-resume.png" alt="CV generado con IA para una oferta"><br><sub><b>CV con IA</b> adaptado a una oferta concreta.</sub></td>
    <td width="50%" valign="top"><img src="docs/screenshots/ai-interview.png" alt="Chat de una entrevista simulada"><br><sub><b>Entrevista simulada con IA</b> en formato chat.</sub></td>
  </tr>
  <tr>
    <td width="50%" valign="top"><img src="docs/screenshots/candidate-profile.png" alt="Perfil de un candidato visto por una empresa"><br><sub><b>Perfil del candidato</b>, como lo ve una empresa.</sub></td>
    <td width="50%" valign="top"><img src="docs/screenshots/dark-mode.png" alt="Oferta a pantalla completa en modo oscuro"><br><sub><b>Oferta a pantalla completa</b> en modo oscuro.</sub></td>
  </tr>
</table>

<img src="docs/screenshots/mobile.png" alt="Tres pantallas de teléfono: inicio, lista de empleos y detalle">
<p align="center"><sub><b>Adaptable</b>: la misma aplicación en el teléfono.</sub></p>

## Funcionalidades

**Candidatos**
- Catálogo público de ofertas con búsqueda, registro e inicio de sesión
- Perfil con experiencia, educación, habilidades e idiomas
- Postulaciones con seguimiento de estado y ofertas guardadas
- **CV generado con IA** a medida de una oferta
- **Entrevistas simuladas con IA**, en formato chat, guiadas por las instrucciones de la oferta

**Empresas**
- Dashboard con estadísticas de la empresa
- Creación y edición de ofertas
- Revisión de postulaciones y cambio de su estado

**Plataforma**
- Dos roles (candidato / empresa) con autenticación JWT, refresh tokens y protección de rutas por rol
- Tema claro / oscuro
- Entrevistas por voz: planificadas (la API solo expone un feature flag por ahora)

## Puntos destacados

- **Backend orientado a casos de uso:** una clase por caso de uso en `application/`, la IA detrás de un puerto de salida, JPA y seguridad en `infrastructure/`, controladores y mappers MapStruct en `web/`.
- **Migraciones de base de datos con Flyway** y tests de integración con **JUnit 5 + Testcontainers**.
- **Proveedor de IA intercambiable:** la generación de CV y la simulación de entrevistas están detrás de un puerto, con dos implementaciones: **OpenAI** (vía Spring AI, la opción por defecto) y **Google Gemini**. Se elige con una sola variable, `AI_PROVIDER=openai|gemini`.
- **Frontend organizado por feature:** cada módulo de dominio (auth, candidate, company, jobs, applications, ai…) tiene su propio `api/`, `components/`, `hooks/` y `schemas/`. Flujo de datos: componente → hook propio (TanStack Query) → función de API → cliente Axios → backend.
- Formularios validados con React Hook Form + Zod; estado de servidor con TanStack Query; estado de cliente con Zustand.
- Documentación interactiva de la API con SpringDoc / Swagger UI, más configuración de Docker y despliegue en Railway.

## Arquitectura

TrayectorIA es un monorepo con dos aplicaciones desplegables: un cliente **Next.js** y una API REST **Spring Boot** sin estado con **PostgreSQL**, y un proveedor de IA intercambiable. Los diagramas siguen el código de este repositorio y se generan desde [`docs/architecture/src`](docs/architecture/src).

### Visión general

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/architecture/01-system-architecture-dark.png">
  <img src="docs/architecture/01-system-architecture.png" alt="Arquitectura del sistema: candidatos y empresas, Next.js en Vercel, Spring Boot en Railway, PostgreSQL, proveedores de IA y Cloudinary" width="100%">
</picture>
<p align="center"><sub>Candidatos y empresas usan la app Next.js, que habla con una API sin estado dueña de PostgreSQL y de los proveedores de IA.</sub></p>

### Backend

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/architecture/04-backend-architecture-dark.png">
  <img src="docs/architecture/04-backend-architecture.png" alt="Capas del backend: web, application con casos de uso y puertos de salida, infrastructure" width="100%">
</picture>
<p align="center"><sub>Una clase por caso de uso. Los servicios externos (LLM, almacenamiento de imágenes, voz) están tras puertos de salida; la persistencia pasa por repositorios de Spring Data.</sub></p>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/architecture/07-ai-flow-dark.png">
  <img src="docs/architecture/07-ai-flow.png" alt="Funciones de IA: generación de CV y entrevistas simuladas tras AiGenerationPort con proveedores OpenAI y Gemini" width="100%">
</picture>
<p align="center"><sub>**Funciones de IA.** El CV a medida y las entrevistas simuladas comparten un puerto; `AI_PROVIDER=openai|gemini` elige el adaptador al arrancar.</sub></p>

### Frontend

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/architecture/05-frontend-architecture-dark.png">
  <img src="docs/architecture/05-frontend-architecture.png" alt="Flujo de datos del frontend y adaptador de Axios del modo demo" width="100%">
</picture>
<p align="center"><sub>Módulos por funcionalidad con un único flujo de datos. En modo demo, un adaptador de Axios sustituye la red por un mock en el navegador, así la app se publica gratis.</sub></p>

### Seguridad

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/architecture/06-auth-flow-dark.png">
  <img src="docs/architecture/06-auth-flow.png" alt="Flujo de autenticación: login, guarda de rutas, JWT Bearer, refresh ante 401" width="100%">
</picture>
<p align="center"><sub>JWT sin estado con control de roles en el borde de Next.js y en Spring Security; los 401 concurrentes comparten un solo refresh.</sub></p>

### Modelo de datos

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/architecture/08-data-model-dark.png">
  <img src="docs/architecture/08-data-model.png" alt="Diagrama entidad-relación de las 20 tablas de PostgreSQL" width="100%">
</picture>
<p align="center"><sub>20 tablas creadas por las migraciones Flyway V1–V3. Las líneas punteadas son `ON DELETE SET NULL`; el resto hace cascade.</sub></p>

### Despliegue y entornos

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/architecture/02-deployment-dark.png">
  <img src="docs/architecture/02-deployment.png" alt="Topología de despliegue: monorepo de GitHub hacia Vercel y Railway" width="100%">
</picture>
<p align="center"><sub>Un monorepo, dos despliegues: `frontend/` en Vercel y `backend/` como imagen Docker en Railway. Las variables `NEXT_PUBLIC_*` se fijan al compilar.</sub></p>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/architecture/03-local-environment-dark.png">
  <img src="docs/architecture/03-local-environment.png" alt="Entorno local con Docker Compose: base de datos, backend, frontend y jobs de datos demo" width="100%">
</picture>
<p align="center"><sub>`docker compose up --build` levanta todo el stack y carga datos de demostración ficticios.</sub></p>

### CI/CD

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/architecture/09-ci-cd-pipeline-dark.png">
  <img src="docs/architecture/09-ci-cd-pipeline.png" alt="Pipeline CI/CD: tres workflows de GitHub Actions y los despliegues en Vercel y Railway" width="100%">
</picture>
<p align="center"><sub>Tres workflows verifican los push y pull requests de `dev` y `main`: **Backend CI** (build con Gradle y JUnit 5 con Testcontainers), **Frontend CI** (lint, tipos y builds contra una API y en modo demo con verificación del bundle) y, solo para `main`, un **smoke test con Compose** (`docker compose up`, jobs de datos, login demo), que además comprueba que ambas imágenes Docker compilan. Los filtros por carpeta, la cancelación de runs obsoletos y saltar los borradores mantienen el gasto bajo. Los despliegues vienen de las integraciones Git de Vercel y Railway.</sub></p>

<sub>Diagramas hechos con [stack-diagram](https://github.com/caru-ini/stack-diagram); los logos son marcas de sus propietarios. GitHub elige la versión clara u oscura según tu tema.</sub>

## Ejecutar con Docker (recomendado)

El único requisito es **Docker** (con Compose). No hace falta JDK, Gradle ni Node.

```bash
git clone https://github.com/leandro-mc/trayectoria.git
cd trayectoria
docker compose up --build
```

Después abrí **http://localhost:3000**. El primer build descarga dependencias y tarda unos minutos. En el primer arranque dos servicios de una sola ejecución cargan datos de demo ficticios (empresas, candidatos con perfil completo, ofertas, postulaciones en todos los estados, ofertas guardadas y contenido de IA pre-escrito), para que cada pantalla tenga algo que mostrar desde el principio.

**Cuentas de demo** (contraseña para todas: `Demo1234!`)

| Rol | Email | Qué vas a ver |
|---|---|---|
| Candidata | `sofia@demo.trayectoria.dev` | Perfil completo, 4 postulaciones, ofertas guardadas, CVs adaptados y 2 entrevistas simuladas |
| Candidato | `mateo@demo.trayectoria.dev` | Perfil backend junior, 3 postulaciones, un CV adaptado |
| Candidata | `camila@demo.trayectoria.dev` | Perfil QA / datos, 3 postulaciones |
| Empresa | `nimbus@demo.trayectoria.dev` | 4 ofertas (una en borrador), postulantes por revisar |
| Empresa | `verde@demo.trayectoria.dev` | 3 ofertas, postulantes en distintos estados |
| Empresa | `cordillera@demo.trayectoria.dev` | 3 ofertas (una cerrada) |

| Servicio | URL |
|---|---|
| App web | http://localhost:3000 |
| API | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/api/swagger-ui/index.html |
| PostgreSQL | `localhost:5434` (`trayectoria` / `trayectoria`) |

**Funciones de IA:** todo funciona sin clave de IA y los CVs y entrevistas de demo ya vienen cargados. Para generar CVs nuevos o hacer entrevistas simuladas nuevas, copiá [`.env.example`](.env.example) a `.env` y elegí un proveedor:

```bash
# OpenAI (por defecto)
OPENAI_API_KEY=sk-...

# o Google Gemini (clave gratuita en https://aistudio.google.com/apikey)
AI_PROVIDER=gemini
GEMINI_API_KEY=...
```

Después `docker compose up -d` de nuevo. El modelo se cambia con `OPENAI_MODEL` / `GEMINI_MODEL`.

**Fotos y logos:** funcionan sin configurar nada, guardados en la base de datos. Para usar [Cloudinary](https://cloudinary.com) completá en `.env` las tres variables `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY` y `CLOUDINARY_API_SECRET`.

Comandos útiles:

```bash
docker compose up --build -d      # correr en segundo plano
docker compose logs -f backend    # ver los logs de la API
docker compose down               # detener (los datos quedan en un volumen)
docker compose down -v            # detener y borrar la base; los datos de demo se recargan en el próximo up
```

Los puertos, las credenciales de la BD, el secreto JWT y `SEED_DEMO_DATA=false` (arrancar con la base vacía) se configuran en `.env`. El seed es idempotente y también se puede ejecutar a mano contra cualquier instancia en marcha: `node seed/seed.mjs` (API) y `psql -f seed/ai-demo.sql` (contenido de IA).

## Ejecutar sin Docker

Requisitos: JDK 21, Docker (solo para PostgreSQL) y Node.js 20+. Para las funciones de IA hace falta una API key de OpenAI o Gemini (`AI_PROVIDER`).

```bash
git clone https://github.com/leandro-mc/trayectoria.git
cd trayectoria

# 1. Backend  (API en http://localhost:8080/api, Swagger UI en /api/swagger-ui/index.html)
cd backend
cp .env.example .env          # BD, secreto JWT, proveedor de IA + clave
docker compose up -d          # solo PostgreSQL
./gradlew bootRun

# 2. Frontend (otra terminal, app en http://localhost:3000)
cd frontend
cp .env.example .env          # NEXT_PUBLIC_API_URL=http://localhost:8080/api
npm install
npm run dev
```

Más detalle en el README de cada proyecto: [backend](backend/README.es.md) · [frontend](frontend/README.es.md).

## Calidad y pruebas

[![Backend CI](https://github.com/leandro-mc/trayectoria/actions/workflows/ci.yml/badge.svg)](https://github.com/leandro-mc/trayectoria/actions/workflows/ci.yml)

El backend tiene pruebas unitarias (sin base de datos ni red) y pruebas de integración con **JUnit 5 + Testcontainers** (PostgreSQL real en un contenedor, por lo que **Docker debe estar corriendo**). Las pruebas nunca llaman a un proveedor de IA real.

```bash
cd backend
./gradlew test      # solo las pruebas
./gradlew build     # compila y corre las pruebas
```

El informe HTML queda en `backend/build/reports/tests/test/index.html`. En GitHub, el workflow [`Backend CI`](.github/workflows/ci.yml) corre `./gradlew build` en cada push y pull request que toque `backend/`, y publica los reportes de pruebas como artefacto.

Documentación de calidad (inspirada en IEC 62304 / ISO 14971, aplicada de forma ligera; no constituye cumplimiento normativo): [requisitos](docs/requisitos/ESPECIFICACION_REQUISITOS.md), [matriz de trazabilidad](docs/trazabilidad/MATRIZ_TRAZABILIDAD.md), [análisis de riesgos](docs/riesgos/ANALISIS_RIESGOS.md), [plan de pruebas](docs/testing/PLAN_DE_PRUEBAS.md), [informe de pruebas](docs/testing/INFORME_DE_PRUEBAS.md) y [hallazgos](docs/testing/hallazgos.md). La coherencia entre requisitos, pruebas y matriz se comprueba con `python3 scripts/check_traceability.py`.

## Notas del repositorio

Este repositorio se armó uniendo los antiguos `trayectoria-backend` y `trayectoria-web` (reescritos dentro de `backend/` y `frontend/`) para conservar el historial de ambos: `git log -- backend` y `git log -- frontend` muestran los commits propios de cada proyecto. Las antiguas ramas laterales (ya integradas) se conservan como `backend/develop` y `frontend/develop`.

## Licencia

[MIT](backend/LICENSE)
