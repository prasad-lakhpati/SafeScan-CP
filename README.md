# SafeScan — UPI Payment Safety & Fraud Awareness Application

SafeScan is a full-stack UPI payment safety application built with **Android (Java + XML + Material Design 3)**, **Spring Boot 3.4 (Java 17 bytecode)**, and **Supabase PostgreSQL**.

SafeScan helps users inspect UPI QR codes and receiver UPI IDs before making payments, view risk assessments (or `NOT_ASSESSED` when the external ML service is unavailable), report suspicious receivers, and manage a personal list of reported accounts that persists across logouts, reinstalls, and devices.

> **Important Safety Rule**: SafeScan never initiates UPI payments automatically. Validating a UPI QR code and assessing receiver fraud risk are separate operations.

## Repository Structure

```text
SafeScan/
├── android-app/        # Independent Android Java + XML + Material 3 app
├── backend/            # Independent Spring Boot REST API + Flyway + JPA
├── docs/               # Architecture, DB schema, API, Supabase, and setup guides
├── .gitignore
└── README.md
```

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Database Schema](docs/DATABASE_SCHEMA.md)
- [API Documentation](docs/API_DOCUMENTATION.md)
- [Supabase Setup](docs/SUPABASE_SETUP.md)
- [Setup, Build & Testing Guide](docs/SETUP_GUIDE.md)
