
const API = "/api/v1";

const token = sessionStorage.getItem("civicpulse_token");

const user = JSON.parse(
    sessionStorage.getItem("civicpulse_user") || "null"
);

const reportsTable = document.getElementById("reportsTable");
const message = document.getElementById("message");

if (!token || !user) {
    window.location.href = "/";
}

document.getElementById("userName").textContent =
    user?.name || "Citizen";

function logout() {
    sessionStorage.removeItem("civicpulse_token");
    sessionStorage.removeItem("civicpulse_user");

    window.location.href = "/";
}

document.getElementById("logoutButton")
    .addEventListener("click", logout);

function showMessage(text) {
    message.textContent = text;
}

function updateStats(reports) {
    document.getElementById("totalReports").textContent =
        reports.length;

    document.getElementById("pendingReports").textContent =
        reports.filter(r => r.status === "pending").length;

    document.getElementById("progressReports").textContent =
        reports.filter(r => r.status === "in_progress").length;

    document.getElementById("resolvedReports").textContent =
        reports.filter(r => r.status === "resolved").length;
}

function displayReports(reports) {
    reportsTable.replaceChildren();

    if (reports.length === 0) {
        const row = document.createElement("tr");
        const cell = document.createElement("td");

        cell.colSpan = 6;
        cell.textContent = "You haven't submitted any reports yet.";

        row.appendChild(cell);
        reportsTable.appendChild(row);
        return;
    }

    reports.forEach(report => {
        const row = document.createElement("tr");

        const values = [
            `#${report.id}`,
            report.category.replace("_", " "),
            report.description,
            report.location,
            report.priority,
            report.status.replace("_", " ")
        ];

        values.forEach(value => {
            const cell = document.createElement("td");
            cell.textContent = value;
            row.appendChild(cell);
        });

        reportsTable.appendChild(row);
    });
}

async function loadDashboard() {
    try {
        const response = await fetch(`${API}/reports/`, {
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        const data = await response.json();

        if (response.status === 401) {
            logout();
            return;
        }

        if (!response.ok) {
            throw new Error(data.message || "Unable to load reports");
        }

        const reports = data.reports || [];

        updateStats(reports);
        displayReports(reports);

    } catch (error) {
        showMessage(error.message);

        reportsTable.textContent = "Unable to load reports.";
    }
}

document.getElementById("newReportButton")
    .addEventListener("click", () => {
        alert("Report submission feature is coming next!");
    });

loadDashboard();
