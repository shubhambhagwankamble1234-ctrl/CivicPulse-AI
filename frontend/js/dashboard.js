
const API = "/api/v1";

const token = sessionStorage.getItem("civicpulse_token");

const user = JSON.parse(
    sessionStorage.getItem("civicpulse_user") || "null"
);

const isAdmin = user?.role === "admin";

const reportsTable = document.getElementById("reportsTable");
const message = document.getElementById("message");

const adminFilters = document.getElementById("adminFilters");
const reportSearch = document.getElementById("reportSearch");
const categoryFilter = document.getElementById("categoryFilter");
const statusFilter = document.getElementById("statusFilter");
const resetFilters = document.getElementById("resetFilters");
const filterResultCount = document.getElementById("filterResultCount");

let allReports = [];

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
        "Review, filter and manage civic complaints.";

    document.getElementById("actionsHeader").hidden = false;
    document.getElementById("newReportButton").hidden = true;

    adminFilters.hidden = false;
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

// Private report image loading
async function loadReportImage(report, imageElement, imageMessage) {
    if (!report.image_path) {
        imageMessage.textContent = "No image attached";
        return;
    }

    imageMessage.textContent = "Loading image...";

    try {
        const response = await fetch(
            `${API}/reports/${report.id}/image-url`,
            {
                headers: {
                    Authorization: `Bearer ${token}`
                }
            }
        );

        if (response.status === 401) {
            logout();
            return;
        }

        if (!response.ok) {
            throw new Error("Unable to load image");
        }

        const data = await response.json();

        if (!data.image_url) {
            throw new Error("Image URL unavailable");
        }

        imageElement.onload = () => {
            imageElement.hidden = false;
            imageMessage.hidden = true;
        };

        imageElement.onerror = () => {
            imageElement.hidden = true;
            imageMessage.hidden = false;
            imageMessage.textContent =
                "Image could not be displayed";
        };

        imageElement.hidden = false;
        imageElement.loading = "eager";
        imageElement.src = data.image_url;

    } catch (error) {
        imageElement.hidden = true;
        imageMessage.hidden = false;
        imageMessage.textContent = "Image unavailable";

        console.error(
            `Unable to load image for report #${report.id}`
        );
    }
}

// Admin report status update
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

        showMessage(
            `Report #${reportId} status updated successfully.`
        );

        await loadDashboard();

    } catch (error) {
        showMessage(error.message);
        button.disabled = false;
        button.textContent = "Save";
    }
}

// Render report table
function displayReports(reports) {
    reportsTable.replaceChildren();

    if (reports.length === 0) {
        const row = document.createElement("tr");
        const cell = document.createElement("td");

        cell.colSpan = isAdmin ? 7 : 6;

        cell.textContent = isAdmin
            ? "No reports match your filters."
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

        values.forEach((value, index) => {
            const cell = document.createElement("td");
            cell.textContent = value;

            if (index === 2) {
                const imageElement = document.createElement("img");

                imageElement.className = "report-image";
                imageElement.alt = `Image for report #${report.id}`;
                imageElement.loading = "eager";
                imageElement.hidden = true;

                const imageMessage = document.createElement("p");
                imageMessage.className = "report-image-message";

                cell.appendChild(document.createElement("br"));
                cell.appendChild(imageElement);
                cell.appendChild(imageMessage);

                loadReportImage(
                    report,
                    imageElement,
                    imageMessage
                );
            }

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

// Filter reports using admin controls
function applyFilters() {
    const searchTerm = reportSearch.value.trim().toLowerCase();
    const selectedCategory = categoryFilter.value;
    const selectedStatus = statusFilter.value;

    const filteredReports = allReports.filter(report => {
        const searchableText = [
            report.id,
            report.category,
            report.description,
            report.location,
            report.priority,
            report.status
        ].join(" ").toLowerCase();

        const matchesSearch =
            searchableText.includes(searchTerm);

        const matchesCategory =
            !selectedCategory ||
            report.category === selectedCategory;

        const matchesStatus =
            !selectedStatus ||
            report.status === selectedStatus;

        return (
            matchesSearch &&
            matchesCategory &&
            matchesStatus
        );
    });

    filterResultCount.textContent =
        `Showing ${filteredReports.length} of ${allReports.length} reports`;

    displayReports(filteredReports);
}

// Filter event listeners
reportSearch.addEventListener("input", applyFilters);

categoryFilter.addEventListener("change", applyFilters);

statusFilter.addEventListener("change", applyFilters);

resetFilters.addEventListener("click", () => {
    reportSearch.value = "";
    categoryFilter.value = "";
    statusFilter.value = "";

    applyFilters();
});

// Load dashboard data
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

        allReports = data.reports || [];

        // Statistics always use the complete report list
        updateStats(allReports);

        if (isAdmin) {
            applyFilters();
        } else {
            displayReports(allReports);
        }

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
