# BusinessPulse

A web-based ERP for a small business. It keeps employees and payroll, customers and sales, suppliers and purchases, stock, expenses and accounting in one place, with role-based access for admins and staff.

## Screenshots

All names and numbers are sample data.

![Dashboard with employees, orders, revenue and profit](docs/screenshots/dashboard.png)

| Orders | Invoices |
| --- | --- |
| ![Sales orders list](docs/screenshots/orders.png) | ![Invoices with paid and unpaid status](docs/screenshots/invoices.png) |

| Inventory | Accounting |
| --- | --- |
| ![Stock adjustment and low stock alerts](docs/screenshots/inventory.png) | ![Sales and costs by month](docs/screenshots/accounting.png) |

| Payroll | Reports |
| --- | --- |
| ![Monthly payroll records](docs/screenshots/payroll.png) | ![Sales report with CSV and PDF export](docs/screenshots/reports.png) |

## Features

- **Dashboard:** totals, charts, low stock, recent orders and purchases.
- **Employees and departments:** staff records linked to departments.
- **Payroll:** monthly generation, additions and deductions, salary payments and PDF payslips.
- **Customers and sales orders:** Pending, Processing, Completed and Cancelled stages.
- **Invoices:** created from completed orders, with discount, tax, part payments, refunds and PDF download.
- **Suppliers and purchases:** purchase orders with partial or full receiving, which adds the stock.
- **Products and categories:** SKU, price, cost, low stock level and product pictures.
- **Inventory:** movement history, adjustments, reorder suggestions, valuation and analytics.
- **Expenses:** expense entries grouped by category.
- **Accounting:** profit and loss, cash flow, receivables, payables and tax summary.
- **Reports:** sales, purchases, expenses, invoices, payroll, profit and loss, cash flow and stock valuation, exportable as PDF or CSV.
- **Administration:** adding users, notifications, activity log, user roles, profile and password change.

## Technology

| Part | Built with |
| --- | --- |
| Backend | Java 17, Spring Boot 4.2.0, Spring Security with JWT, Spring Data JPA, Jakarta Validation |
| Database | PostgreSQL |
| Frontend | Vue 3, Vite, Vue Router, Pinia, Axios, Chart.js |
| Documents and API docs | OpenPDF, Swagger UI (springdoc) |
| Tests | JUnit 5 and Mockito, Vitest |

## Architecture

```mermaid
flowchart TD
    A["Vue 3 frontend (port 5173)"] -->|REST calls with a JWT| B["Spring Boot API (port 8080)"]
    B -->|Spring Data JPA| C[("PostgreSQL: businesspulse")]
```

| Folder | Contents |
| --- | --- |
| `backend/src/main/java/com/businesspulse/demo` | config, controllers, services, repositories, entities, DTOs, security |
| `backend/src/test` | Backend tests |
| `frontend/src` | screens, components, API services, router, stores, utilities |

## Roles

There is no public signup. The first account on a new database is the admin, and admins add everyone else from the Users page. New users start as staff (`USER`). The backend enforces permissions.

| Area | Staff | Admin |
| --- | --- | --- |
| Customers, orders, purchases, suppliers, products, expenses, categories | View, add, edit | Also delete, where the screen allows it |
| Invoices | Create and view | Also record payments and refunds |
| Stock and stock reports | Yes | Also product cost and adjustment audit |
| Departments | View | Add, edit, delete |
| Employees, payroll, accounting, users, activity logs | No | Yes |
| Payroll, profit and loss, and cash flow reports | No | Yes |

## Getting started

You need Java 17, Node.js 22.18 or newer, and PostgreSQL on port 5432.

1. Create a PostgreSQL database named `businesspulse`. The app connects as the user `postgres`.
2. Copy `backend/application-local.properties.example` to `backend/application-local.properties` and set `DB_PASSWORD` and `JWT_SECRET`. Git ignores this file.
3. Start the backend:

   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

4. In a second terminal, start the frontend:

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

5. Open `http://localhost:5173`. On a new database, choose **Create the admin account**.

API documentation is at `http://localhost:8080/swagger-ui.html`.

## Tests

Run `.\mvnw.cmd test` in `backend` and `npm run test:unit` in `frontend`.

## Known limits

This project is set up to run on a local computer and has no production deployment.

- There is no limit on repeated wrong login attempts and no password reset by email.
- The login token is stored in the browser's local storage.
- The database schema is updated by Hibernate, with no migration scripts.

## Author

Huzaifa Jadoon, full stack developer. [LinkedIn](https://linkedin.com/in/hkjadoon) · [Fiverr](https://www.fiverr.com/huzaifakhan155)
