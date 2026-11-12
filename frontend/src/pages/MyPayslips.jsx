import { useEffect, useState } from "react";
import api from "../services/api";
import PayslipDocument from "../components/PayslipDocument";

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
            <PayslipDocument payslip={selectedPayslip} />
          )}
        </div>
      )}
    </main>
  );
}

export default MyPayslips;
