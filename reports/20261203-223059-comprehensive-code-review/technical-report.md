# Comprehensive code review

### Executive assessment

The backend is blocked on the mandated Java 8 baseline. Resolve market-data provenance and request-ordering defects before using this dashboard for operational decisions.

### Findings summary

17 findings. 0 critical, 5 high, 12 medium, 0 low, 0 informational. 14 confirmed defects and 3 potential risks.

### Methodology

Read the working-tree source and manifests with line numbers, traced normal and failure paths, checked selected publisher documentation, ran offline Maven and a Vite production build, and reproduced two UI defects with controlled fixtures. Effort estimates cover implementation and local verification and assume access to the approved stack. Existing AGENTS.md edits and report.md were excluded from modifications. report.md was not used as evidence.

### Application architecture

Vue → relative REST API → Spring controller → market service → synchronous Yahoo HTTPS client. Browser local storage holds watchlist state. No circular module dependency identified in this flow.

## Review coverage

### Backend

Reviewed. All five Java files, Maven POM and application YAML. Traced controllers, exception handling, service, provider parsing, caching and fallback paths.

### Frontend

Reviewed. App.vue, main.js, style.css, index.html, Vite config, npm manifest and lockfile. Traced search, selection, refresh, storage and rendering.

### Architecture

Reviewed. Vue → relative REST API → Spring controller → market service → synchronous Yahoo HTTPS client. Browser local storage holds watchlist state. No circular module dependency identified in this flow.

### Code Quality

Reviewed. Exception handling, null and malformed inputs, duplicate conversion/enrichment, concurrency, naming, resource lifetime and regression coverage.

### Security

Reviewed with limits. Checked input boundaries, access controls, error disclosure, TLS client defaults, credentials, unsafe HTML rendering, dependency manifests and selected publisher advisories. No secret values copied. No comprehensive dependency scan, penetration testing or ingress inspection.

### Performance

Reviewed statically. Traced polling, outgoing call counts, blocking paths, cache lifetime and concurrent misses. Load and heap measurements unexecuted.

### Compatibility

Reviewed with limits. Compared Java and Spring baseline with AGENTS.md. No Java 8, WebSphere 9 or AIX environment available for execution.

### Reliability

Reviewed with local fixtures. Traced failure handling, timeouts, freshness, time zones, races and recovery. No live Yahoo integration, failover or production test.

### IBM MQ and DB2

Not present in reviewed application. No messaging, database or server-side write paths identified in application source or manifests. SQL, JDBC connections, JMS, transaction commits, rollbacks and duplicate transaction handling do not apply to these paths.

### Operations

Reviewed with limits. Checked README deployment notes, application configuration and repository workflow inventory. No tracked workflow or production deployment configuration. External topology, security policy, entitlement and telemetry were unavailable.

## Files reviewed

- `AGENTS.md`
- `README.md`
- `backend/pom.xml`
- `backend/src/main/java/com/stock/StockApplication.java`
- `backend/src/main/java/com/stock/api/ApiExceptionHandler.java`
- `backend/src/main/java/com/stock/api/MarketController.java`
- `backend/src/main/java/com/stock/service/MarketDataService.java`
- `backend/src/main/java/com/stock/service/YahooFinanceClient.java`
- `backend/src/main/resources/application.yml`
- `frontend/index.html`
- `frontend/package-lock.json`
- `frontend/package.json`
- `frontend/src/App.vue`
- `frontend/src/main.js`
- `frontend/src/style.css`
- `frontend/vite.config.js`

## Test results

### Maven test lifecycle

Passed, zero tests executed. mvn -o test on OpenJDK 25.0.5.1 succeeded using existing compiled classes. Surefire reported no tests to run.

### Frontend production build

Passed. npm run build with a temporary outDir on Node 22.22.1. Vite 5.4.21 transformed 11 modules.

### Vue detail request ordering

Defect reproduced. Node VM executed App.vue script with deferred fetch fixtures. A late AAPL response replaced the chart after MSFT was selected.

