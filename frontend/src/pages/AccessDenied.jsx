import { Link } from "react-router-dom";

export default function AccessDenied() {
  return (
    <main className="page-container">
      <section className="details-card access-denied">
        <span className="access-denied-code">403</span>
        <h1>You don’t have access to this page</h1>
        <p>
          Your account doesn’t have permission to view this workspace area.
          If you think this is a mistake, contact your administrator.
        </p>
        <Link className="primary-button" to="/">
          Back to dashboard
        </Link>
      </section>
    </main>
  );
}
