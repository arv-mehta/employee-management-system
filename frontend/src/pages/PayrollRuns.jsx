import { useEffect, useMemo, useState } from "react";
import api from "../services/api";

const VARIABLE_EARNINGS = [
  ["ATTENDANCE_INCENTIVE", "Attendance incentive"],
  ["PERFORMANCE_BONUS", "Performance bonus"],
  ["OVERTIME_PAY", "Overtime pay"],
  ["ARREARS", "Arrears"],
  ["OTHER_VARIABLE_EARNING", "Other variable earning"],
];

const MANUAL_DEDUCTIONS = [
  ["EMPLOYEE_PF", "Employee PF"],
  ["VPF", "Voluntary PF"],
  ["EMPLOYEE_ESI", "Employee ESI"],
  ["PROFESSIONAL_TAX", "Professional tax"],
  ["TDS", "Income tax / TDS"],
  ["LOAN_RECOVERY", "Loan recovery"],
  ["OTHER_DEDUCTION", "Other deduction"],
];

const currentPeriod = () => {
  const date = new Date();
  return { year: String(date.getFullYear()), month: String(date.getMonth() + 1) };
};

const money = (value, currency = "INR") => Number(value || 0).toLocaleString("en-IN", {
  style: "currency",
  currency,
  minimumFractionDigits: 2,
});

function monthLabel(year, month) {
  return new Date(Number(year), Number(month) - 1, 1).toLocaleDateString("en-IN", {
    month: "long",
    year: "numeric",
  });
}

