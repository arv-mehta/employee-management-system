import { useEffect, useState } from "react";
import api from "../services/api";

const COMPONENTS = [
  ["BASIC", "Basic pay"], ["DEARNESS_ALLOWANCE", "Dearness allowance"], ["HRA", "House rent allowance"],
  ["SPECIAL_ALLOWANCE", "Special allowance"], ["CONVEYANCE_ALLOWANCE", "Conveyance allowance"],
  ["MEDICAL_ALLOWANCE", "Medical allowance"], ["LTA", "Leave travel allowance"], ["SITE_ALLOWANCE", "Site allowance"],
  ["OTHER_FIXED_ALLOWANCE", "Other fixed allowance"], ["ATTENDANCE_INCENTIVE", "Attendance incentive"],
  ["PERFORMANCE_BONUS", "Performance bonus"], ["OVERTIME_PAY", "Overtime pay"], ["ARREARS", "Arrears"],
  ["OTHER_VARIABLE_EARNING", "Other variable earning"], ["EMPLOYEE_PF", "Employee provident fund"],
  ["VPF", "Voluntary provident fund"], ["EMPLOYEE_ESI", "Employee ESI"], ["PROFESSIONAL_TAX", "Professional tax"],
  ["TDS", "Income tax / TDS"], ["LOAN_RECOVERY", "Loan / advance recovery"], ["OTHER_DEDUCTION", "Other deduction"],
  ["EMPLOYER_PF", "Employer provident fund"], ["EMPLOYER_ESI", "Employer ESI"],
];

const DEDUCTIONS = [
  ["EMPLOYEE_PF", "Employee provident fund"], ["EMPLOYER_PF", "Employer provident fund"],
  ["EMPLOYEE_ESI", "Employee ESI"], ["EMPLOYER_ESI", "Employer ESI"],
  ["PROFESSIONAL_TAX", "Professional tax"], ["TDS", "Income tax / TDS"],
  ["LOAN_RECOVERY", "Loan / advance recovery"], ["OTHER_DEDUCTION", "Other deduction"],
];

const emptyProfile = () => ({
  companyName: "", companyLogoUrl: "", registeredAddress: "", city: "", state: "", pinCode: "",
  contactEmail: "", contactPhone: "", tan: "", pan: "", gstin: "", cin: "", pfEstablishmentCode: "",
});

const today = () => {
  const date = new Date();
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
};

function emptyRules() {
  return Object.fromEntries(DEDUCTIONS.map(([code]) => [code, {
    enabled: false,
    basis: "",
    ratePercent: "0",
    thresholdAmount: "0",
    fixedAmount: "0",
    capAmount: "0",
  }]));
}

function emptyPolicy() {
  return {
    effectiveFrom: today(),
    payFrequency: "MONTHLY",
    payDateRule: "LAST_WORKING_DAY",
    payDayOfMonth: "",
    currency: "INR",
    prorationBasis: "CALENDAR_DAYS",
    roundingMode: "HALF_UP",
    lopProrationEnabled: false,
    payrollOwnerConfirmed: false,
    componentTreatments: Object.fromEntries(COMPONENTS.map(([code]) => [code, "NOT_CONFIGURED"])),
    componentProration: Object.fromEntries(COMPONENTS.map(([code]) => [code, false])),
    deductionRules: emptyRules(),
  };
}

function nextPolicyEffectiveDate(policies) {
  if (policies.length === 0) return today();
  const todayDate = new Date(`${today()}T00:00:00`);
  const latestDate = policies[0]?.effectiveFrom
    ? new Date(`${policies[0].effectiveFrom}T00:00:00`)
    : todayDate;
  const nextAfterLatest = new Date(latestDate);
  nextAfterLatest.setDate(nextAfterLatest.getDate() + 1);
  const nextDate = nextAfterLatest > todayDate ? nextAfterLatest : todayDate;
  return `${nextDate.getFullYear()}-${String(nextDate.getMonth() + 1).padStart(2, "0")}-${String(nextDate.getDate()).padStart(2, "0")}`;
}

async function fetchPayrollSettings() {
  const [profileResult, policyResult, statusResult] = await Promise.all([
    api.get("/payroll/employer-profile/edit").catch((requestError) => {
      if (requestError.response?.status === 404) return { data: emptyProfile() };
      throw requestError;
    }),
    api.get("/payroll/policies"),
    api.get("/payroll/configuration-status"),
  ]);
  return {
    profile: profileResult.data,
    policies: policyResult.data,
    status: statusResult.data,
  };
}

