# BuildTrack

BuildTrack is an employee-management demo with role-based admin and employee workflows.

## Local development

- Frontend: run `npm install` and `npm run dev` from `frontend/`.
- Backend: run `mvn spring-boot:run` from `backend/` with Java 21 and PostgreSQL available.
- The frontend defaults to `http://localhost:8080/api`; set `VITE_API_BASE_URL` to override it.
- Local development seeds `admin/admin123`, `manager/manager123`, and `employee/employee123`. Do not use these credentials in a hosted environment.

## GitHub Actions builds

The `Build and test` workflow runs three sequential jobs: quick repository manifest checks, the frontend install/build, then backend tests on Java 21. It runs for pull requests to `main`, pushes to `main` when frontend/backend/workflow files change, and can be started manually from the Actions tab. A failing stage prevents the next stage from running. It does not deploy the app and needs no secrets or paid third-party services. GitHub Actions usage for private repositories is subject to the account's included minutes and storage limits; public repositories use standard hosted runners without a monthly minutes charge.

## Free demo deployment

See [DEMO-DEPLOYMENT.md](./DEMO-DEPLOYMENT.md) for the manual Cloudflare Pages, Render, and Neon setup, required environment variables, and demo data/security limitations. The deployment is for synthetic demo data, not production use.

## Employer profile and payroll policy

Payroll settings are admin-only. `GET /api/payroll/employer-profile` masks employer TAN, PAN, GSTIN, CIN, and PF establishment identifiers; the admin editor uses `GET /api/payroll/employer-profile/edit`, and `PUT /api/payroll/employer-profile` creates or updates the single employer profile. Company name, registered address, city, state, and six-digit PIN are required. Optional identifier formats are validated; audits contain changed field names, never identifier values.

`GET /api/payroll/policies` returns effective-dated versions. Save a complete employer profile before creating a policy. `POST /api/payroll/policies` adds a new, payroll-owner-confirmed version; it does not overwrite confirmed versions. A new version closes the prior one on the preceding day, and a conflicting future version must be resolved first. Policies include pay frequency/date rule, ISO currency, LOP-proration basis, rounding mode, component tax treatments, and optional per-rule flat-amount or percentage settings with thresholds/caps. All deduction rules start disabled with zero values, and component treatments start unconfigured. A policy cannot be created without explicit payroll-owner confirmation.

`GET /api/payroll/configuration-status` reports missing employer identity, missing/current/scheduled/expired policy state, unconfigured component treatments, and readiness for a future payroll preview. A preview can show warnings while configuration is incomplete; required identity and component decisions must be complete before finalization. Configured flat/percentage rules are simple organization-entered parameters: a rule applies only when its base reaches the configured minimum threshold; an optional cap limits the resulting amount. The application does not implement tax slabs, exemptions, jurisdiction-specific statutory rules, or legal compliance. Payroll owners must verify every setting before use. Employer identity and policies are demo configuration, not legal or tax advice; see Payroll runs and payslips below for the separate workflow.

## Employee API filters and audit history

Admin and manager clients can filter `GET /api/employees` with `status=ALL|ACTIVE|INACTIVE|ON_LEAVE`, optional `department`, `workerType`, `joinedFrom`, `joinedTo`, and `search` query parameters. For example:

```text
GET /api/employees?status=ON_LEAVE&joinedFrom=2025-01-01&joinedTo=2025-12-31&department=Construction&workerType=FULL_TIME
```

`ON_LEAVE` means an active employee has an approved leave covering today; that employee is still included in the `ACTIVE` filter. Joining dates use ISO `YYYY-MM-DD` format. Departments are `Construction`, `HR`, `Finance`, `Operations`, `IT`, and `Other`; worker types are `FULL_TIME`, `PART_TIME`, `CONTRACTOR`, `TEMPORARY`, and `INTERN`. `GET /api/employees/status-counts` returns current totals, and `GET /api/employees/options` returns supported filter/form values. Admin and manager audit history is available at `GET /api/audit-logs`, with optional `entityType`, `entityId`, `page`, and `size` parameters. Audit values for personal/contact details and salary are redacted; the log still identifies which fields changed. Previously stored `Constructions` values are read as `Construction` and will normalize to `Construction` when the employee record is next saved. Other unknown department values are returned as `Other` with a server warning.

## Employee bank and statutory details

