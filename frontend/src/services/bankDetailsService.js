import api from "./api";

export async function getMyBankDetails() {
  const response = await api.get("/employees/me/bank-details");
  return response.data;
}

export async function getMyBankDetailsForEdit() {
  const response = await api.get("/employees/me/bank-details/edit");
  return response.data;
}

export async function updateMyBankDetails(details) {
  const response = await api.put("/employees/me/bank-details", details);
  return response.data;
}

export async function getEmployeeBankDetails(employeeId) {
  const response = await api.get(`/employees/${employeeId}/bank-details`);
  return response.data;
}