### Vue overview HTTP failure

Defect reproduced. Node VM supplied an HTTP error JSON fixture. Refresh rejected while loading remained true.

### Target platform, browser, integration, load and security regression

Unexecuted. No target runtime or live integration validation. Per-finding regression cases are proposed. No exploit reproduction performed.

### Remediation priorities

Resolve baseline and deployment scope first. Fix live-data integrity and request ordering, set provider deadlines, and upgrade Vite before any network-exposed development use. Add deterministic regression coverage for those changes.

### Management decisions required

Decide whether to fund enterprise platform alignment or authorize an exception for an isolated demo. Define authorized deployment exposure, data provenance requirements and provider entitlement.

### Review limitations

Static inspection, publisher-source checks and local build/fixture checks. Zero repository tests executed. Live provider behavior, deployed controls, AIX and WebSphere compatibility, and complete dependency advisory coverage remain unverified.

## Detailed findings

## CR-001 · Backend cannot run on the mandated Java 8 baseline

**Category**

Compatibility

**Severity**

High

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Backend build and runtime

**Source file**

backend/pom.xml

**Source line**

16

**Technical description**

The POM targets Java 25. Spring Boot 4.0.10 itself requires Java 17 or later, and the source uses records and java.net.http.

**Supporting evidence**

POM lines 5–16, MarketDataService.java line 9 and YahooFinanceClient.java line 10. https://docs.spring.io/spring-boot/4.0/system-requirements.html

**Root cause**

The application was built for a standalone modern Spring Boot runtime.

**Business impact**

Blocks deployment to the mandated Java 8 environment.

**Technical impact**

Changing the compiler target alone leaves framework and source incompatibilities.

**Recommended remediation**

Decide whether the dashboard is in scope for the enterprise baseline and document any approved exception.

**Proposed code change**

If in scope, replace Java 9+ APIs and language constructs and package with approved Java 8 and WebSphere components.

**Estimated effort**

Large, multiple sprints

**Regression testing**

Compile on Java 8 and exercise API contract, deployment and rollback on the approved WebSphere and AIX stack.

## CR-002 · Synthetic prices and dividends are returned as ordinary market data

**Category**

Reliability

**Severity**

High

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Market data service and dashboard

**Source file**

backend/src/main/java/com/stock/service/MarketDataService.java

**Source line**

65

**Technical description**

Provider failures return generated history, representative prices and fixed payout dates through the ordinary response shape. The dashboard shows a fixed live/freshness indicator.

**Supporting evidence**

Service lines 65–102 and 126–155. App.vue line 180 displays a fixed live status. README.md lines 151–158 document representative data.

**Root cause**

The response contract carries no source, timestamp or fallback state.

**Business impact**

Users can mistake simulated or stale figures for observed market data.

**Technical impact**

Monitoring and downstream clients cannot detect data degradation from these responses.

**Recommended remediation**

Make availability and provenance explicit and restrict synthetic data to demo mode.

**Proposed code change**

Add backward-compatible provenance where feasible, and return a documented unavailable response when no trustworthy value exists.

**Estimated effort**

Medium, 3–5 days

**Regression testing**

Simulate 429, timeouts and malformed payloads and verify API and UI distinguish live, stale, unavailable and demo data.

## CR-003 · Late responses can display another instrument's chart

**Category**

Reliability

**Severity**

High

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Vue quote detail

**Source file**

frontend/src/App.vue

**Source line**

115

**Technical description**

Concurrent selection or range changes can update the same detail state in reverse order.

**Supporting evidence**

A local deferred-fetch fixture selected AAPL then MSFT and verified the AAPL chart overwrote the MSFT chart while MSFT remained selected.

**Root cause**

Every pending response can mutate shared chart, dividend and loading state.

**Business impact**

A user can read another instrument's history or dividends beneath the selected symbol.

**Technical impact**

A stale request can also clear or prematurely end the current loading state.