Bank/payment details are stored separately from general employee responses. Employee endpoints (`GET /api/employees/me/bank-details`, `GET /api/employees/me/bank-details/edit`, and `PUT /api/employees/me/bank-details`) resolve the employee from the authenticated account. The edit endpoint is employee-only; normal employee reads and admin `GET`/`PUT /api/employees/{id}/bank-details` responses mask account, PAN, PF/UAN, and ESIC identifiers. Admins can access full values only through the dedicated `GET /api/employees/{id}/bank-details/edit` endpoint for an authorized update workflow. The bank-details table encrypts its fields using AES-GCM. Configure and preserve `BANK_DETAILS_ENCRYPTION_KEY` in hosted environments; never rotate it without decrypting/re-encrypting existing records. Local development falls back to the local JWT secret.

Account holder name, 6–18 digit account number, and IFSC are required for a payroll-ready bank profile. PAN, PF/UAN or PF member number, ESIC, bank name, and branch are optional. Audit events record changed field names without values. The demo deployment instructions document these endpoints and key configuration.

The `PUT` request body uses `accountHolderName`, `accountNumber`, `ifscCode`, `bankName`, `branchName`, `panNumber`, `pfUan`, and `esicNumber`. Optional fields may be omitted or empty. Read responses use those same names, add `employeeId` and `payrollReady`, and return `null` values with `payrollReady: false` until the employee has saved a bank profile. For example, masked read endpoints return account identifiers like `********9012` and PAN like `******234F`; edit endpoints return the full values only to the authorized employee or admin editor.

## Salary structures (demo estimate)

Admins can review salary history at `GET /api/payroll/employees/{employeeId}/salary-structures` and create an effective-dated structure with `POST` to the same endpoint. An employee can view only their current structure at `GET /api/payroll/me/salary-structure`. Component values are decimal amounts; omitted components default to zero. A new structure after the latest version closes the previous one the day before its effective date. To fill an uncovered historical period, create a structure starting in the gap; it ends the day before the next existing structure. Dates already covered by a structure cannot be replaced when a later version exists. Review the correct historical amounts before saving: the application does not infer them. Finalized payslip snapshots are unchanged. Recalculate and review affected drafts after salary changes, including their variable earnings and manual deductions, which are not automatically reset. Salary changes are audited by field/component names only, never amounts. The demo profile exposes editable sample templates for construction and operations roles at `GET /api/payroll/demo-templates`; these synthetic examples are not seeded into employee records and are unavailable outside that profile.

The summary separates fixed and variable earnings, employee deductions, employer contributions, and estimated net pay. Net pay is calculated as gross earnings less employee deductions; employer contributions are excluded. Values are estimates, not payslips or payroll results. The app does not infer Indian tax, PF, ESI, or professional-tax rules or rates. Existing `Employee.salary` data remains a legacy reference and is not automatically redistributed among salary components.

## Payroll runs and payslips

Admins create one monthly draft per year/month with `POST /api/payroll/runs`, then review the attendance facts, approved leave, paid days, loss-of-pay days, variable earnings, and manual deductions for each active employee. Attendance and leave are reference data only: leave is not assumed to be paid or unpaid. Save each employee's reviewed inputs with `PUT /api/payroll/runs/{runId}/employees/{employeeId}` and recalculate with `POST /api/payroll/runs/{runId}/preview`. The preview separates earnings, employee deductions, employer contributions, and estimated net pay. If a draft was created with a missing or incorrect policy or payout date, an admin can delete it with `DELETE /api/payroll/runs/{runId}` and recreate it after fixing the configuration; deletion discards all draft inputs and is audited. Finalized runs cannot be deleted.

Finalize with `POST /api/payroll/runs/{runId}/finalize` only after the employer profile and a single owner-confirmed monthly policy cover the period, configured component tax treatments are complete, salary structures cover the employee's period, all employees' inputs are reviewed, and net pay is non-negative. Configured deduction rules are the organization's own flat/percentage inputs; the app does not calculate tax slabs or independently determine Indian statutory compliance. For mid-month starts or salary changes, components marked proratable use the selected day basis; other components use the full amount from the latest applicable structure. The `NONE` day basis disables this allocation. LOP proration is separately opt-in and also requires the policy's LOP-proration switch. Percentage rules use basic or gross after LOP adjustments; fixed rules are prorated only when their component is marked proratable. Calendar, fixed-30-day, and weekday-only day bases are supported; weekday-only calculations do not include a separate holiday calendar.

Finalization stores an immutable payslip snapshot, including the policy and salary identifiers, employer/employee/pay-period details, component totals, and masked payout identifiers. No funds are transferred. Admins can view runs with `GET /api/payroll/runs` and a finalized payslip with `GET /api/payroll/runs/{runId}/payslips/{payslipId}`. Employees can view only their own finalized history at `GET /api/payroll/me/payslips` and `GET /api/payroll/me/payslips/{payslipId}`. Draft and finalized run changes are audited without recording salary amounts.
