const form = document.querySelector("#application-form");
const applicationsTable = document.querySelector("#applicationsTable");
const applicationCount = document.querySelector("#application-count");
const message = document.querySelector("#message");
const formTitle = document.querySelector("#form-title");
const submitButton = document.querySelector("#submit-button");
const cancelEditButton = document.querySelector("#cancel-edit");
const refreshButton = document.querySelector("#refresh-button");

let editingId = null;

async function apiRequest(url, options = {}) {
  const response = await fetch(url, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...options.headers,
    },
  });
  if (response.status === 204) return null;
  const payload = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(payload.error || "The request could not be completed.");
  return payload;
}

async function loadApplications() {
  applicationsTable.setAttribute("aria-busy", "true");
  renderEmptyRow("Loading applications...");
  try {
    const applications = await apiRequest("/items");
    applicationCount.textContent = String(applications.length);
    applicationsTable.replaceChildren();
    if (applications.length === 0) {
      renderEmptyRow("No applications found.");
      return;
    }
    for (const application of applications) {
      applicationsTable.append(makeApplicationRow(application));
    }
  } catch (error) {
    applicationCount.textContent = "0";
    renderEmptyRow("Applications could not be loaded.");
    showMessage(error.message, true);
  } finally {
    applicationsTable.setAttribute("aria-busy", "false");
  }
}

function renderEmptyRow(text) {
  const row = document.createElement("tr");
  const cell = document.createElement("td");
  cell.colSpan = 8;
  cell.className = "empty-state";
  cell.textContent = text;
  row.append(cell);
  applicationsTable.replaceChildren(row);
}

function makeApplicationRow(application) {
  const row = document.createElement("tr");
  row.append(
    makeCell(application.id, "id-cell", application.id),
    makeCell(application.applicantName),
    makeCell(application.applicantEmail),
    makeCell(formatAmount(application.requestedAmount)),
    makeCell(formatAmount(application.annualIncome)),
    makeCell(application.purpose, "purpose-cell", application.purpose)
  );

  const statusCell = document.createElement("td");
  const status = document.createElement("span");
  status.className = "status status-" + application.status.toLowerCase().replaceAll("_", "-");
  status.textContent = application.status.replaceAll("_", " ").toLowerCase();
  statusCell.append(status);
  row.append(statusCell);

  const actionsCell = document.createElement("td");
  const actions = document.createElement("div");
  actions.className = "table-actions";
  const editButton = makeButton("Edit", "btn btn-secondary");
  editButton.addEventListener("click", () => editApplication(application.id));
  const deleteButton = makeButton("Delete", "btn btn-delete");
  deleteButton.addEventListener("click", () => deleteApplication(application));
  actions.append(editButton, deleteButton);
  actionsCell.append(actions);
  row.append(actionsCell);

  return row;
}

function makeCell(value, className = "", title = "") {
  const cell = document.createElement("td");
  cell.textContent = value ?? "";
  if (className) cell.className = className;
  if (title) cell.title = title;
  return cell;
}

function makeButton(label, className) {
  const button = document.createElement("button");
  button.type = "button";
  button.className = className;
  button.textContent = label;
  return button;
}

async function editApplication(id) {
  try {
    const application = await apiRequest("/items/" + encodeURIComponent(id));
    editingId = application.id;
    for (const [field, value] of Object.entries(application)) {
      const input = form.elements.namedItem(field);
      if (input) input.value = value;
    }
    formTitle.textContent = "Edit Application";
    submitButton.textContent = "Save Changes";
    cancelEditButton.hidden = false;
    document.querySelector("#new-application").scrollIntoView({ behavior: "smooth", block: "start" });
  } catch (error) {
    showMessage(error.message, true);
  }
}

async function deleteApplication(application) {
  if (!window.confirm("Delete the application from " + application.applicantName + "?")) return;
  try {
    await apiRequest("/items/" + encodeURIComponent(application.id), { method: "DELETE" });
    if (editingId === application.id) resetForm();
    showMessage("Application deleted.");
    await loadApplications();
  } catch (error) {
    showMessage(error.message, true);
  }
}

function formatAmount(value) {
  return new Intl.NumberFormat(undefined, { maximumFractionDigits: 2 }).format(Number(value));
}

function showMessage(text, isError = false) {
  message.textContent = text;
  message.className = isError ? "message message-error" : "message";
  message.hidden = false;
  window.clearTimeout(showMessage.timeoutId);
  showMessage.timeoutId = window.setTimeout(() => { message.hidden = true; }, 5000);
}

function resetForm() {
  form.reset();
  editingId = null;
  formTitle.textContent = "Create New Application";
  submitButton.textContent = "Create Application";
  cancelEditButton.hidden = true;
}

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  submitButton.disabled = true;
  try {
    const application = Object.fromEntries(new FormData(form).entries());
    const url = editingId ? "/items/" + encodeURIComponent(editingId) : "/items";
    await apiRequest(url, {
      method: editingId ? "PUT" : "POST",
      body: JSON.stringify(application),
    });
    showMessage(editingId ? "Application updated." : "Application created.");
    resetForm();
    await loadApplications();
  } catch (error) {
    showMessage(error.message, true);
  } finally {
    submitButton.disabled = false;
  }
});

cancelEditButton.addEventListener("click", resetForm);
refreshButton.addEventListener("click", loadApplications);
loadApplications();

