import { useEffect, useMemo, useRef, useState } from "react";
import { useAuth } from "../context/AuthContext";
import api from "../services/api";
import { getEmployees } from "../services/employeeService";

const COMPONENTS = [
  { code: "BASIC", label: "Basic pay", category: "Fixed earnings" },
  { code: "DEARNESS_ALLOWANCE", label: "Dearness allowance", category: "Fixed earnings" },
  { code: "HRA", label: "House rent allowance", category: "Fixed earnings" },
  { code: "SPECIAL_ALLOWANCE", label: "Special allowance", category: "Fixed earnings" },
  { code: "CONVEYANCE_ALLOWANCE", label: "Conveyance allowance", category: "Fixed earnings" },
  { code: "MEDICAL_ALLOWANCE", label: "Medical allowance", category: "Fixed earnings" },
  { code: "LTA", label: "Leave travel allowance", category: "Fixed earnings" },
  { code: "SITE_ALLOWANCE", label: "Site allowance", category: "Fixed earnings" },
  { code: "OTHER_FIXED_ALLOWANCE", label: "Other fixed allowance", category: "Fixed earnings" },
  { code: "ATTENDANCE_INCENTIVE", label: "Attendance incentive", category: "Variable earnings" },
  { code: "PERFORMANCE_BONUS", label: "Performance bonus", category: "Variable earnings" },
  { code: "OVERTIME_PAY", label: "Overtime pay", category: "Variable earnings" },
  { code: "ARREARS", label: "Arrears", category: "Variable earnings" },
  { code: "OTHER_VARIABLE_EARNING", label: "Other variable earning", category: "Variable earnings" },
  { code: "EMPLOYEE_PF", label: "Employee provident fund", category: "Employee deductions" },
  { code: "VPF", label: "Voluntary provident fund", category: "Employee deductions" },
  { code: "EMPLOYEE_ESI", label: "Employee ESI", category: "Employee deductions" },
  { code: "PROFESSIONAL_TAX", label: "Professional tax", category: "Employee deductions" },
  { code: "TDS", label: "Income tax / TDS", category: "Employee deductions" },
  { code: "LOAN_RECOVERY", label: "Loan / salary advance recovery", category: "Employee deductions" },
  { code: "OTHER_DEDUCTION", label: "Other deduction", category: "Employee deductions" },
  { code: "EMPLOYER_PF", label: "Employer provident fund", category: "Employer contributions" },
  { code: "EMPLOYER_ESI", label: "Employer ESI", category: "Employer contributions" },
];

const CATEGORIES = [
  "Fixed earnings",
  "Variable earnings",
  "Employee deductions",
  "Employer contributions",
];