**Recommended remediation**

Associate detail requests with the current symbol and range and apply only the current result.

**Proposed code change**

Guard all state writes with a request generation and cancel superseded fetches where supported.

**Estimated effort**

Small, 1–2 days

**Regression testing**

Resolve competing symbol, range, and refresh requests in both orders and assert chart, dividends and errors match the current selection.

## CR-004 · Provider calls lack explicit connection and request deadlines

**Category**

Reliability

**Severity**

High

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Yahoo provider client

**Source file**

backend/src/main/java/com/stock/service/YahooFinanceClient.java

**Source line**

32

**Technical description**

Synchronous network calls can occupy inbound request threads while an upstream connection or response stalls.

**Supporting evidence**

Client builder at line 32 and HTTP request builders and send calls at lines 95–97 and 125–127 set no application-defined timeouts.

**Root cause**

Default HTTP client and request builders are used without a latency budget.

**Business impact**

A slow provider can render the dashboard unavailable across users.

**Technical impact**

Sequential fan-out compounds upstream latency and consumes request workers.

**Recommended remediation**

Define connect, request and end-to-end deadlines and preserve interruption handling.

**Proposed code change**

Configure HttpClient connectTimeout and per-request timeout, with bounded work and an observable degraded outcome.

**Estimated effort**

Medium, 2–4 days

**Regression testing**

Use a controlled upstream that delays headers and bodies and confirm bounded latency, worker recovery and correct fallback state.

## CR-005 · Locked Vite release is affected by a network-exposed development server advisory

**Category**

Security

**Severity**

High

**Confidence**

High

**Finding status**

Potential risk

**Affected component**

Frontend development toolchain

**Source file**

frontend/package-lock.json

**Source line**

1063

**Technical description**

Vite 5.4.21 falls within the publisher's affected range. The advisory requires explicit network exposure and the repository config does not set a network host.

**Supporting evidence**

Locked version at line 1063 and host configuration at frontend/vite.config.js line 6. https://github.com/vitejs/vite/security/advisories/GHSA-p4f5-76q4-ffq7

**Root cause**

The lockfile pins an affected development dependency.

**Business impact**

If developers or CI explicitly expose the server, its execution environment can be compromised.

**Technical impact**

Impact depends on actual host flags and exposure. No exploit or runtime exposure was tested.

**Recommended remediation**

Upgrade Vite and its Vue plugin to a supported patched combination and verify development listeners stay private.

**Proposed code change**

Refresh package and lockfile together after approval and verify installed dependency versions.

**Estimated effort**

Small, 1–2 days

**Regression testing**

Run a clean install, production build and normal development proxy smoke checks, and verify listener binding and advisory clearance.

## CR-006 · Public-facing request work has no application-level input bounds or throttling

**Category**

Security

**Severity**

Medium

**Confidence**

High

**Finding status**

Potential risk

**Affected component**

Market API input and access controls

**Source file**

backend/src/main/java/com/stock/api/MarketController.java

**Source line**

22

**Technical description**

The controller accepts unrestricted query and symbol strings and exposes provider-backed endpoints without an application access or rate control layer.

**Supporting evidence**

Controller lines 22–39 and POM lines 17–21. The provider uses a fixed HTTPS host and encodes inputs.

**Root cause**

Demo endpoints rely on any surrounding infrastructure for ingress controls.

**Business impact**

Shared provider quotas and service capacity may be exhausted if exposed.

**Technical impact**

Invalid or oversized values can trigger unnecessary outbound and parsing work.

**Recommended remediation**

Define exposure and authorization requirements and bound parameters and request rates.

**Proposed code change**

Validate symbol and search length, allowlist supported ranges and markets, and apply an approved ingress quota.

**Estimated effort**

Medium, 3–5 days

**Regression testing**

Verify invalid inputs avoid provider calls and confirm authorized traffic, quota responses and recovery at approved ingress.

## CR-007 · Error responses expose internal exception messages

**Category**

Security

**Severity**

