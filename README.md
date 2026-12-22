# FinTrack Cloud

![CI](https://github.com/Luck16048/upd-fintrack/actions/workflows/ci.yml/badge.svg)

## Application Description

FinTrack Cloud is a personal finance management application designed for people who want to track their income and expenses and manage their budgets. It helps users organize financial transactions, monitor spending habits and maintain better control over their personal finances. Users can add transactions manually, categorize expenses, set monthly budgets, upload receipt images and receive notifications when their spending approaches or exceeds a budget limit.

## Minimal Requirements

| Requirement | Implementation in Our Application |
|---|---|
| User authentication and roles | Users can register, log in and manage their personal accounts. The application provides separate User and Admin roles with different permissions. |
| User data | The application stores user profiles, financial transactions, expense categories and individual budget settings. Each user can access only their own financial data. |
| File upload | Users can upload receipt images and attach them to individual financial transactions. |
| Event-triggered action | The application automatically sends a notification when a user's spending reaches a defined budget threshold or exceeds the budget limit. |
| Frontend + API | A mobile frontend communicates with a cloud-hosted backend through a REST API to manage user accounts, transactions, budgets and notifications. |
| Increased traffic scenario | The cloud infrastructure supports multiple users accessing and updating their financial data simultaneously, including adding transactions and retrieving financial summaries. |

## Main Features

1. User registration and login.
2. Personal financial profile management.
3. Manual income and expense tracking.
4. Transaction categorization.
5. Monthly budgets and spending limits.
6. Receipt image uploads.
7. Automatic budget threshold notifications.
8. Financial summaries and spending statistics.
9. Transaction history and filtering.

## Technologies

To be determined.

## Team

See [TEAM.md](TEAM.md) for team members and responsibilities.

## Uruchomienie

```bash
docker compose up --build
```

- frontend: http://localhost:3000 (w Codespaces: zakładka Ports, port 3000)
- backend: http://localhost:8080/health
- w Codespaces porty 3000 i 8080 muszą mieć widoczność Public
