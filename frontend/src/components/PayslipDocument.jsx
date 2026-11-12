const value = (text) => text == null || text === "" ? "Not provided" : text;
const number = (amount) => Number(amount).toLocaleString("en-IN", {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});
const money = (amount, currency) => `${currency} ${number(amount)}`;

function Detail({ label, children }) {
  return <div><dt>{label}</dt><dd>{value(children)}</dd></div>;
}

export default function PayslipDocument({ payslip }) {
  const { employer, employee, payPeriod, currency } = payslip;
  const period = new Date(payPeriod.year, payPeriod.month - 1, 1)
    .toLocaleDateString("en-IN", { month: "long", year: "numeric" });
  const rows = Array.from({ length: Math.max(payslip.earnings.length, payslip.deductions.length) }, (_, index) => index);
  const attendance = payPeriod.attendance;

  return (
    <article className="payslip-document" aria-label={`Payslip for ${period}`}>
      <header className="payslip-company-heading">
        <h2>{employer?.companyName || "Payslip"}</h2>
        <p>{[employer?.registeredAddress, employer?.city, employer?.state, employer?.pinCode].filter(Boolean).join(", ")}</p>
        <p>{[employer?.contactEmail, employer?.contactPhone].filter(Boolean).join(" | ")}</p>
      </header>
      <div className="payslip-title-bar">
        <h3>PAYSLIP <span>{period}</span></h3>
        <span>Reference: <strong>{payslip.payslipId}</strong></span>
      </div>
      <dl className="payslip-details">
        <Detail label="Employee">{employee.fullName}</Detail>
        <Detail label="Employee ID">{employee.employeeCode}</Detail>
        <Detail label="Designation">{employee.designation}</Detail>
        <Detail label="Department">{employee.department}</Detail>
        <Detail label="Date of joining">{employee.dateOfJoining}</Detail>
        <Detail label="Work location">{employee.workLocation}</Detail>
        <Detail label="Pay period">{`${payPeriod.periodStart} to ${payPeriod.periodEnd}`}</Detail>
        <Detail label="Scheduled payout">{payPeriod.payoutDate}</Detail>
        <Detail label="Salary type">{employee.salaryType}</Detail>
        <Detail label="Bank">{employee.bankName}</Detail>
        <Detail label="Bank account">{employee.maskedAccountNumber}</Detail>
        <Detail label="IFSC">{employee.maskedIfscCode}</Detail>
        <Detail label="PAN">{employee.maskedPan}</Detail>
        <Detail label="UAN / PF">{employee.maskedUan}</Detail>
        <Detail label="ESIC">{employee.maskedEsic}</Detail>
        <Detail label="Currency">{currency}</Detail>
      </dl>
      {employer && (
        <div className="payslip-employer-identifiers">
          <span>Employer TAN: {value(employer.tan)}</span>
          <span>Employer PAN: {value(employer.pan)}</span>
          <span>GSTIN: {value(employer.gstin)}</span>
          <span>CIN: {value(employer.cin)}</span>
          <span>PF registration: {value(employer.pfEstablishmentCode)}</span>
        </div>
      )}
      <dl className="payslip-days">
        <Detail label="Policy days">{payPeriod.totalDays}</Detail>
        <Detail label="Paid days">{payPeriod.paidDays}</Detail>
        <Detail label="Loss-of-pay days">{payPeriod.lossOfPayDays}</Detail>
      </dl>
      {attendance && (
        <p className="payslip-attendance">
          Attendance: Present {attendance.presentDays} | Half days {attendance.halfDays} |
          Absent {attendance.absentDays} | Leave {attendance.attendanceLeaveDays} |
          Holidays {attendance.holidayDays} | Approved leave {attendance.approvedLeaveDays}
        </p>
      )}
      <table className="payslip-amount-table">
        <caption>Earnings and deductions - all amounts in {currency}</caption>
        <colgroup><col /><col className="payslip-amount-col" /><col /><col className="payslip-amount-col" /></colgroup>
        <thead><tr><th scope="col">Earnings</th><th scope="col">Amount</th><th scope="col">Deductions</th><th scope="col">Amount</th></tr></thead>
        <tbody>
          {rows.map((index) => {
            const earning = payslip.earnings[index];
            const deduction = payslip.deductions[index];
            return (
              <tr key={index}>
                <td>{earning?.label || ""}</td><td>{earning ? number(earning.amount) : ""}</td>
                <td>{deduction?.label || ""}</td><td>{deduction ? number(deduction.amount) : ""}</td>
              </tr>
            );
          })}
          {rows.length === 0 && <tr><td colSpan={4}>No earnings or deductions recorded.</td></tr>}
          <tr className="payslip-table-total">
            <th scope="row">Gross earnings</th><td>{number(payslip.grossEarnings)}</td>
            <th scope="row">Total deductions</th><td>{number(payslip.totalDeductions)}</td>
          </tr>
        </tbody>
      </table>
      <section className="payslip-net-summary" aria-label="Net payable">
        <div><strong>NET PAYABLE</strong><strong>{money(payslip.netPayableAmount, currency)}</strong></div>
        <p>{payslip.netPayableInWords}</p>
      </section>
      <table className="payslip-contribution-table">
        <caption>Employer contributions - not deducted from net pay</caption>
        <thead><tr><th scope="col">Employer contributions</th><th scope="col">Amount ({currency})</th></tr></thead>
        <tbody>
          {payslip.employerContributions.map((component) => (
            <tr key={component.code}><td>{component.label}</td><td>{number(component.amount)}</td></tr>
          ))}
          <tr className="payslip-table-total"><th scope="row">Employer contributions total</th><td>{number(payslip.employerContributionsTotal)}</td></tr>
        </tbody>
      </table>
      <footer className="payslip-document-footer">
        <p>Finalized: {payslip.finalizedAt?.replace("T", " ").slice(0, 16) || "Not recorded"}</p>
        <p>Computer-generated payslip. No signature is required. Confidential salary statement.</p>
        <p>This payslip is not confirmation of a bank transfer. Tax and statutory amounts reflect the employer-configured payroll policy, not an independent compliance determination.</p>
      </footer>
    </article>
  );
}