Medium

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Backend error responses

**Source file**

backend/src/main/resources/application.yml

**Source line**

7

**Technical description**

Spring error configuration includes exception messages, and the controller advice returns raw IllegalArgumentException text.

**Supporting evidence**

application.yml line 7 and ApiExceptionHandler.java lines 11–13. No secret disclosure was observed.

**Root cause**

User-facing errors use framework and exception text directly.

**Business impact**

Internal details can be disclosed when an exception reaches an error response.

**Technical impact**

Unexpected input errors can also receive misleading 404 status through the broad advice.

**Recommended remediation**

Return stable public error codes and retain details only in approved redacted logs.

**Proposed code change**

Disable default message inclusion and use scoped exceptions for 400 and 404 responses.

**Estimated effort**

Small, 1–2 days

**Regression testing**

Assert malformed parameters and controlled exceptions produce correct status and sanitized responses.

## CR-008 · Cache expiry does not evict entries or coalesce concurrent misses

**Category**

Performance

**Severity**

Medium

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Yahoo response cache

**Source file**

backend/src/main/java/com/stock/service/YahooFinanceClient.java

**Source line**

118

**Technical description**

Expired keys remain in the map until the same key is refreshed, and concurrent misses can initiate duplicate network calls.

**Supporting evidence**

ConcurrentHashMap at line 34, lookup at lines 119–121 and insertion at line 131. No size limit or eviction path exists.

**Root cause**

Expiry only controls read eligibility and cache loading spans separate get and put operations.

**Business impact**

Sustained use across varied successful symbols can degrade service or trigger provider quotas.

**Technical impact**

Retained JSON trees grow with distinct successful keys and cold bursts duplicate work.

**Recommended remediation**

Use bounded size, real expiry and per-key request coalescing.

**Proposed code change**

Implement those controls using an approved cache component or bounded existing platform facility.

**Estimated effort**

Medium, 3–5 days

**Regression testing**

Exercise high key cardinality, expiry, same-key bursts and failed loads while measuring heap and outbound calls.

## CR-009 · Request fan-out multiplies provider work and delay

**Category**

Performance

**Severity**

Medium

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Dashboard refresh and search

**Source file**

backend/src/main/java/com/stock/service/MarketDataService.java

**Source line**

28

**Technical description**

Overview processes five indexes and seven default symbols serially. The UI fetches the watchlist again and reloads the selected history and dividends every refresh. Search enriches results serially.

**Supporting evidence**

Service lines 28–51 and 105–118. App.vue lines 71–101 and 168–170.

**Root cause**

Refresh and enrichment perform overlapping work across independently designed endpoints.

**Business impact**

Users wait longer during a provider slowdown and hit quotas sooner.

**Technical impact**

Cold requests accumulate network latency. Warm cache hits still involve extra browser and server work.

**Recommended remediation**

Reuse overview quotes, refresh selected details only when required and bound provider enrichment.

**Proposed code change**

Fetch only saved symbols absent from the overview and eliminate unnecessary metadata lookups for history and dividend calls.

**Estimated effort**

Medium, 3–5 days

**Regression testing**

Count calls for cold and warm overview, custom watchlists and search and compare latency plus payload correctness.

## CR-010 · Overview errors can leave the dashboard in a permanent loading state

**Category**

Reliability

**Severity**

Medium

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Vue overview and persistence

**Source file**

frontend/src/App.vue

**Source line**

71

**Technical description**

The overview path ignores HTTP status and has no catch/finally. A rejected fetch, non-overview JSON or storage write error can exit before clearing loading.

**Supporting evidence**

A local fixture returned a failed response with JSON and verified a rejected load and loading still true. Storage write is unguarded at line 104.

**Root cause**

Loading and storage are treated as successful throughout the refresh flow.

**Business impact**

Users can lose access to their saved view or see an indefinite loading indicator.

**Technical impact**

Unhandled rejections can recur at each automatic refresh.

**Recommended remediation**

