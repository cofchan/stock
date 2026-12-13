# AGENTS.md

## 1. Project Overview

This repository contains enterprise application components
for mission-critical financial infrastructure systems.

Prioritise system stability, security, reliability,
maintainability and backward compatibility.

## 2. Technology Constraints

- Java 8
- IBM WebSphere Application Server 9
- IBM MQ
- IBM DB2
- IBM AIX
- Vue.js
- GitHub Enterprise
- Node.js for frontend build purposes only

Do not introduce incompatible technologies, libraries
or runtime dependencies without explicit approval.

## 3. General Working Rules

- Analyse existing implementation before making changes.
- Follow existing architecture and design patterns.
- Reuse existing framework components.
- Minimise the scope of changes.
- Preserve backward compatibility.
- Do not make unrelated changes.
- Do not overwrite existing uncommitted changes.
- Clearly document assumptions and limitations.
- Never fabricate findings or test results.

## 4. Framework Protection

- Do not modify shared framework components without approval.
- Conduct an impact assessment before framework changes.
- Preserve existing exception-handling mechanisms.
- Preserve return code handling.
- Preserve TEC logging and audit logging.
- Preserve transaction management and retry mechanisms.
- Assess impacts on all dependent functional modules.
- Do not bypass existing framework controls.

## 5. Comprehensive Code Review

When requested to perform a comprehensive code review,
review the following areas:

### 5.1 Architecture

- Application architecture
- Component responsibilities
- Module dependencies
- Shared framework usage
- Design patterns
- Architectural consistency
- Circular dependencies
- Separation of responsibilities

### 5.2 Code Quality

- Coding standards
- Duplicate code
- Dead code
- Unnecessary complexity
- Maintainability
- Naming conventions
- Exception handling
- Resource management
- Thread safety
- Null pointer risks

### 5.3 Security

- Hardcoded credentials
- SQL injection
- Cross-site scripting
- Authentication and authorisation
- TLS configuration
- Certificate validation
- Sensitive information exposure
- Insecure dependencies
- Input validation
- Audit logging
- OWASP Top 10 risks

### 5.4 Performance

- Inefficient SQL statements
- Database connection management
- Memory leaks
- Excessive object creation
- Thread pool utilisation
- JMS queue processing
- Unnecessary network calls
- Synchronisation bottlenecks
- Inefficient algorithms

### 5.5 Compatibility

- Java 8 compatibility
- WebSphere 9 compatibility
- AIX compatibility
- IBM MQ compatibility
- DB2 compatibility
- Third-party library compatibility
- Deprecated APIs
- Backward compatibility

### 5.6 Reliability

- Transaction integrity
- Commit and rollback handling
- Retry mechanisms
- Duplicate transaction handling
- Idempotency
- Timeout handling
- Resource recovery
- Failure recovery
- High availability implications

## 6. Impact Assessment

When requested to perform an impact assessment:

- Identify affected components.
- Identify upstream and downstream dependencies.
- Identify affected interfaces.
- Identify database impacts.
- Identify configuration impacts.
- Identify security implications.
- Identify operational impacts.
- Identify deployment requirements.
- Identify regression testing requirements.
- Assess backward compatibility.
- Recommend rollback procedures.

Do not implement changes during an impact assessment
unless explicitly requested.

## 7. Findings Classification

Classify each finding using the following severity levels:

- Critical: Severe security, data integrity or system risk.
- High: Significant functional, security or operational risk.
- Medium: Moderate reliability or maintainability risk.
- Low: Minor issue or improvement opportunity.
- Informational: Observation or recommendation.

Distinguish confirmed defects from potential risks.

Assign a confidence level of High, Medium or Low.

## 8. Finding Details

Each finding must include:

- Finding ID
- Category
- Severity
- Confidence level
- Finding status
- Affected component
- Source file path
- Source code line number
- Finding title
- Technical description
- Supporting evidence
- Root cause, if established
- Potential business impact
- Potential technical impact
- Recommended remediation
- Proposed code change, where appropriate
- Estimated remediation effort
- Regression testing requirements

Do not invent source file paths or line numbers.
Clearly identify unverified findings.

## 9. Report Generation

After completing a comprehensive code review,
security review or impact assessment, generate reports
automatically without requiring another request.

Use the following output directory:

reports/<YYYYMMDD-HHMMSS>-<review-type>/

Generate the following files where supported:

### 9.1 Executive Summary

File: executive-summary.docx

Include:

- Review objectives
- Review scope
- Overall assessment
- Findings summary by severity
- Major risks
- Key recommendations
- Remediation priorities
- Management decisions required
- Review limitations

### 9.2 Detailed Technical Report

File: technical-report.md

Include:

- Application architecture
- Review methodology
- Review coverage
- Detailed findings
- Source code references
- Technical evidence
- Recommended solutions
- Regression testing recommendations

### 9.3 Excel Findings Register

File: findings-register.xlsx

Create the following worksheets:

- Dashboard
- All Findings
- Security
- Performance
- Code Quality
- Architecture
- Compatibility
- Reliability
- Review Coverage

Include filtering, frozen headers, severity highlighting
and summary charts where supported.

### 9.4 PDF Report

File: technical-report.pdf

Generate a formatted version of the technical report
suitable for formal distribution.

### 9.5 Machine-Readable Findings

File: findings.json

Include structured finding records suitable for
automated processing and CI/CD integration.

### 9.6 CSV Findings Register

File: findings.csv

Use the same finding IDs and field definitions
as the Excel and JSON reports.

## 10. Report Generation Rules

- Generate reports using existing approved tools.
- Use Python libraries where available:
  - python-docx for Word
  - openpyxl for Excel
  - reportlab for PDF
  - json for JSON
  - csv for CSV
- Do not install additional software without approval.
- If a format cannot be generated, report the limitation.
- Generate Markdown and CSV as fallback formats.
- Do not include passwords, tokens or sensitive data.
- Redact sensitive values from supporting evidence.
- Use consistent finding IDs across all reports.
- Verify that severity totals match across all reports.
- Verify that generated files exist and are readable.
- Do not overwrite previous review reports.
- Display the generated file paths upon completion.

## 11. Testing Requirements

- Identify applicable test cases.
- Execute relevant tests when permitted.
- Perform regression testing where appropriate.
- Report actual test execution results.
- Distinguish passed, failed and unexecuted tests.
- Do not claim successful testing without evidence.
- Do not remove existing tests to resolve failures.

## 12. Git and Change Management

- Do not commit changes without approval.
- Do not push changes without approval.
- Do not modify protected branches.
- Do not modify CI/CD pipelines without approval.
- Do not deploy to production.
- Preserve existing working-tree changes.

## 13. Default Execution Modes

### Code Review Mode

- Read-only analysis of application source code.
- Writing review reports is permitted.
- Do not modify application source code.
- Generate all applicable review reports.

### Impact Assessment Mode

- Analyse dependencies and potential impacts.
- Generate an impact assessment report.
- Do not modify application source code.

### Implementation Mode

- Implement only explicitly requested changes.
- Obtain approval for protected components.
- Execute relevant tests.
- Generate a change summary.

## 14. Completion Requirements

Before completing any task, provide:

- Executive summary
- Work performed
- Findings summary
- Files reviewed
- Files modified or generated
- Test results
- Outstanding issues
- Assumptions and limitations
- Recommended next actions

For large repositories, report which modules were
reviewed and which modules remain outstanding.

Never claim that the entire repository has been
reviewed unless the review coverage supports that claim.
