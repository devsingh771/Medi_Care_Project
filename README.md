# MedCare
# MedCare — Automatic Post-Discharge Care Plan System

MedCare is a full-stack clinical decision-support and patient recovery companion platform. It converts unstructured hospital discharge summaries into structured, personalized post-discharge care plans—supporting both a deterministic **NLP + Clinical Rule Engine** pipeline and **Google Gemini AI** generation—with clinician human-in-the-loop review and a gamified recovery dashboard for patients.

---

## Table of Contents

- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [How to Run Locally](#how-to-run-locally)
- [Demo Credentials](#demo-credentials)
- [API Overview](#api-overview)
- [Running Automated Tests](#running-automated-tests)

---

## Technology Stack

### Backend (`backend/`)
- **Framework:** FastAPI (`0.111.0`), Uvicorn (`0.29.0`)
- **ORM & Database:** SQLAlchemy (`2.0.30`) with SQLite (`backend/medcare.db`)
- **Validation & Config:** Pydantic (`2.7.1`), `python-dotenv` (`1.0.1`)
- **Authentication & Security:** `PyJWT` (`2.8.0`), `passlib[bcrypt]` (`1.7.4`), HTTP Bearer tokens (`HS256`)
- **AI / NLP Pipeline:**
  - Custom regex/keyword clinical entity extraction (`nlp_service.py`)
  - Deterministic clinical rule & conflict-resolution engine (`rule_engine.py`, `knowledge_base.py`)
  - Google Gemini SDK (`google-genai` using `gemini-2.5-flash` in `gemini_service.py`)

### Frontend (`frontend/`)
- **UI Library:** React (`18.2.0`), Vite (`5.0.0`)
- **Routing & State Management:** `react-router-dom` (`7.18.0`), Redux Toolkit (`2.12.0`), `react-redux` (`9.3.0`)
- **Component & Styling Libraries:** Material UI (`@mui/material`, `@mui/icons-material` `9.2.0`), Emotion (`@emotion/react`, `@emotion/styled`), `lucide-react` (`1.24.0`)

### Test Automation & CI (`src/`, `.github/`)
- **E2E & API Testing:** Playwright for Java (`1.60.0`), TestNG (`7.12.0`), Java 17, Maven
- **Data & Reporting:** Gson (`2.14.0`), Jayway JsonPath (`3.0.0`), Allure TestNG (`2.24.0`), GitHub Actions

---

## Architecture

### High-Level System Architecture

```mermaid
flowchart LR
    subgraph Client["Frontend (React + Vite :5173)"]
        Login["Login / Register"]
        DoctorUI["Doctor Portal\n(Dashboard, New Case, Case Detail,\nCare Plan, Review Queue)"]
        PatientUI["Patient Companion\n(Care Plan, Daily Checklist,\nVitals & Gamification)"]
        Redux["Redux Toolkit Store\n(authSlice, dataSlice)"]
        APIClient["API Client\n(frontend/src/api/client.js)"]
        Login --> Redux
        DoctorUI --> Redux
        PatientUI --> Redux
        Redux --> APIClient
    end

    subgraph Backend["Backend (FastAPI :8000)"]
        API["FastAPI Routes (main.py)"]
        Auth["Auth Service\n(auth_service.py)"]
        NLP["NLP Extractor\n(nlp_service.py)"]
        Rules["Rule Engine\n(rule_engine.py)"]
        KB["Knowledge Base\n(knowledge_base.py)"]
        Gen["Template Care Plan Generator\n(care_plan_generator.py)"]
        Gemini["Gemini AI Generator\n(gemini_service.py)"]
        DB[("SQLite DB\nmedcare.db")]

        API --> Auth
        API --> NLP --> Rules
        KB --> NLP
        KB --> Rules
        Rules --> Gen
        API --> Gemini
        API --> DB
        Gen --> DB
        Gemini --> DB
    end

    APIClient -- "HTTP/JSON (CORS)" --> API
    Gemini -- "HTTPS" --> GeminiAPI["Google Gemini API\n(gemini-2.5-flash)"]
```

### Core Workflows

1. **Clinical Care Plan Pipeline**
   - **Ingestion:** A clinician creates or selects a patient and submits a discharge summary (`POST /api/cases`).
   - **Entity Extraction (`nlp_service.py`):** Extracts diseases (e.g., `T2DM`, `HYPERTENSION`, `CKD3`, `POST_MI`, `TYPHOID`, `HEART_FAILURE`), medications, lab values, vitals, and allergies using clinical keyword maps and regex patterns.
   - **Rule Engine (`rule_engine.py` + `knowledge_base.py`):** Evaluates 5 rule categories:
     1. *Additive rules* (merging dietary restrictions/recommendations across comorbidities)
     2. *Conflicting rules* (disease-pair conflict matrix & specialist review flags)
     3. *Allergy override rules* (hard stops & drug-class cross-reactivity checks)
     4. *Age-adjusted rules* (pediatric through geriatric adjustments)
     5. *Lab-triggered rules* (e.g., eGFR, Potassium, Hemoglobin thresholds) + polypharmacy checks
   - **Care Plan Generation (Dual Mode):**
     - **Deterministic Template Mode (`care_plan_generator.py`):** Produces structured diet plans (including Indian renal/cardiac/diabetic/typhoid meal plans), phased exercise protocols, medication schedules, daily schedules, red-flag symptoms, monitoring schedules, recovery timelines, and a clinical doctor's note.
     - **Gemini AI Mode (`gemini_service.py`):** Calls `gemini-2.5-flash` with `GEMINI_API_KEY` to generate the exact same JSON schema when configured, with automatic fallback handling.
   - **Human-in-the-Loop Review:** Cases with critical/high flags enter `review_required` status and appear in the **Review Queue** until a doctor approves them (`PUT /api/cases/{case_id}/approve`).

2. **Patient Companion & Gamification**
   - Authenticated patients view their approved care plan (`/api/patients/{patient_id}/plan`) and track daily medication/meal/exercise tasks, vitals logs, XP, levels, streaks, and badges persisted via `/api/patients/{patient_id}/gamification`.

3. **Persistence & Startup Seeding**
   - On startup (`@app.on_event("startup")` in `backend/main.py`), SQLAlchemy creates all tables (`users`, `patients`, `cases`, `care_plans`, `patient_gamification`) in `backend/medcare.db` and idempotently seeds 3 sample patients (`P001`, `P002`, `P003`), pre-processed cases, care plans, and demo accounts.

4. **Production Single-Origin Mode**
   - If `frontend/dist` exists, `backend/main.py` mounts `/assets` and serves `frontend/dist/index.html` as a fallback SPA route directly from FastAPI on port `8000`.

---

## Project Structure

```text
MediCare_Project/
├── .github/
│   └── workflows/
│       └── playwright.yml          # CI workflow for Playwright Java TestNG suite
├── backend/
│   ├── main.py                     # FastAPI app, REST endpoints, startup seeding, static SPA serving
│   ├── models.py                   # SQLAlchemy ORM models & Pydantic request/response schemas
│   ├── auth_service.py             # JWT creation/verification & bcrypt password helpers
│   ├── knowledge_base.py           # Disease, Drug, Lab, Conflict Matrix, Age & Indian Nutrition KGs
│   ├── nlp_service.py              # Regex & keyword clinical entity extractor
│   ├── rule_engine.py              # 5-type clinical rule evaluation & human-review flag generator
│   ├── care_plan_generator.py      # Deterministic structured care plan builder
│   ├── gemini_service.py           # Google Gemini (gemini-2.5-flash) care plan generator
│   ├── init_db.py                  # Standalone idempotent DB initializer (--reset supported)
│   └── requirements.txt            # Python dependencies
├── frontend/
│   ├── index.html
│   ├── package.json                # React 18, Vite 5, MUI 9, Redux Toolkit scripts & deps
│   ├── vite.config.js
│   └── src/
│       ├── main.jsx                # App entry point, MUI theme & Redux Provider
│       ├── App.jsx                 # Role-based routing (unauthenticated / doctor / patient)
│       ├── Layout.jsx              # Doctor portal navigation shell
│       ├── api/
│       │   └── client.js           # Fetch wrapper using VITE_API_URL
│       ├── redux/
│       │   ├── store.js
│       │   ├── authSlice.js        # Auth state persisted in localStorage
│       │   └── dataSlice.js        # Async thunks for cases, stats, review queue & Gemini status
│       ├── patient/
│       │   └── gamification.js     # XP, levels, streaks & badge logic
│       └── pages/
│           ├── Login.jsx
│           ├── Dashboard.jsx
│           ├── NewCase.jsx
│           ├── CaseDetail.jsx
│           ├── CarePlanView.jsx
│           ├── ReviewQueue.jsx
│           └── PatientDashboardView.jsx
├── src/
│   └── test/
│       ├── java/
│       │   ├── pages/              # Page Object Model classes (LoginPage, DashboardPage, etc.)
│       │   ├── tests/              # E2E, API, data-driven, and network-mocking TestNG suites
│       │   └── utils/              # ConfigReader & DataProviderUtil
│       └── resources/
│           ├── config.properties   # dev / qa / prod base URLs and browser settings
│           ├── mocks/              # Mock JSON responses for network-mocking tests
│           └── testdata/           # Data-driven JSON fixtures
├── pom.xml                         # Maven configuration (Regression, Smoke, Framework profiles)
├── testng.xml                      # Full TestNG suite definition
├── testng_smoke.xml                # Smoke TestNG suite definition
└── README.md
```

---

## How to Run Locally

### Prerequisites
- **Python 3.10+** (tested with Python 3.12)
- **Node.js 18+** & **npm** (tested with Node 20 / npm 10)
- *(Optional)* **Java 17+** and **Maven** if running the Playwright Java test suite

### 1. Start the Backend (`http://localhost:8000`)

Open a terminal in the project root:

```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

> **Note (Windows PowerShell):** If script execution is restricted when activating `.venv`, run `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass` first, or invoke `.\.venv\Scripts\python.exe -m pip install -r requirements.txt` and `.\.venv\Scripts\python.exe -m uvicorn main:app --reload` directly.

*(Optional)* To enable Gemini AI care plan generation, create `backend/.env`:

```env
GEMINI_API_KEY=your_gemini_api_key_here
```

Start the FastAPI server:

```powershell
uvicorn main:app --reload
```

- **API Base URL:** `http://localhost:8000`
- **Interactive API Docs (Swagger):** `http://localhost:8000/docs`
- **Database:** `backend/medcare.db` is created and seeded automatically on first launch. To wipe and re-seed at any time:
  ```powershell
  python init_db.py --reset
  ```

### 2. Start the Frontend (`http://localhost:5173`)

Open a second terminal in the project root:

```powershell
cd frontend
npm install
```

Create `frontend/.env` so the Vite app connects to your local backend instead of the default remote Render URL in `frontend/src/api/client.js`:

```env
VITE_API_URL=http://localhost:8000/api
```

Start the Vite development server:

```powershell
npm run dev
```

- **Frontend URL:** `http://localhost:5173`

### 3. Single-Server Production Build (Optional)

To serve the built frontend directly from FastAPI on port `8000`:

```powershell
cd frontend
npm run build
cd ..\backend
uvicorn main:app --host 0.0.0.0 --port 8000
```

Then open `http://localhost:8000`.

---

## Demo Credentials

Seeded automatically on backend startup (`_seed_users` in `backend/main.py`):

| Role | Username | Password |
| :--- | :--- | :--- |
| **Doctor** | `doctor` | `doctor123` |
| **Patient (Ramesh)** | `ramesh` | `patient123` |
| **Patient (Priya)** | `priya` | `patient123` |
| **Patient (Arjun)** | `arjun` | `patient123` |

---

## API Overview

| Category | Endpoints |
| :--- | :--- |
| **Authentication & Users** | `POST /api/auth/login`, `POST /api/auth/register`, `GET/PUT/DELETE /api/users` |
| **Patients** | `GET /api/patients`, `POST /api/patients`, `GET /api/patients/{patient_id}`, `GET /api/patients/all` |
| **Cases & Pipeline** | `GET/POST /api/cases`, `GET /api/cases/{case_id}`, `POST /api/cases/{case_id}/process`, `POST /api/cases/{case_id}/generate`, `POST /api/cases/{case_id}/generate-gemini` |
| **Review & Approval** | `GET /api/cases/{case_id}/plan`, `PUT /api/cases/{case_id}/approve`, `GET /api/review`, `GET /api/stats` |
| **Patient Companion** | `GET /api/patients/{patient_id}/plan`, `GET/POST /api/patients/{patient_id}/gamification` |
| **Knowledge Base & Config** | `GET /api/kb/diseases`, `GET /api/kb/diseases/{code}`, `GET /api/gemini-status` |

---

## Running Automated Tests

Ensure both the local backend (`:8000`) and frontend (`:5173`) are running (matching `qa` / `dev` in `src/test/resources/config.properties`).

From the project root:

```powershell
# Install Playwright browsers (first time only)
mvn exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install --with-deps"

# Run full Regression suite (default profile)
mvn test

# Run Smoke suite
mvn test -PSmoke

# Run Framework suite with custom browser/environment flags
mvn test -PFramework -Dbrowser=chrome -Denv=qa -Dheadless=true
```
