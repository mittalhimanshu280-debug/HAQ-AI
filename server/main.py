
import os
import time
import requests
from flask import Flask, request, jsonify

app = Flask(__name__)

GEMINI_API_KEY = os.environ.get("GEMINI_API_KEY")

MODELS = [
    "gemini-3.8-flash",
    "gemini-3.5-flash-lite"
]

def ask_ai(prompt):
    if not GEMINI_API_KEY:
        raise Exception("AI key is not configured")

    for model in MODELS:
        url = (
            "https://generativelanguage.googleapis.com/v1beta/models/"
            + model + ":generateContent"
        )

        for attempt in range(2):
            try:
                response = requests.post(
                    url,
                    headers={
                        "Content-Type": "application/json",
                        "x-goog-api-key": GEMINI_API_KEY
                    },
                    json={
                        "contents": [
                            {"parts": [{"text": prompt}]}
                        ]
                    },
                    timeout=45
                )

                if response.ok:
                    result = response.json()
                    return result["candidates"][0]["content"]["parts"][0]["text"]

                if response.status_code not in [429, 500, 503]:
                    break

                if attempt == 0:
                    time.sleep(3)

            except requests.RequestException:
                if attempt == 0:
                    time.sleep(3)

    raise Exception("AI is temporarily busy. Please try again.")

@app.get("/")
def home():
    return jsonify({"status": "HAQ AI server running"})

@app.post("/ask")
def ask():
    data = request.get_json(silent=True) or {}
    question = data.get("question", "").strip()
    language = data.get("language", "user's language")

    if not question:
        return jsonify({"error": "Question is required"}), 400

    prompt = (
        "You are HAQ AI, a helpful Indian consumer-rights assistant. "
        "Reply in " + language + ". "
        "Explain consumer rights in simple language. "
        "Do not invent laws, deadlines or legal guarantees. "
        "If facts are uncertain, say so. "
        "Question: " + question
    )

    try:
        return jsonify({"answer": ask_ai(prompt)})
    except Exception as error:
        return jsonify({"error": str(error)}), 503

@app.post("/complaint")
def complaint():
    data = request.get_json(silent=True) or {}

    problem = data.get("problem", "").strip()
    company = data.get("company", "").strip()
    language = data.get("language", "Hindi")

    if not problem:
        return jsonify({"error": "Please describe your problem"}), 400

    prompt = (
        "You are HAQ AI, an Indian consumer complaint writing assistant. "
        "Create a professional, polite but firm consumer complaint letter. "
        "Write in " + language + ". "
        "Company name: " + (company or "Concerned Company") + ". "
        "Consumer problem: " + problem + ". "
        "Include a suitable subject, facts, requested resolution, "
        "and placeholders for name, order number, date and contact details. "
        "Never invent facts, laws, evidence or legal deadlines. "
        "Make the letter ready to copy and send."
    )

    try:
        answer = ask_ai(prompt)
        return jsonify({"complaint": answer})
    except Exception as error:
        return jsonify({"error": str(error)}), 503

if __name__ == "__main__":
    app.run()
