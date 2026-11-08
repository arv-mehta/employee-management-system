# BuildTrack

BuildTrack is an employee-management demo with role-based admin and employee workflows.

## Local development

- Frontend: run `npm install` and `npm run dev` from `frontend/`.
- Backend: run `mvn spring-boot:run` from `backend/` with Java 21 and PostgreSQL available.
- The frontend defaults to `http://localhost:8080/api`; set `VITE_API_BASE_URL` to override it.
- Local development seeds `admin/admin123`, `manager/manager123`, and `employee/employee123`. Do not use these credentials in a hosted environment.

## Free demo deployment

See [DEMO-DEPLOYMENT.md](./DEMO-DEPLOYMENT.md) for the manual Cloudflare Pages, Render, and Neon setup, required environment variables, and demo data/security limitations. The deployment is for synthetic demo data, not production use.
