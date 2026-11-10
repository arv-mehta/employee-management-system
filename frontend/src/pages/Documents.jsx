import { useEffect, useState } from "react";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";

const EMPLOYEE_API = "/employees";
const DOCUMENT_API = "/documents";

function Documents() {

  const { user } = useAuth();
  const isEmployee = user?.role === "EMPLOYEE";

  const [employees, setEmployees] = useState([]);
  const [selectedEmployeeId, setSelectedEmployeeId] = useState("");
  const [documents, setDocuments] = useState([]);

  const [documentType, setDocumentType] = useState("AADHAAR");
  const [selectedFile, setSelectedFile] = useState(null);

  const [loading, setLoading] = useState(false);
  const [uploading, setUploading] = useState(false);

  useEffect(() => {

    if (isEmployee) {
      loadMyDocuments();
    } else {
      loadEmployees();
    }

  }, [isEmployee]);

  useEffect(() => {

    if (!isEmployee && selectedEmployeeId) {
      loadDocuments(selectedEmployeeId);
    }

    if (!isEmployee && !selectedEmployeeId) {
      setDocuments([]);
    }

  }, [selectedEmployeeId, isEmployee]);

  const loadEmployees = async () => {

    try {

      setLoading(true);

      const response =
        await api.get(EMPLOYEE_API);

      setEmployees(response.data);

    } catch (error) {

      console.error(
        "Failed to load employees",
        error
      );

      alert(
        error.response?.data?.message ||
        "Failed to load employees"
      );

    } finally {

      setLoading(false);

    }
  };

  const loadMyDocuments = async () => {

    try {

      setLoading(true);

      const response =
        await api.get(`${DOCUMENT_API}/me`);

      setDocuments(response.data);

    } catch (error) {

      console.error(
        "Failed to load documents",
        error
      );

      alert(
        error.response?.data?.message ||
        "Failed to load documents"
      );

    } finally {

      setLoading(false);

    }
  };

  const loadDocuments = async (employeeId) => {

    try {

      setLoading(true);

      const response =
        await api.get(
          `${DOCUMENT_API}/employee/${employeeId}`
        );

      setDocuments(response.data);

    } catch (error) {

      console.error(
        "Failed to load documents",
        error
      );

      alert(
        error.response?.data?.message ||
        "Failed to load documents"
      );

    } finally {

      setLoading(false);

    }
  };

  const handleFileChange = (event) => {

    const file = event.target.files[0];

    if (!file) {
      setSelectedFile(null);
      return;
    }

    if (file.size > 10 * 1024 * 1024) {

      alert(
        "File size cannot exceed 10 MB"
      );

      event.target.value = "";
      setSelectedFile(null);

      return;
    }

    const allowedTypes = [
      "application/pdf",
      "image/jpeg",
      "image/png"
    ];

    if (!allowedTypes.includes(file.type)) {

      alert(
        "Only PDF, JPG and PNG files are allowed"
      );

      event.target.value = "";
      setSelectedFile(null);

      return;
    }

    setSelectedFile(file);
  };

  const handleUpload = async (event) => {

    event.preventDefault();

    if (!selectedFile) {

      alert("Please select a file");

      return;
    }

    if (!isEmployee && !selectedEmployeeId) {

      alert("Please select an employee");

      return;
    }

    const formData = new FormData();

    formData.append(
      "documentType",
      documentType
    );

    formData.append(
      "file",
      selectedFile
    );

    try {

      setUploading(true);

      if (isEmployee) {

        await api.post(
          `${DOCUMENT_API}/me`,
          formData
        );

      } else {

        await api.post(
          `${DOCUMENT_API}/employee/${selectedEmployeeId}`,
          formData
        );

      }

      setSelectedFile(null);

      event.target.reset();

      if (isEmployee) {

        await loadMyDocuments();

      } else {

        await loadDocuments(
          selectedEmployeeId
        );

      }

      alert(
        "Document uploaded successfully"
      );

    } catch (error) {

      console.error(
        "Failed to upload document",
        error
      );

      alert(
        error.response?.data?.message ||
        "Failed to upload document"
      );

    } finally {

      setUploading(false);

    }
  };

  const handleDownload = async (document) => {

    try {

      const url = isEmployee
        ? `${DOCUMENT_API}/me/${document.id}/download`
        : `${DOCUMENT_API}/${document.id}/download`;

      const response = await api.get(
        url,
        {
          responseType: "blob"
        }
      );

      const blob = new Blob(
        [response.data],
        {
          type: document.contentType
        }
      );

      const urlObject =
        window.URL.createObjectURL(blob);

      const link =
        window.document.createElement("a");

      link.href = urlObject;
      link.download = document.fileName;

      window.document.body.appendChild(link);

      link.click();

      link.remove();

      window.URL.revokeObjectURL(urlObject);

    } catch (error) {

      console.error(
        "Failed to download document",
        error
      );

      alert(
        error.response?.data?.message ||
        "Failed to download document"
      );

    }
  };

  const handleDelete = async (document) => {

    const confirmed =
      window.confirm(
        `Are you sure you want to delete "${document.fileName}"?`
      );

    if (!confirmed) {
      return;
    }

    try {

      const url = isEmployee
        ? `${DOCUMENT_API}/me/${document.id}`
        : `${DOCUMENT_API}/${document.id}`;

      await api.delete(url);

      if (isEmployee) {

        await loadMyDocuments();

      } else {

        await loadDocuments(
          selectedEmployeeId
        );

      }

      alert(
        "Document deleted successfully"
      );

    } catch (error) {

      console.error(
        "Failed to delete document",
        error
      );

      alert(
        error.response?.data?.message ||
        "Failed to delete document"
      );

    }
  };

  const formatFileSize = (bytes) => {

    if (bytes < 1024) {
      return `${bytes} B`;
    }

    if (bytes < 1024 * 1024) {
      return `${(bytes / 1024).toFixed(1)} KB`;
    }

    return `${(
      bytes / (1024 * 1024)
    ).toFixed(1)} MB`;
  };

  const formatDate = (dateTime) => {

    if (!dateTime) {
      return "-";
    }

    return new Date(
      dateTime
    ).toLocaleDateString();
  };

  const selectedEmployee =
    employees.find(
      employee =>
        String(employee.id) ===
        String(selectedEmployeeId)
    );

  return (
    <div className="page-container">

      <div className="page-header">

        <div>

          <h1>
            {isEmployee
              ? "My Documents"
              : "Documents"}
          </h1>

          <p>
            {isEmployee
              ? "Manage your identity and other documents."
              : "Manage employee identity and other documents"
            }
          </p>

        </div>

      </div>

      {/* Admin Employee Selection */}

      {!isEmployee && (

        <div className="form-section">

          <h2>Select Employee</h2>

          <div className="form-group document-employee-select">

            <label>Employee</label>

            <select
              value={selectedEmployeeId}
              onChange={(event) =>
                setSelectedEmployeeId(
                  event.target.value
                )
              }
            >

              <option value="">
                Select an employee
              </option>

              {employees.map(employee => (

                <option
                  key={employee.id}
                  value={employee.id}
                >
                  {employee.employeeCode} -{" "}
                  {employee.fullName}
                </option>

              ))}

            </select>

          </div>

        </div>

      )}

      {/* Upload Section */}

      {(isEmployee || selectedEmployeeId) && (

        <div className="form-section">

          <h2>

            Upload Document

            {!isEmployee &&
              selectedEmployee && (

                <span className="table-secondary">

                  {" "}
                  for {selectedEmployee.fullName}

                </span>

              )}

          </h2>

          <form onSubmit={handleUpload}>

            <div className="document-upload-grid">

              <div className="form-group">

                <label>
                  Document Type
                </label>

                <select
                  value={documentType}
                  onChange={(event) =>
                    setDocumentType(
                      event.target.value
                    )
                  }
                >

                  <option value="AADHAAR">
                    Aadhaar
                  </option>

                  <option value="PAN">
                    PAN
                  </option>

                  <option value="OTHER">
                    Other
                  </option>

                </select>

              </div>

              <div className="form-group">

                <label>File</label>

                <input
                  type="file"
                  accept=".pdf,.jpg,.jpeg,.png"
                  onChange={handleFileChange}
                />

                <small className="file-hint">
                  PDF, JPG or PNG — Maximum 10 MB
                </small>

              </div>

              <div className="document-upload-action">

                <button
                  type="submit"
                  className="primary-button"
                  disabled={uploading}
                >
                  {uploading
                    ? "Uploading..."
                    : "Upload Document"}
                </button>

              </div>

            </div>

          </form>

        </div>

      )}

      {/* Documents List */}

      {(isEmployee || selectedEmployeeId) && (

        <div className="details-card">

          <div className="leave-list-header">

            <div>

              <h2>
                {isEmployee
                  ? "My Documents"
                  : "Employee Documents"}
              </h2>

              <p className="table-secondary">

                {documents.length} document
                {documents.length !== 1
                  ? "s"
                  : ""}

              </p>

            </div>

          </div>

          {loading ? (

            <p>Loading...</p>

          ) : documents.length === 0 ? (

            <div className="empty-state">
              {isEmployee
                ? "You have no documents uploaded."
                : "No documents uploaded for this employee."
              }
            </div>

          ) : (

            <div className="employee-table-container">

              <table className="employee-table">

                <thead>

                  <tr>

                    <th>Document Type</th>
                    <th>File Name</th>
                    <th>File Type</th>
                    <th>Size</th>
                    <th>Uploaded On</th>
                    <th>Actions</th>

                  </tr>

                </thead>

                <tbody>

                  {documents.map(document => (

                    <tr key={document.id}>

                      <td>

                        <strong>
                          {document.documentType}
                        </strong>

                      </td>

                      <td>
                        {document.fileName}
                      </td>

                      <td>
                        {document.contentType}
                      </td>

                      <td>
                        {formatFileSize(
                          document.fileSize
                        )}
                      </td>

                      <td>
                        {formatDate(
                          document.createdAt
                        )}
                      </td>

                      <td>

                        <div className="document-actions">

                          <button
                            className="table-button"
                            onClick={() =>
                              handleDownload(
                                document
                              )
                            }
                          >
                            Download
                          </button>

                          <button
                            className="table-button danger-button"
                            onClick={() =>
                              handleDelete(
                                document
                              )
                            }
                          >
                            Delete
                          </button>

                        </div>

                      </td>

                    </tr>

                  ))}

                </tbody>

              </table>

            </div>

          )}

        </div>

      )}

    </div>
  );
}

export default Documents;