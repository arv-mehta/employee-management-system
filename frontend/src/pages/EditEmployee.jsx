import { useParams } from "react-router-dom";
import EmployeeForm from "../components/EmployeeForm";

function EditEmployee() {

  const { id } = useParams();

  return <EmployeeForm employeeId={id} />;
}

export default EditEmployee;