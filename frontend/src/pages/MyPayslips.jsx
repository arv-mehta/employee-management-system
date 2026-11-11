import { useEffect, useState } from "react";
import api from "../services/api";

const money = (value, currency = "INR") => Number(value || 0).toLocaleString("en-IN", {
  style: "currency",
  currency,
  minimumFractionDigits: 2,
});

function periodLabel(payPeriod) {
  return new Date(payPeriod.year, payPeriod.month - 1, 1).toLocaleDateString("en-IN", {
    month: "long",
    year: "numeric",
  });
}

function MyPayslips() {
  const [payslips, setPayslips] = useState([]);
  const [selectedId, setSelectedId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    api.get("/payroll/me/payslips")
      .then(({ data }) => {
        if (!active) return;
        setPayslips(data);
        setSelectedId(data[0]?.id ?? null);
      })
      .catch((requestError) => {
        if (active) setError(requestError.response?.data?.message || "Could not load your payslips.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, []);

  const selectedPayslip = payslips.find((payslip) => payslip.id === selectedId);

  if (loading) return <main className="dashboard">Loading payslips...</main>;
  if (error) return <main className="dashboard"><p className="salary-error" role="alert">{error}</p></main>;

  return (
    <main className="dashboard my-payslips-page">
      <div className="page-header">
        <div>
          <h1>My payslips</h1>
          <p>Finalized monthly payslips are read-only snapshots of the payroll run.</p>
        </div>
        {selectedPayslip && (
          <button type="button" className="secondary-button" onClick={() => window.print()}>
            Print payslip
          </button>
        )}
      </div>

      {payslips.length === 0 ? (
        <p className="salary-notice">No finalized payslips are available yet.</p>
      ) : (
        <div className="payslip-layout">
          <nav className="payslip-history" aria-label="Payslip history">
            {payslips.map((payslip) => (
              <button
                type="button"
                key={payslip.id}
                className={payslip.id === selectedId ? "is-selected" : ""}
                onClick={() => setSelectedId(payslip.id)}
              >
                <span>{periodLabel(payslip.payPeriod)}</span>
                <strong>{money(payslip.netPayableAmount, payslip.currency)}</strong>
              </button>
            ))}
          </nav>

          {selectedPayslip && (
            <article className="payslip-document">
              <header className="payslip-document-heading">
                <div>
                  <h2>{selectedPayslip.employer?.companyName || "Payslip"}</h2>
                  {selectedPayslip.employer?.registeredAddress && (
                    <p>{selectedPayslip.employer.registeredAddress}, {selectedPayslip.employer.city}</p>
                  )}
                  <p>{periodLabel(selectedPayslip.payPeriod)} · Paid on {selectedPayslip.payPeriod.payoutDate}</p>
                </div>
                <div>
                  <span>Payslip reference</span>
                  <strong>{selectedPayslip.payslipId}</strong>
                </div>
              </header>

              <section className="payslip-employee-details">
                <div><span>Employee</span><strong>{selectedPayslip.employee.fullName}</strong></div>
                <div><span>Employee ID</span><strong>{selectedPayslip.employee.employeeCode}</strong></div>
                <div><span>Designation</span><strong>{selectedPayslip.employee.designation}</strong></div>
                <div><span>Department</span><strong>{selectedPayslip.employee.department}</strong></div>
                <div><span>Paid days</span><strong>{selectedPayslip.payPeriod.paidDays}</strong></div>
                <div><span>Loss-of-pay days</span><strong>{selectedPayslip.payPeriod.lossOfPayDays}</strong></div>
                <div><span>Bank</span><strong>{selectedPayslip.employee.bankName || "Not provided"}</strong></div>
                <div><span>Bank account</span><strong>{selectedPayslip.employee.maskedAccountNumber || "Not provided"}</strong></div>
                <div><span>IFSC</span><strong>{selectedPayslip.employee.maskedIfscCode || "Not provided"}</strong></div>
                <div><span>PAN</span><strong>{selectedPayslip.employee.maskedPan || "Not provided"}</strong></div>
                <div><span>UAN / PF</span><strong>{selectedPayslip.employee.maskedUan || "Not provided"}</strong></div>
                <div><span>ESIC</span><strong>{selectedPayslip.employee.maskedEsic || "Not provided"}</strong></div>
              </section>

              {selectedPayslip.employer && (
                <section className="payslip-employer-identifiers">
                  <span>Employer TAN: {selectedPayslip.employer.tan || "Not provided"}</span>
                  <span>Employer PAN: {selectedPayslip.employer.pan || "Not provided"}</span>
                  <span>GSTIN: {selectedPayslip.employer.gstin || "Not provided"}</span>
                  <span>PF registration: {selectedPayslip.employer.pfEstablishmentCode || "Not provided"}</span>
                </section>
              )}

              <div className="payslip-component-columns">
                {[
                  ["Earnings", selectedPayslip.earnings],
                  ["Deductions", selectedPayslip.deductions],
                  ["Employer contributions", selectedPayslip.employerContributions],
                ].map(([title, components]) => (
                  <section className="payslip-component-section" key={title}>
                    <h3>{title}</h3>
                    {components.map((component) => (
                      <div className="payslip-component-row" key={component.code}>
                        <span>{component.label}</span>
                        <strong>{money(component.amount, selectedPayslip.currency)}</strong>
                      </div>
                    ))}
                    {components.length === 0 && <p>No components recorded.</p>}
                  </section>
                ))}
              </div>

              <section className="payslip-totals">
                <div><span>Gross earnings</span><strong>{money(selectedPayslip.grossEarnings, selectedPayslip.currency)}</strong></div>
                <div><span>Total deductions</span><strong>{money(selectedPayslip.totalDeductions, selectedPayslip.currency)}</strong></div>
                <div className="payslip-net">
                  <span>Net payable</span>
                  <strong>{money(selectedPayslip.netPayableAmount, selectedPayslip.currency)}</strong>
                </div>
                <p>{selectedPayslip.netPayableInWords}</p>
              </section>

              <p className="payslip-disclaimer">
                This payslip is an informational record. Tax and statutory amounts reflect the employer-configured
                payroll policy and are not an independent compliance determination.
              </p>
            </article>
          )}
        </div>
      )}
    </main>
  );
}

export default MyPayslips;
