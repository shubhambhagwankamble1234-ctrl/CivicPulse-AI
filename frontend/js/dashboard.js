
const API = "/api/v1";

const token = sessionStorage.getItem("civicpulse_token");

const user = JSON.parse(
    sessionStorage.getItem("civicpulse_user") || "null"
);

const isAdmin = user?.role === "admin";

const reportsTable = document.getElementById("reportsTable");
const message = document.getElementById("message");

if (!token || !user) {
    window.location.href = "/";
}

document.getElementById("userName").textContent =
    user?.name || "Citizen";

// Configure dashboard according to user role
if (isAdmin) {
    document.getElementById("dashboardRoleLabel").textContent =
        "Admin Portal";

    document.getElementById("dashboardEyebrow").textContent =
        "ADMIN DASHBOARD";

    document.getElementById("dashboardDescription").textContent =
        "Monitor and manage all civic complaints.";

    document.getElementById("reportsTitle").textContent =
        "All Reports";

    document.getElementById("reportsDescription").textContent =
        "Review complaints and update their status.";

    document.getElementById("actionsHeader").hidden = false;

    document.getElementById("newReportButton").hidden = true;
}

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

async function updateReportStatus(reportId, status, button) {
    button.disabled = true;
    button.textContent = "Saving...";

    try {
        const response = await fetch(
            `${API}/reports/${reportId}/status`,
            {
                method: "PATCH",
                headers: {
                    "Content-Type": "application/json",
                    Authorization: `Bearer ${token}`
                },
                body: JSON.stringify({ status })
            }
        );

        const data = await response.json();

        if (response.status === 401) {
            logout();
            return;
        }

        if (!response.ok) {
            throw new Error(
                data.message || "Unable to update report status"
            );
        }

        showMessage(`Report #${reportId} status updated successfully.`);
        await loadDashboard();

    } catch (error) {
        showMessage(error.message);
        button.disabled = false;
        button.textContent = "Save";
    }
}

function displayReports(reports) {
    reportsTable.replaceChildren();

    if (reports.length === 0) {
        const row = document.createElement("tr");
        const cell = document.createElement("td");

        cell.colSpan = isAdmin ? 7 : 6;
        cell.textContent = isAdmin
            ? "No reports have been submitted yet."
            : "You haven't submitted any reports yet.";

        row.appendChild(cell);
        reportsTable.appendChild(row);
        return;
    }

    reports.forEach(report => {
        const row = document.createElement("tr");

        const values = [
            `#${report.id}`,
            report.category.replaceAll("_", " "),
            report.description,
            report.location,
            report.priority,
            report.status.replaceAll("_", " ")
        ];

        values.forEach(value => {
            const cell = document.createElement("td");
            cell.textContent = value;
            row.appendChild(cell);
        });

        if (isAdmin) {
            const actionCell = document.createElement("td");

            const statusSelect = document.createElement("select");
            statusSelect.className = "status-select";

            const statuses = [
                { value: "pending", label: "Pending" },
                { value: "in_progress", label: "In Progress" },
                { value: "resolved", label: "Resolved" }
            ];

            statuses.forEach(status => {
                const option = document.createElement("option");
                option.value = status.value;
                option.textContent = status.label;

                if (report.status === status.value) {
                    option.selected = true;
                }

                statusSelect.appendChild(option);
            });

            const saveButton = document.createElement("button");
            saveButton.className = "status-save-button";
            saveButton.textContent = "Save";

            saveButton.addEventListener("click", () => {
                if (statusSelect.value === report.status) {
                    showMessage("Please select a different status.");
                    return;
                }

                updateReportStatus(
                    report.id,
                    statusSelect.value,
                    saveButton
                );
            });

            actionCell.appendChild(statusSelect);
            actionCell.appendChild(saveButton);
            row.appendChild(actionCell);
        }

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
        window.location.href = "/new-report";
    });

loadDashboard();
