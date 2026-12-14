const path = require("node:path");
const { randomUUID } = require("node:crypto");
const express = require("express");
const { Pool } = require("pg");

const app = express();
const port = Number(process.env.WEB_PORT || 3000);
const pool = new Pool({
  host: process.env.POSTGRES_HOST || "localhost",
  port: Number(process.env.POSTGRES_PORT || 5432),
  database: process.env.POSTGRES_DB || "loan_applications",
  user: process.env.POSTGRES_USER || "loan_app",
  password: process.env.POSTGRES_PASSWORD,
});

const applicationColumns = `
  id,
  applicant_name AS "applicantName",
  applicant_email AS "applicantEmail",
  requested_amount AS "requestedAmount",
  annual_income AS "annualIncome",
  purpose,
  status,
  created_at AS "createdAt"
`;

const allowedStatuses = new Set(["SUBMITTED", "UNDER_REVIEW", "APPROVED", "REJECTED"]);
const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
const moneyPattern = /^\d{1,13}(?:\.\d{1,2})?$/;

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

app.use(express.json({ limit: "16kb" }));

app.get("/healthz", (_request, response) => {
  response.json({ status: "ok" });
});

app.get("/items", async (_request, response) => {
  const result = await pool.query(
    `SELECT ${applicationColumns} FROM loan_applications ORDER BY created_at DESC, id`
  );
  response.json(result.rows);
});

app.get("/items/:id", async (request, response) => {
  const id = readId(request.params.id);
  const result = await pool.query(
    `SELECT ${applicationColumns} FROM loan_applications WHERE id = $1`,
    [id]
  );
  if (result.rowCount === 0) {
    throw new HttpError(404, "Loan application not found.");
  }
  response.json(result.rows[0]);
});

app.post("/items", async (request, response) => {
  const application = readApplication(request.body);
  const result = await pool.query(
    `INSERT INTO loan_applications (
       id, applicant_name, applicant_email, requested_amount,
       annual_income, purpose, status, created_at
     ) VALUES ($1, $2, $3, $4, $5, $6, $7, NOW())
     RETURNING ${applicationColumns}`,
    [
      randomUUID(),
      application.applicantName,
      application.applicantEmail,
      application.requestedAmount,
      application.annualIncome,
      application.purpose,
      application.status,
    ]
  );
  response.status(201).json(result.rows[0]);
});

app.put("/items/:id", async (request, response) => {
  const id = readId(request.params.id);
  const application = readApplication(request.body);
  const result = await pool.query(
    `UPDATE loan_applications
     SET applicant_name = $2, applicant_email = $3, requested_amount = $4,
         annual_income = $5, purpose = $6, status = $7
     WHERE id = $1
     RETURNING ${applicationColumns}`,
    [
      id,
      application.applicantName,
      application.applicantEmail,
      application.requestedAmount,
      application.annualIncome,
      application.purpose,
      application.status,
    ]
  );
  if (result.rowCount === 0) {
    throw new HttpError(404, "Loan application not found.");
  }
  response.json(result.rows[0]);
});

app.delete("/items/:id", async (request, response) => {
  const id = readId(request.params.id);
  const result = await pool.query("DELETE FROM loan_applications WHERE id = $1", [id]);
  if (result.rowCount === 0) {
    throw new HttpError(404, "Loan application not found.");
  }
  response.status(204).end();
});

app.use(express.static(path.join(__dirname, "public")));

app.use("/items", (_request, response) => {
  response.status(404).json({ error: "API endpoint not found." });
});

app.use((error, _request, response, _next) => {
  if (error instanceof HttpError) {
    response.status(error.status).json({ error: error.message });
    return;
  }
  if (error instanceof SyntaxError && "body" in error) {
    response.status(400).json({ error: "Request body must contain valid JSON." });
    return;
  }
  console.error(error);
  response.status(500).json({ error: "The request could not be completed." });
});

function readId(value) {
  if (!uuidPattern.test(value)) {
    throw new HttpError(400, "Application ID must be a valid UUID.");
  }
  return value;
}

function readApplication(body) {
  if (!body || typeof body !== "object" || Array.isArray(body)) {
    throw new HttpError(400, "Request body must be a JSON object.");
  }

  const applicantName = readText(body.applicantName, "Applicant name", 120);
  const applicantEmail = readText(body.applicantEmail, "Applicant email", 254);
  const purpose = readText(body.purpose, "Loan purpose", 500);
  const requestedAmount = readMoney(body.requestedAmount, "Requested amount", false);
  const annualIncome = readMoney(body.annualIncome, "Annual income", true);
  const status = body.status === undefined ? "SUBMITTED" : String(body.status).toUpperCase();

  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(applicantEmail)) {
    throw new HttpError(400, "Applicant email must be a valid email address.");
  }
  if (!allowedStatuses.has(status)) {
    throw new HttpError(400, "Status must be SUBMITTED, UNDER_REVIEW, APPROVED, or REJECTED.");
  }

  return { applicantName, applicantEmail, requestedAmount, annualIncome, purpose, status };
}

function readText(value, label, maxLength) {
  if (typeof value !== "string" || value.trim().length === 0 || value.trim().length > maxLength) {
    throw new HttpError(400, `${label} is required and must be at most ${maxLength} characters.`);
  }
  return value.trim();
}

function readMoney(value, label, allowZero) {
  const normalized = typeof value === "number" ? String(value) : value;
  if (typeof normalized !== "string" || !moneyPattern.test(normalized)) {
    throw new HttpError(400, `${label} must be a number with up to 13 integer digits and 2 decimal places.`);
  }
  if (Number(normalized) < 0 || (!allowZero && Number(normalized) === 0)) {
    throw new HttpError(400, `${label} must be ${allowZero ? "zero or greater" : "greater than zero"}.`);
  }
  return normalized;
}

const server = app.listen(port, () => {
  console.log(`Loan application web app listening at http://localhost:${port}`);
});

async function shutdown() {
  server.close(async () => {
    await pool.end();
    process.exit(0);
  });
}

process.on("SIGINT", shutdown);
process.on("SIGTERM", shutdown);