const emptyComponents = () => Object.fromEntries(COMPONENTS.map(({ code }) => [code, "0.00"]));
const today = () => {
  const date = new Date();
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
};
const amount = (value) => Number(value || 0).toLocaleString("en-IN", {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

function componentMap(structure) {
  return Object.fromEntries(
    (structure?.components || []).map(({ code, amount: value }) => [code, String(value)])
  );
}

function SalaryPage() {
  const { user } = useAuth();
  const isAdmin = user?.role === "ADMIN" || user?.role === "SUPER_ADMIN";
  const [employees, setEmployees] = useState([]);
  const [demoTemplates, setDemoTemplates] = useState(null);
  const [employeeId, setEmployeeId] = useState("");
  const [structures, setStructures] = useState([]);
  const [employeeStructure, setEmployeeStructure] = useState(null);
  const [formComponents, setFormComponents] = useState(emptyComponents);
  const [effectiveFrom, setEffectiveFrom] = useState(today);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const historyRequestId = useRef(0);

  const draftTotals = useMemo(() => {
    const sum = (category) => COMPONENTS
      .filter((component) => component.category === category)
      .reduce((total, component) => total + Number(formComponents[component.code] || 0), 0);
    const gross = sum("Fixed earnings") + sum("Variable earnings");
    const deductions = sum("Employee deductions");
    return {
      gross,
      deductions,
      net: gross - deductions,
      employer: sum("Employer contributions"),
    };
  }, [formComponents]);

  async function loadEmployeeHistory(id) {
    const requestId = ++historyRequestId.current;
    if (!id) {
      setStructures([]);
      setFormComponents(emptyComponents());
      return;
    }
    setLoading(true);
    setError("");
    setSuccess("");
    try {
      const { data } = await api.get(`/payroll/employees/${id}/salary-structures`);
      if (requestId !== historyRequestId.current) return;
      setStructures(data);
      const latest = data[0];
      setFormComponents(latest ? { ...emptyComponents(), ...componentMap(latest) } : emptyComponents());
    } catch (requestError) {
      if (requestId !== historyRequestId.current) return;
      setError(requestError.response?.data?.message || "Could not load salary history.");
    } finally {
      if (requestId === historyRequestId.current) setLoading(false);
    }
  }

  function handleEmployeeChange(event) {
    const id = event.target.value;
    setEmployeeId(id);
    loadEmployeeHistory(id);
  }

  useEffect(() => {
    if (!isAdmin) {
      api.get("/payroll/me/salary-structure")
        .then(({ data }) => setEmployeeStructure(data))
        .catch((requestError) => {
          if (requestError.response?.status !== 404) {
            setError(requestError.response?.data?.message || "Could not load your salary details.");
          }
        })
        .finally(() => setLoading(false));
      return;
    }

    getEmployees()
      .then(setEmployees)
      .catch(() => setError("Could not load employees for payroll management."))
      .finally(() => setLoading(false));
    api.get("/payroll/demo-templates")
      .then(({ data }) => setDemoTemplates(data))
      .catch((requestError) => {
        if (requestError.response?.status !== 404) {
          setError(requestError.response?.data?.message || "Could not load demo salary templates.");
        }
      });
  }, [isAdmin]);

  async function saveStructure(event) {
    event.preventDefault();
    setSaving(true);
    setError("");
    setSuccess("");
    try {
      await api.post(`/payroll/employees/${employeeId}/salary-structures`, {
        effectiveFrom,
        components: Object.fromEntries(
          Object.entries(formComponents).map(([code, value]) => [code, value || "0"])
        ),
      });
      const { data } = await api.get(`/payroll/employees/${employeeId}/salary-structures`);
      setStructures(data);
      setSuccess("A new effective-dated salary structure was saved.");
    } catch (requestError) {
      setError(requestError.response?.data?.message || "Could not save salary structure.");
    } finally {
      setSaving(false);
    }
  }

  function loadDemoTemplate(template) {
    setFormComponents({ ...emptyComponents(), ...demoTemplates[template] });
  }

  if (loading) {
    return <main className="dashboard">Loading salary information...</main>;
  }

  if (!isAdmin) {
    if (error) return <main className="dashboard"><p className="salary-error">{error}</p></main>;
    if (!employeeStructure) {
      return (
        <main className="dashboard">
          <div className="page-header"><div><h1>My Salary</h1></div></div>
          <p className="salary-notice">No current salary structure has been configured for your account.</p>
        </main>
      );
    }
    return <main className="dashboard"><SalarySummary structure={employeeStructure} title="My Salary" /></main>;
  }

  return (
    <main className="dashboard salary-page">
      <div className="page-header">
        <div>
          <h1>Payroll</h1>
          <p>Manage effective-dated salary components and review estimates.</p>
        </div>
      </div>

      <label className="salary-employee-select">
        Employee
        <select value={employeeId} onChange={handleEmployeeChange}>
          <option value="">Select an employee</option>
          {employees.map((employee) => (
            <option key={employee.id} value={employee.id}>
              {employee.fullName} ({employee.employeeCode})
            </option>
          ))}
        </select>
      </label>

      {error && <p className="salary-error" role="alert">{error}</p>}
      {success && <p className="salary-success" role="status">{success}</p>}

      {employeeId && !loading && (
        <>
          {structures.length > 0 && (
            <section className="salary-history">
              <h2>Salary structure history</h2>
              {structures.map((structure) => (
                <details className="salary-history-item" key={structure.id}>
                  <summary>
                    Effective {structure.effectiveFrom}
                    {structure.effectiveTo ? ` to ${structure.effectiveTo}` : " onward"}
                    <span>Estimated net: ₹{amount(structure.estimatedNetPay)}</span>
                  </summary>
                  <SalarySummary structure={structure} />
                </details>
              ))}
            </section>
          )}

          <form className="salary-editor" onSubmit={saveStructure}>
            <div className="salary-section-heading">
              <div>
                <h2>Create salary structure</h2>
                <p>Saving creates a new history entry. An uncovered earlier period ends the day before the next structure; existing amounts are not overwritten. After changing salary history, recalculate and review any affected draft payroll, including its manual earnings and deductions.</p>
              </div>
              <label>
                Effective from
                <input
                  type="date"
                  value={effectiveFrom}
                  onChange={(event) => setEffectiveFrom(event.target.value)}
                  required
                />
              </label>
            </div>

            {demoTemplates && (
              <div className="salary-demo-templates">
                <span>Illustrative demo data (editable):</span>
                <button type="button" className="secondary-button" onClick={() => loadDemoTemplate("construction")}>
                  Construction worker
                </button>
                <button type="button" className="secondary-button" onClick={() => loadDemoTemplate("operations")}>
                  Operations staff
                </button>
              </div>
            )}

            {CATEGORIES.map((category) => (
              <section className="salary-component-section" key={category}>
                <h3>{category}</h3>
                <div className="salary-component-grid">
                  {COMPONENTS.filter((component) => component.category === category).map((component) => (
                    <label className="salary-component-field" key={component.code}>
                      <span>{component.label}</span>
                      <div><span>₹</span><input
                        type="number"
                        min="0"
                        step="0.01"
                        value={formComponents[component.code] ?? "0.00"}
                        onChange={(event) => setFormComponents((previous) => ({
                          ...previous,
                          [component.code]: event.target.value,
                        }))}
                        aria-label={component.label}
                      /></div>
                    </label>
                  ))}
                </div>
              </section>
            ))}

            <SalaryTotals totals={draftTotals} />
            <p className="salary-notice">
              Estimates only. No tax, PF, ESI, or other statutory amount is calculated automatically.
              Confirm applicable rules before using for payroll.
            </p>
            <button className="primary-button" type="submit" disabled={saving}>
              {saving ? "Saving..." : "Save salary structure"}
            </button>
          </form>

          {structures.length === 0 && employees.find((employee) => String(employee.id) === employeeId)?.salary != null && (
            <p className="salary-notice">
              Legacy salary field: ₹{amount(employees.find((employee) => String(employee.id) === employeeId).salary)}.
              It is shown for reference only and has not been mapped into components.
            </p>
          )}
        </>
      )}
    </main>
  );
}

function SalarySummary({ structure, title }) {
  const groups = CATEGORIES.map((category) => ({
    category,
    components: (structure.components || []).filter((component) => component.category === category),
  }));
  return (
    <section className="salary-summary">
      {title && <div className="page-header"><div><h1>{title}</h1><p>{structure.employeeName} · {structure.employeeCode}</p></div></div>}
      {structure.legacySalary != null && (
        <p className="salary-notice">Legacy salary field: ₹{amount(structure.legacySalary)} (reference only).</p>
      )}
      <p className="salary-effective">
        Effective {structure.effectiveFrom}{structure.effectiveTo ? ` through ${structure.effectiveTo}` : " onward"}
      </p>
      {groups.map(({ category, components }) => (
        <div className="salary-summary-group" key={category}>
          <h3>{category}</h3>
          {components.map((component) => (
            <div className="salary-summary-row" key={component.code}>
              <span>{component.label}</span><strong>₹{amount(component.amount)}</strong>
            </div>
          ))}
        </div>
      ))}
      <SalaryTotals totals={{
        gross: structure.grossEarnings,
        deductions: structure.employeeDeductions,
        net: structure.estimatedNetPay,
        employer: structure.employerContributions,
      }} />
      <p className="salary-notice">
        {structure.estimated ? "Estimated compensation, not a payslip or payroll result." : "Compensation summary."}
        {" "}Statutory amounts are configured manually and are not represented as compliance calculations.
      </p>
    </section>
  );
}

function SalaryTotals({ totals }) {
  return (
    <div className="salary-totals">
      <div><span>Gross earnings</span><strong>₹{amount(totals.gross)}</strong></div>
      <div><span>Employee deductions</span><strong>₹{amount(totals.deductions)}</strong></div>
      <div><span>Estimated net pay</span><strong>₹{amount(totals.net)}</strong></div>
      <div><span>Employer contributions (separate)</span><strong>₹{amount(totals.employer)}</strong></div>
    </div>
  );
}

export default SalaryPage;
