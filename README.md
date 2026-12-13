# CivicPulse AI
### Intelligent Civic Problem Detection and Resolution Platform

CivicPulse AI is an AI-powered civic issue reporting and management platform designed to help citizens report civic problems such as potholes, road damage, and garbage accumulation. It uses a YOLO11n-based object detection model to analyze uploaded images and provide suggested issue categories.

The platform connects citizens with administrators through a centralized reporting and resolution workflow.

---

## 1. Problem Statement

Civic problems such as damaged roads, potholes, and improper waste disposal affect public safety and quality of life. Traditional complaint processes can make reporting and tracking these issues difficult.

CivicPulse AI aims to simplify this process through digital reporting, image-based AI assistance, and centralized complaint management.

## 2. Key Features

### Citizen Features
- User registration and login.
- Submit civic issue reports.
- Upload supporting images.
- AI-powered image analysis.
- View submitted reports and their status.
- Receive AI-suggested issue categories for manual review.

### Administrator Features
- Access the administrative dashboard.
- View submitted civic reports.
- Filter and manage reports.
- Update report status.
- Track complaints through their resolution workflow.

### AI Features
- YOLO11n-based object detection.
- ONNX Runtime inference.
- Detection of five model classes:
  - Pothole
  - Longitudinal crack
  - Transverse crack
  - Alligator crack
  - Garbage
- Maps road crack detections to the broader `road_damage` category.
- Provides detection count, confidence scores, and suggested category.

**Important:** AI predictions are suggestions. Citizens must review and manually select the final report category.

## 3. Technology Stack

| Component | Technology |
|---|---|
| Frontend | HTML, CSS, JavaScript |
| Backend | Python, Flask |
| Database | Supabase PostgreSQL |
| ORM | Flask-SQLAlchemy |
| Authentication | Token-based authentication |
| Image Storage | Supabase Storage |
| Object Detection | YOLO11n |
| Model Format | ONNX |
| Inference | ONNX Runtime |
| Image Processing | OpenCV, NumPy |
| Deployment | Render |
| Version Control | Git, GitHub |

## 4. System Architecture

```text
          CITIZEN / ADMIN
                 |
                 v
       HTML + CSS + JavaScript
                 |
                 v
           FLASK BACKEND
                 |
        +--------+--------+
        |        |        |
        v        v        v
   Authentication Reports  AI Service
        |        |        |
        v        v        v
      PostgreSQL       ONNX Runtime
        |                   |
        v                   v
   Supabase Storage     YOLO11n Model
        |
        v
   Report Images
```

The Flask application serves the frontend pages and provides REST API endpoints.

## 5. AI Model Information

CivicPulse AI uses a custom-trained YOLO11n object detection model.

**Model configuration**
- Architecture: YOLO11n
- Input resolution: 640 × 640
- Model format: ONNX
- Runtime: ONNX Runtime
- Execution provider: CPU
- Confidence threshold: 0.25
- IoU threshold: 0.45

**Detection classes**

| Class ID | Detection Class | Report Category |
|---:|---|---|
| 0 | pothole | pothole |
| 1 | longitudinal_crack | road_damage |
| 2 | transverse_crack | road_damage |
| 3 | alligator_crack | road_damage |
| 4 | garbage | garbage |

### Dataset Sources

The model dataset was prepared using:
- RDD2022 — Road Damage Dataset
- TACO — Trash Annotations in Context

### Validation Metrics

The recorded validation results are:

| Metric | Result |
|---|---:|
| Precision | 50.9% |
| Recall | 37.9% |
| mAP@50 | 40.1% |
| mAP@50–95 | 19.9% |

These results indicate that the model is experimental and has limitations. It may miss issues or predict an incorrect category under some conditions.

AI output should therefore be treated as decision-support information, not as a guaranteed diagnosis.

## 6. API Endpoints

Base API prefix:

`/api/v1`

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/auth/register` | Register a new user |
| POST | `/auth/login` | Authenticate a user |
| GET | `/auth/me` | Retrieve current user details |

### Reports

| Method | Endpoint | Description |
|---|---|---|
| POST | `/reports/` | Create a civic report |
| POST | `/reports/analyze` | Analyze an image using AI |
| GET | `/reports/` | Retrieve reports |
| GET | `/reports/<report_id>` | Retrieve an individual report |
| GET | `/reports/<report_id>/image-url` | Retrieve a report image URL |
| PATCH | `/reports/<report_id>/status` | Update report status |

### Health Check

`GET /api/v1/health`

Returns the API health status and application version.

## 7. Database and Image Storage

CivicPulse AI uses Supabase services:

- **PostgreSQL:** Stores user and report information.
- **Supabase Storage:** Stores uploaded report images.
- **Signed URLs:** Provides time-limited access to private report images.

The report workflow supports the statuses:
- `pending`
- `in_progress`
- `resolved`

## 8. Project Structure

```text
CivicPulse-AI/
|
|-- backend/
|   |-- app/
|   |   |-- models/
|   |   |-- routes/
|   |   |-- services/
|   |   |-- config.py
|   |   |-- extensions.py
|   |   |-- __init__.py
|   |
|   |-- requirements.txt
|   |-- run.py
|
|-- frontend/
|   |-- css/
|   |-- js/
|   |-- images/
|   |-- index.html
|   |-- register.html
|   |-- dashboard.html
|   |-- new-report.html
|
|-- ml/
|   |-- configs/
|   |-- datasets/
|   |-- models/
|       |-- best.onnx
|       |-- best.pt
|
|-- backups/
|-- .env.example
|-- .gitignore
|-- DEVELOPMENT_LOG.md
|-- PROJECT_STATE.md
|-- README.md
```

## 9. Local Development Setup

### Prerequisites

- Python 3.11 or compatible Python version.
- Git.
- Supabase project.
- CivicPulse AI repository.

### Step 1: Clone the Repository

```bash
git clone https://github.com/shubhambhagwankamble1234-ctrl/CivicPulse-AI.git
cd CivicPulse-AI
```

### Step 2: Create a Virtual Environment

```bash
python -m venv .venv
```

Activate it:

**Windows**
```bash
.venv\Scripts\activate
```

**Linux / GitHub Codespaces**
```bash
source .venv/bin/activate
```

### Step 3: Install Dependencies

```bash
pip install -r backend/requirements.txt
```

### Step 4: Configure Environment Variables

Create a `.env` file in the project root.

Configure the following variables using your own credentials:

```env
SECRET_KEY=your_secret_key
DATABASE_URL=your_database_connection_string
SUPABASE_URL=your_supabase_project_url
SUPABASE_SERVICE_ROLE_KEY=your_supabase_service_role_key
```

Never commit `.env` or expose service-role keys publicly.

### Step 5: Configure the AI Model

Ensure the trained ONNX model is available at:

```text
ml/models/best.onnx
```

The application loads this model when the AI analysis service is first used.

### Step 6: Run the Application

```bash
cd backend
python run.py
```

Open the local application at:

`http://localhost:5000`

Health endpoint:

`http://localhost:5000/api/v1/health`

## 10. Deployment

The application is deployed using Render.

The deployment uses:
- Build command: `pip install -r backend/requirements.txt`
- Start command: `cd backend && gunicorn run:app --bind 0.0.0.0:$PORT`
- Supabase PostgreSQL for database services.
- Supabase Storage for report images.
- ONNX model file included in the repository.

Required environment variables must be configured securely in the deployment environment.

## 11. Limitations

- AI predictions are not always accurate.
- Detection performance depends on image quality and environmental conditions.
- The model currently uses CPU-based ONNX inference.
- Some road damage classes may be harder to detect than others.
- AI predictions require human review before final report submission.

## 12. Future Scope

Potential future improvements include:

- Improving model accuracy with additional training data.
- Increasing detection performance for difficult road damage classes.
- Adding geographical visualization of reported issues.
- Adding advanced report analytics.
- Improving AI inference speed.
- Expanding civic issue categories.
- Adding notification and resolution tracking features.

## 13. Project Team

Developed as an academic project by a team of four first-year B.Tech students specializing in Artificial Intelligence and Machine Learning.

**Institution:** MIT Academy of Engineering, Alandi

**Project:** CivicPulse AI — Intelligent Civic Problem Detection and Resolution Platform

---

## 14. License

This project was developed for academic and educational purposes. Add an appropriate open-source license before permitting external reuse or distribution.