Validate the payload, retain the last valid view and clear loading in all outcomes.

**Proposed code change**

Use try/catch/finally, isolate local storage errors and validate persisted quote entries.

**Estimated effort**

Small, 1–2 days

**Regression testing**

Test non-2xx, offline, bad JSON, malformed saved values, storage access failure and recovery.

## CR-011 · An in-flight refresh can undo watchlist edits

**Category**

Reliability

**Severity**

Medium

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Vue watchlist refresh

**Source file**

frontend/src/App.vue

**Source line**

82

**Technical description**

Refresh snapshots saved entries before awaiting network requests, then overwrites current watchlist state and persisted data.

**Supporting evidence**

App.vue lines 82–94 and 109–113. The manual and timer refresh share the same entry point at lines 170 and 184.

**Root cause**

Membership and refreshed quote values use the same last-writer-wins state.

**Business impact**

A saved instrument may reappear after removal, or an added instrument may disappear.

**Technical impact**

Overlapping refreshes can overwrite recent state with older quote values.

**Recommended remediation**

Merge refresh data into current membership and replace only current request results.

**Proposed code change**

Keep watchlist symbols as authoritative membership and merge quote changes by symbol.

**Estimated effort**

Small, 1–2 days

**Regression testing**

Add and remove symbols while a refresh is pending and confirm storage and UI remain consistent across reloads.

## CR-012 · Yield combines static prices and an assumed payout count

**Category**

Reliability

**Severity**

Medium

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Quote and dividend yield

**Source file**

backend/src/main/java/com/stock/service/MarketDataService.java

**Source line**

78

**Technical description**

Known symbols use fallback quote prices for dividend yield. Taking four payouts without a date window assumes a quarterly schedule, while live quote responses keep fallback yield.

**Supporting evidence**

Service lines 74–90 and 105–107. App.vue line 193 displays quote yield and per-row yield together.

**Root cause**

Yield logic uses inconsistent price sources and an implicit payment cadence.

**Business impact**

Displayed yield can be materially inaccurate for monthly, semiannual or irregular payouts.

**Technical impact**

The quote and dividend endpoint can report conflicting yield for the same symbol.

**Recommended remediation**

Define a trailing-period yield using a consistent quote timestamp and explicit eligible dates.

**Proposed code change**

Sort confirmed payouts by date, sum those in the chosen trailing window, and return unavailable when the denominator or source is missing.

**Estimated effort**

Medium, 2–4 days

**Regression testing**

Cover monthly, quarterly, semiannual and special payments and a price materially different from the fallback.

## CR-013 · Price chart timestamps lose their time-zone context

**Category**

Reliability

**Severity**

Medium

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Chart date contract

**Source file**

backend/src/main/java/com/stock/service/YahooFinanceClient.java

**Source line**

71

**Technical description**

Intraday UTC instants are serialized without a UTC offset and parsed as browser-local. Date-only strings can display as the previous date in western time zones.

**Supporting evidence**

Client lines 71–74 and App.vue lines 44–54. Fallback history also emits local timestamps at MarketDataService.java line 142.

**Root cause**

Calendar dates and instants are transported as ambiguous strings.

**Business impact**

Users can misread the time and date of price movements.

**Technical impact**

Chart labels vary by viewer time zone and by live versus fallback source.

**Recommended remediation**

Define intraday instants and market dates separately.

**Proposed code change**

Serialize intraday instants with offsets and format calendar-only dates without time-zone conversion.

**Estimated effort**

Small, 1–2 days

**Regression testing**

Assert labels across UTC, US and Hong Kong zones, including daylight-saving boundaries and market dates.

## CR-014 · Non-US equities can be classified as US

**Category**

Reliability

**Severity**

Medium

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Provider market mapping

**Source file**

backend/src/main/java/com/stock/service/YahooFinanceClient.java

**Source line**

102

**Technical description**

Provider equity results from any exchange are retained. Every exchange outside the Hong Kong string checks is mapped to US.