function policyDraftFromHistory(policies) {
  const latest = policies[0];
  return latest ? {
    ...emptyPolicy(),
    ...latest,
    effectiveFrom: nextPolicyEffectiveDate(policies),
    payrollOwnerConfirmed: false,
    componentTreatments: { ...emptyPolicy().componentTreatments, ...latest.componentTreatments },
    componentProration: { ...emptyPolicy().componentProration, ...latest.componentProration },
    deductionRules: { ...emptyRules(), ...latest.deductionRules },
  } : emptyPolicy();
}

function PayrollSettings() {
  const [profile, setProfile] = useState(emptyProfile);
  const [policies, setPolicies] = useState([]);
  const [status, setStatus] = useState(null);
  const [policyDraft, setPolicyDraft] = useState(emptyPolicy);
  const [loading, setLoading] = useState(true);
  const [savingProfile, setSavingProfile] = useState(false);
  const [savingPolicy, setSavingPolicy] = useState(false);
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState({});
  const [success, setSuccess] = useState("");

  async function loadSettings() {
    setLoading(true);
    setError("");
    try {
      const data = await fetchPayrollSettings();
      applySettings(data);
    } catch (requestError) {
      setError(requestError.response?.data?.message || "Could not load payroll settings.");
    } finally {
      setLoading(false);
    }
  }

  function applySettings(data) {
    setProfile({ ...emptyProfile(), ...data.profile });
    setPolicies(data.policies);
    setStatus(data.status);
    setPolicyDraft(policyDraftFromHistory(data.policies));
  }

  useEffect(() => {
    let active = true;
    fetchPayrollSettings()
      .then((data) => {
        if (active) applySettings(data);
      })
      .catch((requestError) => {
        if (active) setError(requestError.response?.data?.message || "Could not load payroll settings.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, []);

  async function saveProfile(event) {
    event.preventDefault();
    setSavingProfile(true);
    setError("");
    setSuccess("");
    setFieldErrors({});
    try {
      const { data } = await api.put("/payroll/employer-profile", profile);
      setProfile(data);
      setSuccess("Employer profile saved.");
      const { data: latestStatus } = await api.get("/payroll/configuration-status");
      setStatus(latestStatus);
    } catch (requestError) {
      setError(requestError.response?.data?.message || "Could not save employer profile.");
      setFieldErrors(requestError.response?.data?.validationErrors || {});
    } finally {
      setSavingProfile(false);
    }
  }

  async function savePolicy(event) {
    event.preventDefault();
    setSavingPolicy(true);
    setError("");
    setSuccess("");
    setFieldErrors({});
    try {
      await api.post("/payroll/policies", {
        ...policyDraft,
        payDayOfMonth: policyDraft.payDateRule === "DAY_OF_MONTH"
          ? Number(policyDraft.payDayOfMonth)
          : null,
        payrollOwnerConfirmed: true,
        componentTreatments: Object.fromEntries(
          Object.entries(policyDraft.componentTreatments)
            .filter(([, treatment]) => treatment !== "NOT_CONFIGURED")
        ),
        componentProration: policyDraft.componentProration,
        deductionRules: Object.fromEntries(
          Object.entries(policyDraft.deductionRules).map(([code, rule]) => [code, {
            ...rule,
            ratePercent: rule.ratePercent || "0",
            thresholdAmount: rule.thresholdAmount || "0",
            fixedAmount: rule.fixedAmount || "0",
            capAmount: rule.capAmount || "0",
            basis: rule.basis || null,
          }])
        ),
      });
      setSuccess("A confirmed policy version was saved. Previous versions remain in history.");
      await loadSettings();
    } catch (requestError) {
      setError(requestError.response?.data?.message || "Could not save payroll policy.");
      setFieldErrors(requestError.response?.data?.validationErrors || {});
    } finally {
      setSavingPolicy(false);
    }
  }

  function updateRule(code, name, value) {
    setPolicyDraft((previous) => ({
      ...previous,
      deductionRules: {
        ...previous.deductionRules,
        [code]: { ...previous.deductionRules[code], [name]: value },
      },
    }));
  }

  if (loading) return <main className="dashboard">Loading payroll settings...</main>;

  return (
    <main className="dashboard payroll-settings">
      <div className="page-header">
        <div>
          <h1>Payroll settings</h1>
          <p>Configure employer identity and explicitly confirmed, effective-dated payroll policy.</p>
        </div>
      </div>

      {error && <p className="salary-error" role="alert">{error}</p>}
      {success && <p className="salary-success" role="status">{success}</p>}
      {status && <ConfigurationStatus status={status} />}

      <form className="payroll-settings-panel" onSubmit={saveProfile}>
        <h2>Employer identity</h2>
        <p className="salary-notice">
          This information may appear on future payslips. Tax and registration identifiers are masked on the normal read API.
        </p>
        <div className="settings-fields-grid">
          <SettingsField label="Company name" name="companyName" value={profile.companyName} onChange={(value) => setProfile({ ...profile, companyName: value })} error={fieldErrors.companyName} required />
          <SettingsField label="Company logo URL" name="companyLogoUrl" value={profile.companyLogoUrl} onChange={(value) => setProfile({ ...profile, companyLogoUrl: value })} error={fieldErrors.companyLogoUrl} />
          <SettingsField label="Registered address" name="registeredAddress" value={profile.registeredAddress} onChange={(value) => setProfile({ ...profile, registeredAddress: value })} error={fieldErrors.registeredAddress} required />
          <SettingsField label="City" name="city" value={profile.city} onChange={(value) => setProfile({ ...profile, city: value })} error={fieldErrors.city} required />
          <SettingsField label="State" name="state" value={profile.state} onChange={(value) => setProfile({ ...profile, state: value })} error={fieldErrors.state} required />
          <SettingsField label="PIN code" name="pinCode" value={profile.pinCode} onChange={(value) => setProfile({ ...profile, pinCode: value })} error={fieldErrors.pinCode} required />
          <SettingsField label="Contact email" name="contactEmail" type="email" value={profile.contactEmail} onChange={(value) => setProfile({ ...profile, contactEmail: value })} error={fieldErrors.contactEmail} />
          <SettingsField label="Contact phone" name="contactPhone" value={profile.contactPhone} onChange={(value) => setProfile({ ...profile, contactPhone: value })} error={fieldErrors.contactPhone} />
          <SettingsField label="TAN" name="tan" value={profile.tan} onChange={(value) => setProfile({ ...profile, tan: value.toUpperCase() })} error={fieldErrors.tan} />
          <SettingsField label="Employer PAN" name="pan" value={profile.pan} onChange={(value) => setProfile({ ...profile, pan: value.toUpperCase() })} error={fieldErrors.pan} />
          <SettingsField label="GSTIN" name="gstin" value={profile.gstin} onChange={(value) => setProfile({ ...profile, gstin: value.toUpperCase() })} error={fieldErrors.gstin} />
          <SettingsField label="CIN" name="cin" value={profile.cin} onChange={(value) => setProfile({ ...profile, cin: value.toUpperCase() })} error={fieldErrors.cin} />
          <SettingsField label="PF establishment code" name="pfEstablishmentCode" value={profile.pfEstablishmentCode} onChange={(value) => setProfile({ ...profile, pfEstablishmentCode: value.toUpperCase() })} error={fieldErrors.pfEstablishmentCode} />
        </div>
        <button className="primary-button" type="submit" disabled={savingProfile}>
          {savingProfile ? "Saving..." : "Save employer profile"}
        </button>
      </form>

      <form className="payroll-settings-panel" onSubmit={savePolicy}>
        <div className="salary-section-heading">
          <div>
            <h2>Create a policy version</h2>
            <p>Confirmed policy versions are immutable. A new version takes effect on its effective date.</p>
          </div>
          <label className="payroll-settings-field">
            Effective from
            <input type="date" value={policyDraft.effectiveFrom} required onChange={(event) => setPolicyDraft({ ...policyDraft, effectiveFrom: event.target.value })} />
          </label>
        </div>

        {!status?.employerProfileConfigured && (
          <p className="salary-notice">
            Save a complete employer profile before adding a policy version.
          </p>
        )}

        <div className="settings-fields-grid">
          <SelectField label="Pay frequency" value={policyDraft.payFrequency} onChange={(value) => setPolicyDraft({
            ...policyDraft,
            payFrequency: value,
            payDateRule: value === "MONTHLY" ? policyDraft.payDateRule : "PAY_PERIOD_END",
            payDayOfMonth: value === "MONTHLY" && policyDraft.payDateRule === "DAY_OF_MONTH" ? policyDraft.payDayOfMonth : "",
          })} options={["WEEKLY", "BIWEEKLY", "SEMI_MONTHLY", "MONTHLY"]} />
          <SelectField label="Pay date rule" value={policyDraft.payDateRule} onChange={(value) => setPolicyDraft({ ...policyDraft, payDateRule: value, payDayOfMonth: value === "DAY_OF_MONTH" ? "1" : "" })} options={["DAY_OF_MONTH", "LAST_CALENDAR_DAY", "LAST_WORKING_DAY", "PAY_PERIOD_END"]} />
          {policyDraft.payDateRule === "DAY_OF_MONTH" && (
            <label className="payroll-settings-field">Day of month
              <input type="number" min="1" max="31" value={policyDraft.payDayOfMonth} required onChange={(event) => setPolicyDraft({ ...policyDraft, payDayOfMonth: event.target.value })} />
            </label>
          )}
          <label className="payroll-settings-field">Currency (ISO 4217)
            <input maxLength="3" pattern="[A-Z]{3}" value={policyDraft.currency} required onChange={(event) => setPolicyDraft({ ...policyDraft, currency: event.target.value.toUpperCase() })} />
          </label>
          <SelectField label="Proration basis" value={policyDraft.prorationBasis} onChange={(value) => setPolicyDraft({ ...policyDraft, prorationBasis: value })} options={["CALENDAR_DAYS", "FIXED_30_DAYS", "WORKING_DAYS", "NONE"]} />
          <SelectField label="Rounding mode" value={policyDraft.roundingMode} onChange={(value) => setPolicyDraft({ ...policyDraft, roundingMode: value })} options={["HALF_UP", "HALF_EVEN", "DOWN"]} />
        </div>

        <label className="payroll-settings-checkbox">
          <input type="checkbox" checked={policyDraft.lopProrationEnabled} onChange={(event) => setPolicyDraft({ ...policyDraft, lopProrationEnabled: event.target.checked })} />
          Enable loss-of-pay proration for future payroll processing
        </label>

        <section className="policy-config-section">
          <h3>Component treatment</h3>
          <p className="salary-notice">Choose a treatment for each component. Unconfigured components keep the policy from being marked ready for payroll preview.</p>
          <div className="policy-treatment-list">
            {COMPONENTS.map(([code, label]) => (
              <div className="policy-treatment-row" key={code}>
                <span>{label}</span>
                <select
                  aria-label={`${label} tax treatment`}
                  value={policyDraft.componentTreatments[code]}
                  onChange={(event) => setPolicyDraft({
                    ...policyDraft,
                    componentTreatments: { ...policyDraft.componentTreatments, [code]: event.target.value },
                  })}
                >
                  <option value="NOT_CONFIGURED">Not configured</option>
                  <option value="TAXABLE">Taxable</option>
                  <option value="NON_TAXABLE">Non-taxable</option>
                </select>
                <label className="payroll-settings-checkbox">
                  <input
                    type="checkbox"
                    checked={policyDraft.componentProration[code]}
                    onChange={(event) => setPolicyDraft({
                      ...policyDraft,
                      componentProration: { ...policyDraft.componentProration, [code]: event.target.checked },
                    })}
                  />
                  Prorate
                </label>
              </div>
            ))}
          </div>
        </section>

        <section className="policy-config-section">
          <h3>Optional deduction rules</h3>
          <p className="salary-notice">
            Rules are disabled by default. Flat-rate rules do not model slabs, exemptions, caps required by law, or jurisdiction-specific provisions unless you explicitly configure the fields. Confirm all values with your payroll owner.
          </p>
          <div className="policy-rules-list">
            {DEDUCTIONS.map(([code, label]) => {
              const rule = policyDraft.deductionRules[code];
              return (
                <details key={code} className="policy-rule">
                  <summary>{label}<span>{rule.enabled ? "Enabled" : "Disabled"}</span></summary>
                  <label className="payroll-settings-checkbox">
                    <input type="checkbox" checked={rule.enabled} onChange={(event) => updateRule(code, "enabled", event.target.checked)} />
                    Enable this rule in this policy version
                  </label>
                  <div className="settings-fields-grid">
                    <SelectField label="Calculation basis" value={rule.basis || ""} onChange={(value) => updateRule(code, "basis", value)} options={["", "PERCENT_OF_BASIC", "PERCENT_OF_GROSS", "FIXED_AMOUNT"]} />
                    {rule.basis !== "FIXED_AMOUNT" && (
                      <RuleNumberField label="Rate (%)" value={rule.ratePercent} onChange={(value) => updateRule(code, "ratePercent", value)} max="100" step="0.0001" />
                    )}
                    {rule.basis === "FIXED_AMOUNT" && (
                      <RuleNumberField label="Fixed amount" value={rule.fixedAmount} onChange={(value) => updateRule(code, "fixedAmount", value)} />
                    )}
                    <RuleNumberField label="Threshold (base amount)" value={rule.thresholdAmount} onChange={(value) => updateRule(code, "thresholdAmount", value)} />
                    <RuleNumberField label="Maximum amount (0 = no cap)" value={rule.capAmount} onChange={(value) => updateRule(code, "capAmount", value)} />
                  </div>
                </details>
              );
            })}
          </div>
        </section>

        <label className="payroll-settings-checkbox payroll-confirmation">
          <input
            type="checkbox"
            required
            checked={policyDraft.payrollOwnerConfirmed}
            onChange={(event) => setPolicyDraft({ ...policyDraft, payrollOwnerConfirmed: event.target.checked })}
          />
          I confirm these organization-specific settings have been reviewed by the payroll owner and are not assumed statutory defaults.
        </label>
        {fieldErrors.payrollOwnerConfirmed && <p className="bank-details-field-error">{fieldErrors.payrollOwnerConfirmed}</p>}
        <button className="primary-button" type="submit" disabled={savingPolicy || !status?.employerProfileConfigured}>
          {savingPolicy ? "Saving..." : "Save confirmed policy version"}
        </button>
      </form>

      <section className="payroll-settings-panel">
        <h2>Policy history</h2>
        {policies.length === 0 ? <p className="salary-notice">No policy versions have been configured.</p> : policies.map((policy) => (
          <details className="salary-history-item" key={policy.id}>
            <summary>
              Effective {policy.effectiveFrom}{policy.effectiveTo ? ` to ${policy.effectiveTo}` : " onward"}
              <span>{policy.payFrequency} · {policy.currency} · {policy.payrollOwnerConfirmed ? "Confirmed" : "Unconfirmed"}</span>
            </summary>
            <p>Pay date: {policy.payDateRule}{policy.payDayOfMonth ? ` (${policy.payDayOfMonth})` : ""}</p>
            <p>Proration: {policy.prorationBasis}; rounding: {policy.roundingMode}; LOP proration: {policy.lopProrationEnabled ? "enabled" : "disabled"}</p>
            <p>Unconfigured components: {Object.values(policy.componentTreatments).filter((value) => value === "NOT_CONFIGURED").length}</p>
            <p>Enabled deduction rules: {Object.values(policy.deductionRules).filter((rule) => rule.enabled).length}</p>
          </details>
        ))}
      </section>
    </main>
  );
}

function ConfigurationStatus({ status }) {
  return (
    <section className={`payroll-config-status${status.readyForPayrollPreview ? " is-ready" : ""}`}>
      <div>
        <strong>{status.readyForPayrollPreview ? "Configuration ready for a future payroll preview" : "Payroll configuration needs attention"}</strong>
        <span>Policy state: {status.policyState}</span>
      </div>
      {status.missingEmployerFields.length > 0 && <p>Employer profile missing: {status.missingEmployerFields.join(", ")}</p>}
      {status.unconfiguredComponentTreatments.length > 0 && (
        <p>Component treatments not configured: {status.unconfiguredComponentTreatments.join(", ")}</p>
      )}
      {status.enabledRulesMissingConfiguration.length > 0 && (
        <p>Enabled rules need configuration: {status.enabledRulesMissingConfiguration.join(", ")}</p>
      )}
    </section>
  );
}

function SettingsField({ label, name, value, onChange, error, required, type = "text" }) {
  return (
    <label className="payroll-settings-field">
      {label}
      <input name={name} type={type} value={value || ""} required={required} onChange={(event) => onChange(event.target.value)} />
      {error && <small className="bank-details-field-error">{error}</small>}
    </label>
  );
}

function SelectField({ label, value, onChange, options }) {
  return (
    <label className="payroll-settings-field">
      {label}
      <select value={value} onChange={(event) => onChange(event.target.value)} required>
        {options.map((option) => (
          <option key={option || "none"} value={option}>{option ? option.replaceAll("_", " ") : "Select a basis"}</option>
        ))}
      </select>
    </label>
  );
}

function RuleNumberField({ label, value, onChange, max, step = "0.01" }) {
  return (
    <label className="payroll-settings-field">
      {label}
      <input type="number" min="0" max={max} step={step} value={value} onChange={(event) => onChange(event.target.value)} />
    </label>
  );
}

export default PayrollSettings;
