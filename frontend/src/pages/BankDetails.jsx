import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import {
  getEmployeeBankDetails,
  getMyBankDetails,
  getMyBankDetailsForEdit,
  updateMyBankDetails,
} from "../services/bankDetailsService";

const EMPTY_DETAILS = {
  accountHolderName: "",
  accountNumber: "",
  ifscCode: "",
  bankName: "",
  branchName: "",
  panNumber: "",
  pfUan: "",
  esicNumber: "",
};

const FIELDS = [
  { name: "accountHolderName", label: "Account holder name", required: true },
  { name: "accountNumber", label: "Bank account number", required: true, sensitive: true },
  { name: "ifscCode", label: "IFSC code", required: true },
  { name: "bankName", label: "Bank name" },
  { name: "branchName", label: "Branch name" },
  { name: "panNumber", label: "PAN", sensitive: true },
  { name: "pfUan", label: "PF / UAN number", sensitive: true },
  { name: "esicNumber", label: "ESIC number", sensitive: true },
];

function maskValue(value) {
  if (!value) {
    return "";
  }

  const text = String(value);

  if (/[*•]/.test(text)) {
    return text;
  }

  return `${"•".repeat(Math.max(0, text.length - 4))}${text.slice(-4)}`;
}

function validate(details) {
  const errors = {};

  if (!details.accountHolderName.trim()) {
    errors.accountHolderName = "Enter the account holder name.";
  }

  if (!/^\d{6,18}$/.test(details.accountNumber)) {
    errors.accountNumber = "Enter an account number containing 6 to 18 digits.";
  }

  if (!/^[A-Z]{4}0[A-Z0-9]{6}$/.test(details.ifscCode.toUpperCase())) {
    errors.ifscCode = "Enter a valid 11-character IFSC code.";
  }

  if (details.panNumber && !/^[A-Z]{5}\d{4}[A-Z]$/.test(details.panNumber.toUpperCase())) {
    errors.panNumber = "Enter a valid PAN, for example ABCDE1234F.";
  }

  if (details.pfUan && !/^(\d{12}|[A-Z0-9/-]{1,30})$/i.test(details.pfUan)) {
    errors.pfUan = "Enter a valid 12-digit UAN or PF member number.";
  }

  if (details.esicNumber && !/^\d{17}$/.test(details.esicNumber)) {
    errors.esicNumber = "ESIC number must contain 17 digits.";
  }

  return errors;
}

