# TrustLens Testing Guide

TrustLens includes automated unit and integration tests covering security, domain rules, file validation, cryptographic hashing, and REST API error handling.

## 1. Running Tests Locally

Run the complete test suite using the Maven wrapper:
```bash
.\mvnw.cmd test
```

To run with verbose output:
```bash
.\mvnw.cmd test -Dtest=*Test
```

## 2. Test Architecture & Isolation
- **Profile**: Tests run under the `test` profile (`application-test.yml`).
- **Database**: Uses in-memory **H2 Database** in MySQL compatibility mode (`MODE=MySQL;DB_CLOSE_DELAY=-1`), ensuring tests run independently without depending on local MySQL daemon credentials or external networks.
- **Storage**: Storage tests write to an isolated temporary directory (`./target/test-storage`) which is cleaned up after runs.
- **No Test Pollution**: Test fixtures are isolated and never committed or inserted into development or production databases.
