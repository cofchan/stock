# Stock Dashboard Source Code Review

This static review covers the application architecture, technology stack, shared framework components, potential security vulnerabilities, and Java 8 compatibility. It draws on [AGENTS.md](AGENTS.md), the source code, and the dependency and configuration files. The application was not run, and the dependency review was limited to the advisory discussed below.

The repository contains a Vue dashboard backed by a single Spring Boot API. The main security concern is availability if the API is publicly reachable. The backend cannot build or run on Java 8.

## 1. Application Architecture

- **Browser.** A single Vue component renders market indexes, stock search, the watchlist, the SVG price chart, and dividends. It calls same-origin `/api` routes with `fetch`, refreshes every 60 seconds, and saves the watchlist in browser `localStorage`. The application has no server-side watchlist or database. [App.vue](frontend/src/App.vue)
- **Backend.** `MarketController` exposes six read-only REST endpoints. `MarketDataService` handles quote resolution, market filtering, data mapping, and fallbacks. `YahooFinanceClient` calls Yahoo Finance over HTTPS, parses JSON, and caches successful chart responses for 60 seconds. [MarketController.java](backend/src/main/java/com/stock/api/MarketController.java), [MarketDataService.java](backend/src/main/java/com/stock/service/MarketDataService.java), [YahooFinanceClient.java](backend/src/main/java/com/stock/service/YahooFinanceClient.java)
- **Local development.** Vite serves the frontend on port 5173 and proxies `/api` to the backend on port 8080. [vite.config.js](frontend/vite.config.js), [application.yml](backend/src/main/resources/application.yml)

## 2. Technology Stack

| Layer | Technologies |
|---|---|
| Backend | Java 25, Maven, Spring Boot 4.0.10, Spring MVC, Bean Validation dependency, Jackson Databind, JDK `HttpClient` |
| Frontend | Vue 3.5.46, Vite 5.4.21, Vue Vite plugin 5.2.4, npm, JavaScript ES modules, CSS, inline SVG |
| Testing | Spring Boot Starter Test is declared. The repository has no checked-in test suite or frontend test script. |

[Backend POM](backend/pom.xml), [Frontend manifest](frontend/package.json), [Frontend lockfile](frontend/package-lock.json)

## 3. Shared Framework Components

- **Spring Boot wiring.** The application entry point enables bootstrapping and component scanning. Constructor injection connects the controller, service, and provider client. [StockApplication.java](backend/src/main/java/com/stock/StockApplication.java), [MarketController.java](backend/src/main/java/com/stock/api/MarketController.java), [MarketDataService.java](backend/src/main/java/com/stock/service/MarketDataService.java)
- **API responses and errors.** The service's records define the API response shapes. Global controller advice maps `IllegalArgumentException` to a JSON 404. [MarketDataService.java](backend/src/main/java/com/stock/service/MarketDataService.java), [ApiExceptionHandler.java](backend/src/main/java/com/stock/api/ApiExceptionHandler.java)
- **Vue entry point and styles.** `main.js` mounts the root component and loads global CSS. Dashboard state, fetching, and chart logic live in `App.vue`. There is no separate shared component or state-store layer. [main.js](frontend/src/main.js), [App.vue](frontend/src/App.vue), [style.css](frontend/src/style.css)

## 4. Potential Security Vulnerabilities

| Finding | Impact and mitigation |
|---|---|
| **Unauthenticated request amplification** | If reachable by untrusted clients, the API allows one overview or search request to trigger multiple synchronous Yahoo Finance calls. The code has no rate limit or explicit upstream connection and request timeouts. Bound upstream concurrency and request duration, validate symbol and query lengths, and apply rate limits at the API or gateway. [Controller](backend/src/main/java/com/stock/api/MarketController.java#L19), [Service](backend/src/main/java/com/stock/service/MarketDataService.java#L28), [Client](backend/src/main/java/com/stock/service/YahooFinanceClient.java#L92) |
| **Unbounded cache retention** | The 60-second expiry controls reuse, but expired entries remain in the map. Successful requests across distinct symbol and range combinations can increase retained JSON for the life of the process. Use a size-bounded cache with expiration and eviction. [Client cache](backend/src/main/java/com/stock/service/YahooFinanceClient.java#L118) |
| **Exception message disclosure** | Spring's error configuration always includes messages, and controller advice returns raw argument exception messages. Future exceptions could expose implementation details. Return stable public errors and keep diagnostic details in server logs. [Error configuration](backend/src/main/resources/application.yml#L4), [Controller advice](backend/src/main/java/com/stock/api/ApiExceptionHandler.java#L9) |
| **Conditional development-tool exposure** | The lockfile includes esbuild 0.21.5, which falls within the affected range of a cross-origin read advisory for esbuild's own development server. Repository scripts invoke Vite, so the locked version alone does not establish that this serving mode is reachable. [Lockfile](frontend/package-lock.json#L895), [esbuild advisory](https://github.com/evanw/esbuild/security/advisories/GHSA-67mh-4wv8-2f99) |

## 5. Java 8 Compatibility

The Maven build targets Java 25, Spring Boot 4.0.10 requires Java 17 or later, and the source uses language features and JDK APIs introduced after Java 8. Changing the Maven `java.version` property alone would leave the framework and source incompatible. [Backend POM](backend/pom.xml), [Spring Boot system requirements](https://docs.spring.io/spring-boot/4.0/system-requirements.html)

| Introduced | Usage in this repository |
|---|---|
| Java 9 | `List.of()` and `Map.of()` |
| Java 10 | Local variable inference with `var` and `URLEncoder.encode(String, Charset)` |
| Java 11 | `java.net.http.HttpClient`, `HttpRequest`, `HttpResponse`, and `String.isBlank()` |
| Java 14 | Switch expressions for history ranges and intervals |
| Java 16 | `record` DTOs and cache entries, and `Stream.toList()` |
| Java 21 | `List.reversed()` in dividend handling |

[MarketDataService.java](backend/src/main/java/com/stock/service/MarketDataService.java), [YahooFinanceClient.java](backend/src/main/java/com/stock/service/YahooFinanceClient.java), [ApiExceptionHandler.java](backend/src/main/java/com/stock/api/ApiExceptionHandler.java), [Oracle Java language changes](https://docs.oracle.com/en/java/javase/26/language/java-language-changes-summary.html)

A Java 8 port would require a Java 8-compatible framework and dependency baseline, replacement of the newer constructs and HTTP client, and verification that the JSON response shapes and collection behavior are preserved. The Vue frontend has no Java runtime dependency.