function BankDetails({ readOnly = false }) {
  const { id } = useParams();
  const [details, setDetails] = useState(EMPTY_DETAILS);
  const [loading, setLoading] = useState(true);
  const [editing, setEditing] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState({});
  const [notice, setNotice] = useState("");

  useEffect(() => {
    let active = true;
    const request = readOnly
      ? getEmployeeBankDetails(id)
      : getMyBankDetails();

    request
      .then((data) => {
        if (active) {
          setDetails({ ...EMPTY_DETAILS, ...data });
        }
      })
      .catch((requestError) => {
        if (active) {
          setError(
            requestError.response?.data?.message ||
            "Unable to load bank details. Please try again."
          );
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, [id, readOnly]);

  const readyForPayroll = Boolean(
    details.accountHolderName && details.accountNumber && details.ifscCode
  );

  const handleChange = (event) => {
    const { name, value } = event.target;
    const normalizedValue = ["ifscCode", "panNumber"].includes(name)
      ? value.toUpperCase()
      : value;

    setDetails((current) => ({ ...current, [name]: normalizedValue }));
    setFieldErrors((current) => ({ ...current, [name]: "" }));
    setNotice("");
  };

  const handleCancel = () => {
    setEditing(false);
    setFieldErrors({});
    setError("");
    setNotice("");
    setLoading(true);
    getMyBankDetails()
      .then((data) => setDetails({ ...EMPTY_DETAILS, ...data }))
      .catch((requestError) => {
        setError(
          requestError.response?.data?.message ||
          "Unable to reload bank details. Please try again."
        );
      })
      .finally(() => setLoading(false));
  };

  const handleSave = async (event) => {
    event.preventDefault();
    const errors = validate(details);
    setFieldErrors(errors);
    setNotice("");

    if (Object.keys(errors).length > 0) {
      return;
    }

    setSaving(true);
    setError("");

    try {
      const submittedDetails = {
        ...details,
        ifscCode: details.ifscCode.toUpperCase(),
        panNumber: details.panNumber.toUpperCase(),
      };
      await updateMyBankDetails(submittedDetails);
      setDetails({
        ...submittedDetails,
        accountNumber: maskValue(submittedDetails.accountNumber),
        panNumber: maskValue(submittedDetails.panNumber),
        pfUan: maskValue(submittedDetails.pfUan),
        esicNumber: maskValue(submittedDetails.esicNumber),
      });
      setEditing(false);
      setNotice("Bank details saved successfully.");
    } catch (saveError) {
      setError(
        saveError.response?.data?.message ||
        "Unable to save bank details. Please try again."
      );
    } finally {
      setSaving(false);
    }
  };

  const handleEdit = async () => {
    setLoading(true);
    setError("");
    setNotice("");

    try {
      const editableDetails = await getMyBankDetailsForEdit();
      setDetails({ ...EMPTY_DETAILS, ...editableDetails });
      setEditing(true);
    } catch (editError) {
      setError(
        editError.response?.data?.message ||
        "Unable to load your details for editing. Please try again."
      );
    } finally {
      setLoading(false);
    }
  };

  if (loading) {
    return <p className="bank-details-message" role="status">Loading bank details…</p>;
  }

  return (
    <section className="bank-details-panel" aria-labelledby="bank-details-heading">
      <header className="bank-details-heading">
        <div>
          <h2 id="bank-details-heading">Bank Details</h2>
          <p>Payment and statutory details used for payroll setup.</p>
        </div>
        <span className={`bank-details-status${readyForPayroll ? " is-ready" : ""}`}>
          {readyForPayroll ? "Payroll setup ready" : "Payroll setup incomplete"}
        </span>
      </header>

      <p className="bank-details-privacy">
        Account, PAN, and PF identifiers are masked when not being edited.
      </p>

      {error && <p className="bank-details-error" role="alert">{error}</p>}
      {notice && <p className="bank-details-success" role="status">{notice}</p>}

      {editing ? (
        <form className="bank-details-form" onSubmit={handleSave} noValidate>
          {FIELDS.map((field) => (
            <label className="bank-details-field" key={field.name}>
              <span>
                {field.label}
                {field.required ? " *" : " (optional)"}
              </span>
              <input
                autoComplete="off"
                name={field.name}
                value={details[field.name] || ""}
                onChange={handleChange}
                aria-invalid={Boolean(fieldErrors[field.name])}
                aria-describedby={fieldErrors[field.name] ? `${field.name}-error` : undefined}
                required={field.required}
              />
              {fieldErrors[field.name] && (
                <small className="bank-details-field-error" id={`${field.name}-error`}>
                  {fieldErrors[field.name]}
                </small>
              )}
            </label>
          ))}
          <div className="bank-details-actions">
            <button className="primary-button" type="submit" disabled={saving}>
              {saving ? "Saving…" : "Save details"}
            </button>
            <button className="secondary-button" type="button" onClick={handleCancel} disabled={saving}>
              Cancel
            </button>
          </div>
        </form>
      ) : (
        <>
          <dl className="bank-details-grid">
            {FIELDS.map((field) => (
              <div className="bank-details-value" key={field.name}>
                <dt>{field.label}</dt>
                <dd>
                  {field.sensitive
                    ? maskValue(details[field.name]) || "Not provided"
                    : details[field.name] || "Not provided"}
                </dd>
              </div>
            ))}
          </dl>
          {!readOnly && (
            <button
              className="primary-button"
              type="button"
              onClick={handleEdit}
            >
              Edit bank details
            </button>
          )}
        </>
      )}
    </section>
  );
}

export default BankDetails;
