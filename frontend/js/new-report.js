
const API_URL = "/api/v1";

const token = sessionStorage.getItem("civicpulse_token");

if (!token) {
    window.location.href = "/";
}

const reportForm = document.getElementById("reportForm");
const message = document.getElementById("formMessage");
const submitButton = document.getElementById("submitButton");
const imageInput = document.getElementById("image");
const imagePreview = document.getElementById("imagePreview");
const analyzeButton = document.getElementById("analyzeButton");
const aiMessage = document.getElementById("aiMessage");
const aiResult = document.getElementById("aiResult");
const aiDetection = document.getElementById("aiDetection");
const aiCategory = document.getElementById("aiCategory");
const aiConfidence = document.getElementById("aiConfidence");

// Logout
document.getElementById("logoutButton").addEventListener("click", () => {
    sessionStorage.removeItem("civicpulse_token");
    sessionStorage.removeItem("civicpulse_user");
    window.location.href = "/";
});

// Image preview only (not uploaded yet)
let previewURL = null;

imageInput.addEventListener("change", () => {
    const file = imageInput.files[0];

    if (previewURL) {
        URL.revokeObjectURL(previewURL);
        previewURL = null;
    }

    imagePreview.hidden = true;

    if (!file) return;

    const allowedTypes = ["image/jpeg", "image/png", "image/webp"];

    if (!allowedTypes.includes(file.type)) {
        message.textContent = "Please select a JPG, PNG or WEBP image.";
        imageInput.value = "";
        return;
    }

    if (file.size > 5 * 1024 * 1024) {
        message.textContent = "Image size must be below 5 MB.";
        imageInput.value = "";
        return;
    }

    previewURL = URL.createObjectURL(file);
    imagePreview.src = previewURL;
    imagePreview.hidden = false;
    message.textContent = "";
});

// AI Image Analysis
analyzeButton.addEventListener("click", async () => {

    const selectedImage = imageInput.files[0];

    if (!selectedImage) {
        aiMessage.textContent = "Please select an image first.";
        return;
    }

    analyzeButton.disabled = true;
    analyzeButton.textContent = "Analyzing...";
    aiMessage.textContent = "AI is analyzing your image...";
    aiResult.hidden = true;

    const formData = new FormData();
    formData.append("image", selectedImage);

    try {
        const response = await fetch(`${API_URL}/reports/analyze`, {
            method: "POST",
            headers: {
                "Authorization": `Bearer ${token}`
            },
            body: formData
        });

        const result = await response.json();

        if (response.status === 401) {
            sessionStorage.removeItem("civicpulse_token");
            sessionStorage.removeItem("civicpulse_user");
            window.location.href = "/";
            return;
        }

        if (!response.ok) {
            throw new Error(result.message || "AI analysis failed.");
        }

        const analysis = result.analysis;

        aiDetection.textContent =
            `Issue detected: ${analysis.detected ? "Yes" : "No"}`;

        aiCategory.textContent =
            `Suggested category: ${analysis.suggested_category || "Not identified"}`;

        aiConfidence.textContent =
            `Number of detections: ${analysis.count}`;

        aiResult.hidden = false;
        aiMessage.textContent = analysis.message || "Analysis completed.";

    } catch (error) {
        aiMessage.textContent = error.message;
    } finally {
        analyzeButton.disabled = false;
        analyzeButton.textContent = "Analyze Image with AI";
    }
});

// Submit report
reportForm.addEventListener("submit", async (event) => {
    event.preventDefault();

    message.textContent = "";

    const category = document.getElementById("category").value;
    const description = document.getElementById("description").value.trim();
    const location = document.getElementById("location").value.trim();

    const latitudeValue = document.getElementById("latitude").value.trim();
    const longitudeValue = document.getElementById("longitude").value.trim();

    if (Boolean(latitudeValue) !== Boolean(longitudeValue)) {
        message.textContent = "Enter both latitude and longitude, or leave both empty.";
        return;
    }

    const formData = new FormData();

    formData.append("category", category);
    formData.append("description", description);
    formData.append("location", location);

    if (latitudeValue && longitudeValue) {
        formData.append("latitude", latitudeValue);
        formData.append("longitude", longitudeValue);
    }

    const selectedImage = imageInput.files[0];

    if (selectedImage) {
        formData.append("image", selectedImage);
    }

    submitButton.disabled = true;
    submitButton.textContent = "Submitting...";

    try {
        const response = await fetch(`${API_URL}/reports/`, {
            method: "POST",
            headers: {
                "Authorization": `Bearer ${token}`
            },
            body: formData
        });

        const result = await response.json();

        if (response.status === 401) {
            sessionStorage.removeItem("civicpulse_token");
            sessionStorage.removeItem("civicpulse_user");
            window.location.href = "/";
            return;
        }

        if (!response.ok) {
            throw new Error(result.message || "Could not submit report.");
        }

        message.textContent = "Report submitted successfully!";

        reportForm.reset();
        imagePreview.hidden = true;

        if (previewURL) {
            URL.revokeObjectURL(previewURL);
            previewURL = null;
        }

        setTimeout(() => {
            window.location.href = "/dashboard";
        }, 1200);

    } catch (error) {
        message.textContent = error.message;
    } finally {
        submitButton.disabled = false;
        submitButton.textContent = "Submit Report";
    }
});
