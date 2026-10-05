import { useEffect, useState } from "react";
import axios from "axios";

const EMPLOYEE_API = "http://localhost:8080/api/employees";
const DOCUMENT_API = "http://localhost:8080/api/documents";

function Documents() {
  const [employees, setEmployees] = useState([]);
  const [selectedEmployeeId, setSelectedEmployeeId] = useState("");
  const [documents, setDocuments] = useState([]);

  const [documentType, setDocumentType] = useState("AADHAAR");
  const [selectedFile, setSelectedFile] = useState(null);

  const [loading, setLoading] = useState(false);
  const [uploading, setUploading] = useState(false);

  useEffect(() => {
    loadEmployees();
  }, []);

  useEffect(() => {
    if (selectedEmployeeId) {
      loadDocuments(selectedEmployeeId);
    } else {
      setDocuments([]);
    }
  }, [selectedEmployeeId]);

  const loadEmployees = async () => {
    try {
      setLoading(true);

      const response = await axios.get(EMPLOYEE_API);

      setEmployees(response.data);
    } catch (error) {
      console.error("Failed to load employees", error);

      alert(
        error.response?.data?.message ||
        "Failed to load employees"
      );
    } finally {
      setLoading(false);
    }
  };

  const loadDocuments = async (employeeId) => {
    try {
      setLoading(true);

      const response = await axios.get(
        `${DOCUMENT_API}/employee/${employeeId}`
      );

      setDocuments(response.data);
    } catch (error) {
      console.error("Failed to load documents", error);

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
      alert("File size cannot exceed 10 MB");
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
      alert("Only PDF, JPG and PNG files are allowed");
      event.target.value = "";
      setSelectedFile(null);
      return;
    }

    setSelectedFile(file);
  };

  const handleUpload = async (event) => {
    event.preventDefault();

    if (!selectedEmployeeId) {
      alert("Please select an employee");
      return;
    }

    if (!selectedFile) {
      alert("Please select a file");
      return;
    }

    const formData = new FormData();

    formData.append("documentType", documentType);
    formData.append("file", selectedFile);

    try {
      setUploading(true);

      await axios.post(
        `${DOCUMENT_API}/employee/${selectedEmployeeId}`,
        formData
      );

      setSelectedFile(null);
      event.target.reset();

      await loadDocuments(selectedEmployeeId);

      alert("Document uploaded successfully");
    } catch (error) {
      console.error("Failed to upload document", error);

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
      const response = await axios.get(
        `${DOCUMENT_API}/${document.id}/download`,
        {
          responseType: "blob"
        }
      );

      const blob = new Blob(
        [response.data],
        { type: document.contentType }
      );

      const url = window.URL.createObjectURL(blob);

      const link = window.document.createElement("a");

      link.href = url;
      link.download = document.fileName;

      window.document.body.appendChild(link);

      link.click();

      link.remove();

      window.URL.revokeObjectURL(url);

    } catch (error) {
      console.error("Failed to download document", error);

      alert(
        error.response?.data?.message ||
        "Failed to download document"
      );
    }
  };

  const handleDelete = async (document) => {
    const confirmed = window.confirm(
      `Are you sure you want to delete "${document.fileName}"?`
    );

    if (!confirmed) {
      return;
    }

    try {
      await axios.delete(
        `${DOCUMENT_API}/${document.id}`
      );

      await loadDocuments(selectedEmployeeId);

      alert("Document deleted successfully");

    } catch (error) {
      console.error("Failed to delete document", error);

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

    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  };

  const formatDate = (dateTime) => {
    if (!dateTime) {
      return "-";
    }

    return new Date(dateTime).toLocaleDateString();
  };

  const selectedEmployee = employees.find(
    employee =>
      String(employee.id) === String(selectedEmployeeId)
  );

  return (
    <div className="page-container">

      <div className="page-header">
        <div>
          <h1>Documents</h1>
          <p>
            Manage employee identity and other documents
          </p>
        </div>
      </div>

      {/* Employee Selection */}

      <div className="form-section">

        <h2>Select Employee</h2>

        <div className="form-group">

          <label>Employee</label>

          <select
            value={selectedEmployeeId}
            onChange={(event) =>
              setSelectedEmployeeId(event.target.value)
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
                {employee.employeeCode} - {employee.fullName}
              </option>
            ))}
          </select>

        </div>

      </div>

      {/* Upload Section */}

      {selectedEmployeeId && (
        <div className="form-section">

          <h2>
            Upload Document
            {selectedEmployee && (
              <span className="table-secondary">
                {" "}for {selectedEmployee.fullName}
              </span>
            )}
          </h2>

          <form onSubmit={handleUpload}>

            <div className="document-upload-grid">

              <div className="form-group">

                <label>Document Type</label>

                <select
                  value={documentType}
                  onChange={(event) =>
                    setDocumentType(event.target.value)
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

      {selectedEmployeeId && (
        <div className="details-card">

          <div className="leave-list-header">

            <div>
              <h2>Employee Documents</h2>

              <p className="table-secondary">
                {documents.length} document
                {documents.length !== 1 ? "s" : ""}
              </p>
            </div>

          </div>

          {loading ? (
            <p>Loading...</p>
          ) : documents.length === 0 ? (
            <div className="empty-state">
              No documents uploaded for this employee.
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
                        {formatFileSize(document.fileSize)}
                      </td>

                      <td>
                        {formatDate(document.createdAt)}
                      </td>

                      <td>

                        <div className="document-actions">

                          <button
                            className="table-button"
                            onClick={() =>
                              handleDownload(document)
                            }
                          >
                            Download
                          </button>

                          <button
                            className="table-button danger-button"
                            onClick={() =>
                              handleDelete(document)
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