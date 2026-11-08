# BuildTrack

BuildTrack is an employee-management demo with role-based admin and employee workflows.

## Local development

- Frontend: run `npm install` and `npm run dev` from `frontend/`.
- Backend: run `mvn spring-boot:run` from `backend/` with Java 21 and PostgreSQL available.
- The frontend defaults to `http://localhost:8080/api`; set `VITE_API_BASE_URL` to override it.
- Local development seeds `admin/admin123`, `manager/manager123`, and `employee/employee123`. Do not use these credentials in a hosted environment.

## GitHub Actions builds

Separate frontend and backend workflows run on pull requests targeting `main`, pushes to `main` when their respective files change, and can be started manually from the Actions tab. The frontend workflow runs `npm ci` and `npm run build`; the backend workflow runs `mvn test` with Java 21. They do not deploy the app and require no secrets or paid third-party services. GitHub Actions usage for private repositories is subject to the account's included minutes and storage limits; public repositories use the standard hosted runners without a monthly minutes charge.

## Free demo deployment

See [DEMO-DEPLOYMENT.md](./DEMO-DEPLOYMENT.md) for the manual Cloudflare Pages, Render, and Neon setup, required environment variables, and demo data/security limitations. The deployment is for synthetic demo data, not production use.

## Employee API filters and audit history

Admin and manager clients can filter `GET /api/employees` with `status=ALL|ACTIVE|INACTIVE|ON_LEAVE`, optional `department`, `workerType`, `joinedFrom`, `joinedTo`, and `search` query parameters. For example:

```text
GET /api/employees?status=ON_LEAVE&joinedFrom=2025-01-01&joinedTo=2025-12-31&department=Construction&workerType=FULL_TIME
```

`ON_LEAVE` means an active employee has an approved leave covering today; that employee is still included in the `ACTIVE` filter. Joining dates use ISO `YYYY-MM-DD` format. Departments are `Construction`, `HR`, `Finance`, `Operations`, `IT`, and `Other`; worker types are `FULL_TIME`, `PART_TIME`, `CONTRACTOR`, `TEMPORARY`, and `INTERN`. `GET /api/employees/status-counts` returns current totals, and `GET /api/employees/options` returns supported filter/form values. Admin and manager audit history is available at `GET /api/audit-logs`, with optional `entityType`, `entityId`, `page`, and `size` parameters. Audit values for personal/contact details and salary are redacted; the log still identifies which fields changed. Previously stored `Constructions` values are read as `Construction` and will normalize to `Construction` when the employee record is next saved. Other unknown department values are returned as `Other` with a server warning.