function PayrollRuns() {
  const [runs, setRuns] = useState([]);
  const [policies, setPolicies] = useState([]);
  const [run, setRun] = useState(null);
  const [selectedId, setSelectedId] = useState("");
  const [period, setPeriod] = useState(currentPeriod);
  const [inputs, setInputs] = useState({});
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [policiesLoaded, setPoliciesLoaded] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const payoutDate = useMemo(() => {
    const periodEnd = new Date(Number(period.year), Number(period.month), 0);
    const applicablePolicy = policies.find((policy) => {
      const start = new Date(`${policy.effectiveFrom}T00:00:00`);
      const end = policy.effectiveTo ? new Date(`${policy.effectiveTo}T00:00:00`) : null;
      return start <= periodEnd && (!end || end >= periodEnd);
    });
    let payout = new Date(periodEnd);
    if (applicablePolicy?.payDateRule === "DAY_OF_MONTH" && applicablePolicy.payDayOfMonth) {
      payout = new Date(
        Number(period.year),
        Number(period.month) - 1,
        Math.min(Number(applicablePolicy.payDayOfMonth), periodEnd.getDate())
      );
    } else if (applicablePolicy?.payDateRule === "LAST_WORKING_DAY") {
      while (payout.getDay() === 0 || payout.getDay() === 6) {
        payout.setDate(payout.getDate() - 1);
      }
    }
    return `${payout.getFullYear()}-${String(payout.getMonth() + 1).padStart(2, "0")}-${String(payout.getDate()).padStart(2, "0")}`;
  }, [period, policies]);

  function applyRun(nextRun) {
    setRun(nextRun);
    setSelectedId(String(nextRun.id));
    setInputs(Object.fromEntries((nextRun.employees || []).map((employee) => [
      employee.employeeId,
      {
        paidDays: String(employee.paidDays),
        lossOfPayDays: String(employee.lossOfPayDays),
        reviewed: employee.reviewed,
        variableEarnings: Object.fromEntries(
          VARIABLE_EARNINGS.map(([code]) => [code, String(employee.variableEarnings?.[code] ?? 0)])
        ),
        manualDeductions: Object.fromEntries(
          MANUAL_DEDUCTIONS.map(([code]) => [code, String(employee.manualDeductions?.[code] ?? 0)])
        ),
      },
    ])));
  }

  useEffect(() => {
    let active = true;
    api.get("/payroll/runs")
      .then(({ data }) => {
        if (!active) return;
        setRuns(data);
        if (data.length > 0) applyRun(data[0]);
        else {
          setRun(null);
          setSelectedId("");
        }
      })
      .catch((requestError) => {
        if (active) setError(requestError.response?.data?.message || "Could not load payroll runs.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    api.get("/payroll/policies")
      .then(({ data }) => setPolicies(data))
      .catch((requestError) => {
        setError(requestError.response?.data?.message || "Could not load payroll date policy.");
      })
      .finally(() => setPoliciesLoaded(true));
  }, []);

  async function createRun(event) {
    event.preventDefault();
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const { data } = await api.post("/payroll/runs", {
        year: Number(period.year),
        month: Number(period.month),
        payoutDate,
      });
      setRuns((previous) => [data, ...previous.filter((item) => item.id !== data.id)]);
      applyRun(data);
      setNotice("Draft payroll run created. Review every employee before finalizing.");
    } catch (requestError) {
      setError(requestError.response?.data?.message || "Could not create payroll run.");
    } finally {
      setSaving(false);
    }
  }

  async function selectRun(id) {
    setSelectedId(id);
    setError("");
    setNotice("");
    setLoading(true);
    try {
      const { data } = await api.get(`/payroll/runs/${id}`);
      applyRun(data);
    } catch (requestError) {
      setError(requestError.response?.data?.message || "Could not load this payroll run.");
    } finally {
      setLoading(false);
    }
  }

  function updateInput(employeeId, key, value) {
    setInputs((previous) => ({
      ...previous,
      [employeeId]: { ...previous[employeeId], [key]: value },
    }));
  }

  function updateComponent(employeeId, group, code, value) {
    setInputs((previous) => ({
      ...previous,
      [employeeId]: {
        ...previous[employeeId],
        [group]: { ...previous[employeeId][group], [code]: value },
      },
    }));
  }

  async function saveEmployee(employeeId) {
    const values = inputs[employeeId];
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const { data } = await api.put(
        `/payroll/runs/${run.id}/employees/${employeeId}`,
        {
          paidDays: values.paidDays,
          lossOfPayDays: values.lossOfPayDays,
          reviewed: values.reviewed,
          variableEarnings: values.variableEarnings,
          manualDeductions: values.manualDeductions,
        }
      );
      applyRun(data);
      setNotice("Payroll inputs saved and estimates recalculated.");
    } catch (requestError) {
      setError(requestError.response?.data?.message || "Could not save this employee's payroll inputs.");
    } finally {
      setSaving(false);
    }
  }

  async function refreshPreview() {
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const { data } = await api.post(`/payroll/runs/${run.id}/preview`);
      applyRun(data);
      setNotice("Payroll preview recalculated.");
    } catch (requestError) {
      setError(requestError.response?.data?.message || "Could not calculate the payroll preview.");
    } finally {
      setSaving(false);
    }
  }

  async function finalizeRun() {
    if (!window.confirm("Finalize this payroll run? Finalized payslips cannot be edited.")) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const { data } = await api.post(`/payroll/runs/${run.id}/finalize`);
      applyRun(data);
      setRuns((previous) => previous.map((item) => item.id === data.id ? data : item));
      setNotice("Payroll finalized. Employee payslip snapshots are now immutable.");
    } catch (requestError) {
      setError(requestError.response?.data?.message || "Could not finalize this payroll run.");
    } finally {
      setSaving(false);
    }
  }

  async function deleteDraftRun() {
    if (!window.confirm("Delete this draft and all its reviewed inputs? You can then create a new draft for this month.")) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      await api.delete(`/payroll/runs/${run.id}`);
      const remainingRuns = runs.filter((item) => item.id !== run.id);
      setRuns(remainingRuns);
      if (remainingRuns.length > 0) applyRun(remainingRuns[0]);
      else {
        setRun(null);
        setSelectedId("");
        setInputs({});
      }
      setNotice("Draft deleted. You can create a new run for that month.");
    } catch (requestError) {
      setError(requestError.response?.data?.message || "Could not delete the draft payroll run.");
    } finally {
      setSaving(false);
    }
  }

  async function sendPayslipEmail(employee) {
    if (!window.confirm(`Email ${employee.employeeCode}'s finalized payslip PDF to their registered employee email?`)) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const { data } = await api.post(`/payroll/runs/${run.id}/payslips/${employee.id}/email`);
      setNotice(data.alreadyAccepted
        ? "This payslip email was already accepted by the email provider; no duplicate was sent."
        : "Payslip email accepted by the email provider. This does not confirm inbox delivery.");
    } catch (requestError) {
      setError(requestError.response?.data?.message || "Could not confirm payslip email acceptance. Check the sender's Sent folder before attempting another send.");
    } finally {
      setSaving(false);
    }
  }

  async function downloadPayslip(employee) {
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const { data } = await api.get(`/payroll/runs/${run.id}/payslips/${employee.id}/pdf`, { responseType: "blob" });
      const url = window.URL.createObjectURL(data);
      const link = document.createElement("a");
      link.href = url;
      link.download = `payslip-${run.year}-${String(run.month).padStart(2, "0")}-${employee.id}.pdf`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.setTimeout(() => window.URL.revokeObjectURL(url), 1000);
    } catch (requestError) {
      const body = requestError.response?.data;
      let message = body?.message;
      if (body instanceof Blob && body.type.includes("json")) {
        try {
          message = JSON.parse(await body.text()).message;
        } catch {
          message = "Could not read the PDF download error. Please retry.";
        }
      }
      setError(message || "Could not download the payslip PDF.");
    } finally {
      setSaving(false);
    }
  }

  if (loading && !run) return <main className="dashboard">Loading payroll runs...</main>;

  return (
    <main className="dashboard payroll-runs-page">
      <div className="page-header">
        <div>
          <h1>Payroll runs</h1>
          <p>Review monthly attendance and pay inputs, preview totals, then finalize payslips.</p>
        </div>
      </div>

      {error && <p className="salary-error" role="alert">{error}</p>}
      {notice && <p className="payroll-notice" role="status">{notice}</p>}

      <section className="payroll-run-create">
        <form onSubmit={createRun}>
          <label>
            Pay year
            <input
              type="number"
              min="2000"
              max="2200"
              value={period.year}
              onChange={(event) => setPeriod((current) => ({ ...current, year: event.target.value }))}
              required
            />
          </label>
          <label>
            Pay month
            <select
              value={period.month}
              onChange={(event) => setPeriod((current) => ({ ...current, month: event.target.value }))}
            >
              {Array.from({ length: 12 }, (_, index) => {
                const month = String(index + 1);
                return <option key={month} value={month}>{monthLabel(period.year, month)}</option>;
              })}
            </select>
          </label>
          <label>
            Payout date
            <input type="date" value={payoutDate} readOnly />
          </label>
          <button type="submit" disabled={saving || !policiesLoaded}>Create draft run</button>
        </form>
        <p>Only configured monthly payroll is supported. Creating a run does not transfer funds.</p>
      </section>

      <div className="payroll-run-layout">
        <aside className="payroll-run-list" aria-label="Payroll run history">
          <h2>Run history</h2>
          {runs.length === 0 && <p>No payroll runs yet.</p>}
          {runs.map((item) => (
            <button
              key={item.id}
              type="button"
              className={String(item.id) === selectedId ? "is-selected" : ""}
              onClick={() => selectRun(String(item.id))}
            >
              <span>{monthLabel(item.year, item.month)}</span>
              <small>{item.status}</small>
            </button>
          ))}
        </aside>

        <section className="payroll-run-detail">
          {!run && <p>Create a draft run to begin reviewing payroll.</p>}
          {run && (
            <>
              <div className="payroll-run-heading">
                <div>
                  <h2>{monthLabel(run.year, run.month)}</h2>
                  <p>{run.status} · Payout date {run.payoutDate}</p>
                </div>
                {run.status === "DRAFT" && (
                  <div className="payroll-run-actions">
                    <button type="button" className="secondary-button" onClick={deleteDraftRun} disabled={saving}>
                      Delete draft
                    </button>
                    <button type="button" className="secondary-button" onClick={refreshPreview} disabled={saving}>
                      Recalculate preview
                    </button>
                    <button type="button" onClick={finalizeRun} disabled={saving}>
                      Finalize payroll
                    </button>
                  </div>
                )}
              </div>

              {run.warnings?.length > 0 && (
                <div className="payroll-warning-list" role="status">
                  {run.warnings.map((warning) => <p key={warning}>{warning}</p>)}
                </div>
              )}
              {run.employees?.length === 0 && <p>No active employees were eligible for this period.</p>}
              <div className="payroll-employee-list">
                {run.employees?.map((employee) => {
                  const values = inputs[employee.employeeId];
                  if (!values) return null;
                  return (
                    <article className="payroll-employee-card" key={employee.id}>
                      <div className="payroll-employee-heading">
                        <div>
                          <h3>{employee.employeeName}</h3>
                          <p>{employee.employeeCode} · {employee.designation} · {employee.department}</p>
                        </div>
                        <div className="payroll-amount-summary">
                          <span>Gross <strong>{money(employee.grossEarnings, employee.payslip?.currency)}</strong></span>
                          <span>Deductions <strong>{money(employee.totalDeductions, employee.payslip?.currency)}</strong></span>
                          <span>Net <strong>{money(employee.netPayable, employee.payslip?.currency)}</strong></span>
                        </div>
                      </div>

                      {employee.warnings?.length > 0 && (
                        <ul className="payroll-warning-list">
                          {employee.warnings.map((warning) => <li key={warning}>{warning}</li>)}
                        </ul>
                      )}

                      <div className="payroll-attendance-summary">
                        <span>Present: {employee.attendance?.presentDays ?? 0}</span>
                        <span>Half days: {employee.attendance?.halfDays ?? 0}</span>
                        <span>Absent: {employee.attendance?.absentDays ?? 0}</span>
                        <span>Attendance leave: {employee.attendance?.attendanceLeaveDays ?? 0}</span>
                        <span>Approved leave: {employee.attendance?.approvedLeaveDays ?? 0}</span>
                      </div>

                      {run.status === "DRAFT" && (
                        <>
                          <div className="payroll-day-inputs">
                            <label>
                              Paid days
                              <input
                                type="number"
                                min="0"
                                step="0.01"
                                value={values.paidDays}
                                onChange={(event) => updateInput(employee.employeeId, "paidDays", event.target.value)}
                              />
                            </label>
                            <label>
                              Loss-of-pay days
                              <input
                                type="number"
                                min="0"
                                step="0.01"
                                value={values.lossOfPayDays}
                                onChange={(event) => updateInput(employee.employeeId, "lossOfPayDays", event.target.value)}
                              />
                            </label>
                            <label className="payroll-reviewed-checkbox">
                              <input
                                type="checkbox"
                                checked={values.reviewed}
                                onChange={(event) => updateInput(employee.employeeId, "reviewed", event.target.checked)}
                              />
                              I reviewed these attendance and pay-day inputs
                            </label>
                          </div>

                          <details className="payroll-input-details">
                            <summary>Variable earnings and manual deductions</summary>
                            <div className="payroll-component-inputs">
                              {[
                                ["variableEarnings", "Variable earnings", VARIABLE_EARNINGS],
                                ["manualDeductions", "Manual deductions", MANUAL_DEDUCTIONS],
                              ].map(([group, title, components]) => (
                                <fieldset key={group}>
                                  <legend>{title}</legend>
                                  {components.map(([code, label]) => (
                                    <label key={code}>
                                      {label}
                                      <input
                                        type="number"
                                        min="0"
                                        step="0.01"
                                        value={values[group][code]}
                                        onChange={(event) => updateComponent(employee.employeeId, group, code, event.target.value)}
                                      />
                                    </label>
                                  ))}
                                </fieldset>
                              ))}
                            </div>
                            <button
                              type="button"
                              className="secondary-button"
                              onClick={() => saveEmployee(employee.employeeId)}
                              disabled={saving}
                            >
                              Save employee inputs
                            </button>
                          </details>
                        </>
                      )}

                      {employee.payslip && (
                        <details className="payroll-slip-preview">
                          <summary>{run.status === "FINALIZED" ? "View finalized payslip" : "View payslip preview"}</summary>
                          <div className="payroll-slip-components">
                            {[["Earnings", employee.payslip.earnings], ["Deductions", employee.payslip.deductions],
                              ["Employer contributions", employee.payslip.employerContributions]].map(([title, components]) => (
                              <section key={title}>
                                <h4>{title}</h4>
                                {components.map((component) => (
                                  <p key={component.code}>
                                    <span>{component.label}</span>
                                    <strong>{money(component.amount, employee.payslip.currency)}</strong>
                                  </p>
                                ))}
                              </section>
                            ))}
                          </div>
                          <p className="payroll-net-words">{employee.payslip.netPayableInWords}</p>
                        </details>
                      )}
                      {run.status === "FINALIZED" && employee.payslip && (
                        <div>
                          <button type="button" className="secondary-button" disabled={saving}
                            onClick={() => downloadPayslip(employee)}>
                            Download payslip PDF
                          </button>
                          <button type="button" className="secondary-button" disabled={saving}
                            onClick={() => sendPayslipEmail(employee)}>
                            Send payslip email
                          </button>
                        </div>
                      )}
                    </article>
                  );
                })}
              </div>
            </>
          )}
        </section>
      </div>
    </main>
  );
}

export default PayrollRuns;