**Supporting evidence**

YahooFinanceClient.java lines 102–107. MarketDataService.java lines 110–121 infer US from the absence of a Hong Kong suffix.

**Root cause**

Market classification treats US as the default.

**Business impact**

Market tabs can show securities belonging to other countries under United States.

**Technical impact**

Search and quote resolution can disagree with market and currency expectations.

**Recommended remediation**

Map approved exchange IDs explicitly and handle unsupported instruments consistently.

**Proposed code change**

Share a classifier for search and direct symbol resolution and avoid defaulting unknown currency to USD.

**Estimated effort**

Small, 1–2 days

**Regression testing**

Test HK, US, UK, Japan, missing exchange and unknown symbol fixtures.

## CR-015 · Production serving and API routing are undefined in the repository

**Category**

Architecture

**Severity**

Medium

**Confidence**

High

**Finding status**

Potential risk

**Affected component**

Production frontend delivery

**Source file**

frontend/vite.config.js

**Source line**

6

**Technical description**

The Vue application uses relative API paths and the checked-in proxy lives under Vite development server configuration.

**Supporting evidence**

App.vue line 73, vite.config.js line 6, and README.md lines 233–243 describe a demo. No deployment topology is supplied.

**Root cause**

Local development routing supplies the implicit same-origin contract.

**Business impact**

A production build served on its own can load assets while failing every API request.

**Technical impact**

The deployment requires an external reverse proxy or equivalent same-origin routing.

**Recommended remediation**

Agree the hosting design and verify the same-origin API contract in smoke tests.

**Proposed code change**

Document and version an approved deployment configuration under the applicable change process.

**Estimated effort**

Medium, 2–4 days

**Regression testing**

Deploy built assets in preproduction and test every API route, HTTPS termination and failure responses.

## CR-016 · No automated regression suite is present

**Category**

Code Quality

**Severity**

Medium

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Backend and frontend verification

**Source file**

backend/pom.xml

**Source line**

21

**Technical description**

Maven configures a test starter with no test source, and the frontend package defines no test command.

**Supporting evidence**

mvn -o test reported no sources and no tests. frontend/package.json line 6 contains dev, build and preview only.

**Root cause**

The repository has build checks without committed behavioral tests.

**Business impact**

Regressions in data quality and availability can pass a build unnoticed.

**Technical impact**

Changes to API contracts, provider handling and view state lack repeatable protection.

**Recommended remediation**

Establish a small regression suite using approved tools and deterministic provider fixtures.

**Proposed code change**

Add API contract, fallback, date and concurrency cases plus browser or component checks for request ordering.

**Estimated effort**

Medium, 3–5 days

**Regression testing**

Require normal and degraded response, timeout, ordering and watchlist persistence cases to execute in the approved pipeline.

## CR-017 · Provider degradation is invisible in service telemetry

**Category**

Reliability

**Severity**

Medium

**Confidence**

High

**Finding status**

Confirmed defect

**Affected component**

Backend observability

**Source file**

backend/src/main/java/com/stock/service/MarketDataService.java

**Source line**

87

**Technical description**

Repeated RuntimeException catches substitute data without recording an upstream failure or marking the response. Health exposure properties are set but the POM has no actuator starter.

**Supporting evidence**

Service lines 48–58, 65–102 and 105–122, application.yml lines 8–12 and POM lines 17–22.

**Root cause**

Fallback conversion is silent and health exposure lacks an implementing dependency.

**Business impact**

Operators can continue to see a responsive dashboard during a sustained data outage.

**Technical impact**

Incident detection, quota diagnosis and differentiation of provider failures are limited.

**Recommended remediation**

Record structured, redacted outcomes and define liveness and data freshness indicators.

**Proposed code change**

Instrument success, timeout, rate-limit and fallback counts using approved logging and health facilities.

**Estimated effort**

Medium, 2–4 days

**Regression testing**

Inject provider failures and verify alerts, structured logs, health semantics and redaction.
