HAQ AI v6.0 BACKEND PACKAGE

IMPORTANT
- This is a new-branch upgrade package. Do not replace the working v4.6 deployment until the v6 branch passes testing.
- Keep GEMINI_API_KEY only in Render Environment Variables. Never put the key in GitHub files.
- Existing Android API routes are retained: /ask, /search, /complaint, /analyze-file, /health.
- This is a modular-monolith foundation, not a claim of global-scale production readiness.
- Search uses DDGS metadata/snippets; it does not fetch and independently verify every full article.
- The model names are retained from the user's current working setup. If Gemini returns model-not-found, configure GEMINI_MODELS in Render with model IDs available to the user's API key.

FOLDER CONTENTS
server/main.py
server/ai_engine.py
server/requirements.txt
server/core/*
server/services/*
server/utils/*
render.yaml (repository root)

DEPLOYMENT CAUTION
The current Render service has root directory 'server'. The render.yaml is at repository root.
Do not change the existing Render service until the new branch is tested. For a separate preview service, create a new Render Web Service from branch 'haq-ai-v6' and set:
- Root Directory: server
- Build Command: pip install -r requirements.txt
- Start Command: gunicorn --workers 1 --threads 2 --timeout 90 main:app
- Environment variable GEMINI_API_KEY: use the existing secret value in Render (do not paste it into chat or GitHub)
- Optional GEMINI_MODELS: gemini-3.8-flash,gemini-3.5-flash-lite

After deploy, test:
GET /
GET /health
POST /ask with JSON {"question":"Namaste","language":"Hindi"}
POST /search with JSON {"query":"Namaste meaning","language":"Hindi"}
File upload and complaint can then be tested in the Android app.

No Procfile or runtime.txt is required for this Render configuration. Python version is declared in render.yaml.
