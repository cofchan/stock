# Repository Guidelines

## Project Structure & Module Organization

- `backend/` contains the Java 25 Spring Boot API. Under `backend/src/main/java/com/stock/`, `api/` handles REST routes and errors, while `service/` handles Yahoo Finance calls, data mapping, and fallbacks. Backend configuration lives in `backend/src/main/resources/application.yml`.
- `frontend/` contains the Vue 3 dashboard. `src/App.vue` owns the dashboard and chart, `src/main.js` mounts the app, and `src/style.css` holds shared styles. `index.html` is the Vite entry point.
- Keep supported history ranges aligned across the UI, backend mapping, and README.

## Build, Test, and Development Commands

- From `backend/`, run `mvn spring-boot:run` to start the API on port 8080. Use `mvn clean test` for a clean compile and test run, or `mvn package` to build the application JAR.
- From `frontend/`, run `npm ci` to install locked dependencies and `npm run dev` to serve the dashboard on port 5173. Vite proxies `/api` to the backend.
- Run `npm run build` in `frontend/` to generate `dist/`, then `npm run preview` to preview the build locally. If you change the backend port, update the target in `frontend/vite.config.js`.

## Coding Style & Naming Conventions

Use four spaces in Java and two in Vue and JavaScript. Use PascalCase for Java classes and Vue component filenames, and camelCase for methods and variables. Follow the existing Vue `<script setup>` style with single-quoted JavaScript strings. The repository has no configured lint or format command.

## Testing Guidelines

Spring Boot Starter Test supplies JUnit for the backend. Place new backend tests under `backend/src/test/java/com/stock/`, mirror the package under test, and use names such as `MarketDataServiceTest`. The repository currently has no checked-in test suite, frontend test script, or coverage threshold. For dashboard changes, build the frontend and smoke-test the affected flow. For market-data changes, check available data and fallback or empty states.

## Commit & Pull Request Guidelines

Git history uses short subjects such as `update`. Keep subjects concise and name the change. In pull requests, summarize the behavior change and verification, link related issues when available, and include screenshots for visible UI changes.
