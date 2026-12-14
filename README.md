<div align="center">
  <img src="public/logo.jpg" alt="QUIZLY — Role-Based AI Quiz Platform" width="680" />

  <h1>QUIZLY</h1>
  <p>
    <strong>Role-based AI assessment platform for educators and students.</strong><br />
    Turn lecture PDFs, PowerPoint decks, and class notes into timed, editable quizzes with semantic AI grading and class analytics.
  </p>

  <p>
    <img src="https://img.shields.io/badge/React-19-141413?style=flat-square&logo=react" alt="React 19" />
    <img src="https://img.shields.io/badge/TypeScript-Strict-141413?style=flat-square&logo=typescript" alt="TypeScript" />
    <img src="https://img.shields.io/badge/Tailwind_CSS-v4-141413?style=flat-square&logo=tailwindcss" alt="Tailwind CSS v4" />
    <img src="https://img.shields.io/badge/Firebase-Auth_%26_Firestore-141413?style=flat-square&logo=firebase" alt="Firebase" />
    <img src="https://img.shields.io/badge/Google_GenAI-Gemini-141413?style=flat-square&logo=googlegemini" alt="Gemini AI" />
    <img src="https://img.shields.io/badge/PWA-Installable-141413?style=flat-square" alt="PWA" />
  </p>
</div>

---

## Overview

QUIZLY separates the classroom experience into two dedicated, role-isolated workspaces backed by Google Authentication, Cloud Firestore security rules, and Gemini AI:

- **Educator Studio** — Upload `.pdf`, `.ppt`, or `.pptx` lecture files (up to 25 MB) or paste raw notes to generate structured Multiple Choice, True/False, and Short Answer assessments. Edit prompts, regenerate individual questions, preview the live quiz, configure timers/attempt limits, share 6-character join codes, and export CSV analytics.
- **Student Portal** — Join published quizzes instantly via 6-character codes or prefilled invite links (`?code=XXXXXX`), complete distraction-free timed assessments, receive semantic AI grading on short answers, review detailed explanations, and track personal score trends.
- **Guest Demo** — Interactive 4-question sample assessment accessible from the landing page with zero sign-in required.

---

## Key Features

### Educator Studio
- **Multi-format AI Quiz Generation**: Extracts text and speaker notes from `.pptx`, legacy `.ppt`, `.pdf`, or pasted lecture excerpts (`5–30` questions, configurable difficulty and question mix).
- **Full Question Editor**: Reorder questions, switch question types (`mcq`, `true_false`, `short_answer`), edit options/explanations, add manual items, or regenerate any single question with AI.
- **Live Publishing & Sharing**: Generates unique 6-character uppercase join codes and one-tap shareable URLs.
- **Class Analytics & CSV Export**: Visualizes class average `ScoreRing`, score distribution bands, most frequently missed questions, per-student attempt breakdowns, and downloadable CSV reports.

### Student Portal
- **Instant Code Lookup**: Tactile 6-character join code input with auto-lookup and deep-link support.
- **Distraction-Free Quiz Runner**: Drift-free timestamp countdown timer, question navigator modal, randomized question order option, and mobile thumb-zone navigation.
- **AI Semantic Short-Answer Grading**: Evaluates free-text student responses conceptually and returns concise grading feedback alongside question explanations.

### Platform & UX
- **Installable PWA**: Configured with `vite-plugin-pwa`, offline status banner, and iOS/Android Home Screen install guide with QR handoff.
- **Role-Distinct Light & Dark Themes**: Persisted theme preference (`light`, `dark`, `system`) with WCAG-focused contrast and safe-area insets for mobile viewports.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| **Frontend** | React 19, TypeScript, Tailwind CSS v4 (`@tailwindcss/vite`), Motion, Lucide Icons |
| **Build & PWA** | Vite 8, `vite-plugin-pwa` (Workbox), `qrcode.react` |
| **Backend Server** | Node.js, Express 4, `tsx`, Multer, JSZip (`.pptx` parsing) |
| **AI Engine** | `@google/genai` (quiz generation, single-question regeneration, semantic grading) |
| **Auth & Database** | Firebase Authentication (Google Sign-In), Cloud Firestore with strict rules |

---

## Getting Started

### Prerequisites
- **Node.js** (v20+ recommended)
- **Google Gemini API Key** (`GEMINI_API_KEY`)
- **Firebase Project** configured in `firebase-applet-config.json`

### 1. Install dependencies
```bash
npm install --legacy-peer-deps
```

### 2. Configure environment variables
Copy `.env.example` to `.env` (or `.env.local`) and set your key:
```env
GEMINI_API_KEY="your_gemini_api_key"
APP_URL="http://localhost:3000"
```

### 3. Run in development
Starts the Express API server with integrated Vite middleware on `http://localhost:3000`:
```bash
npm run dev
```

### 4. Type-check & production build
```bash
npm run lint
npm run build
```

To run the production build via Express:
```bash
NODE_ENV=production npm start
```

---

## API Endpoints

All AI processing runs server-side in [`server.ts`](server.ts):

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/api/health` | Health check (`{ ok: true, service: 'quizly-api' }`) |
| `POST` | `/api/quiz/generate` | Generates a full quiz from uploaded `.pdf`/`.ppt`/`.pptx` or `notesText` |
| `POST` | `/api/quiz/regenerate` | Replaces a single question while avoiding duplicates |
| `POST` | `/api/quiz/grade` | Semantically grades short-answer responses with AI feedback |

---

## Project Structure

```text
├── public/                 # App icons, PWA assets, and official QUIZLY logo
├── src/
│   ├── components/
│   │   ├── auth/           # Role-separated landing, onboarding, and Google Sign-In
│   │   ├── guest/          # Interactive unauthenticated sample quiz demo
│   │   ├── layout/         # Role-adaptive AppShell (top bar / mobile dock)
│   │   ├── settings/       # Profile, theme switcher, PWA install, sign out
│   │   ├── student/        # StudentDashboard, QuizRunner, QuizResults
│   │   ├── teacher/        # TeacherDashboard, QuizGenerator, QuizEditor, QuizAnalytics, QuizShareSheet, QuizPreviewModal
│   │   └── ui/             # Reusable Button, Card, Badge, ModalSheet, ScoreRing, EmptyState, Skeleton
│   ├── contexts/           # AuthContext (Firebase Auth + profile hydration)
│   ├── hooks/              # useTheme, usePWAInstall, useOnlineStatus
│   ├── lib/                # API client, Firebase setup, Firestore service layer
│   └── types/              # Shared TypeScript interfaces
├── firestore.rules         # Role-isolated Firestore security rules
├── firestore.rules.test.ts # Security rules test suite
├── security_spec.md        # Security architecture specification
├── server.ts               # Express + Gemini AI + Vite server
└── vite.config.ts          # Vite + Tailwind v4 + PWA configuration
```

---

## Security

Firestore access is governed by [`firestore.rules`](firestore.rules) with a default-deny baseline, verified email enforcement, strict schema validation, and role isolation between `teacher` and `student` accounts. See [`security_spec.md`](security_spec.md) for details.
