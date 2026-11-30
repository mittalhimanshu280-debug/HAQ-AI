
import os
import requests
from flask import Flask, request, jsonify

app = Flask(__name__)

GEMINI_API_KEY = os.environ.get("GEMINI_API_KEY")
GEMINI_MODEL = "gemini-2.5-flash"

@app.get("/")
def home():
    return jsonify({"status": "HAQ AI server running"})

@app.post("/ask")
def ask():
    if not GEMINI_API_KEY:
        return jsonify({"error": "AI key is not configured"}), 500

    data = request.get_json(silent=True) or {}
    question = data.get("question", "").strip()
    language = data.get("language", "user's language")

    if not question:
        return jsonify({"error": "Question is required"}), 400

    prompt = (
        "You are HAQ AI, a helpful Indian consumer-rights assistant. "
        "Reply in " + language + ". "
        "Explain consumer rights in simple language. "
        "Do not invent laws, deadlines, or legal guarantees. "
        "If facts are uncertain, say so. "
        "Question: " + question
    )

    url = (
        "https://generativelanguage.googleapis.com/v1beta/models/"
        + GEMINI_MODEL + ":generateContent"
    )

    try:
        response = requests.post(
            url,
            headers={
                "Content-Type": "application/json",
                "x-goog-api-key": GEMINI_API_KEY
            },
            json={"contents": [{"parts": [{"text": prompt}]}]},
            timeout=45
        )
        result = response.json()

        if not response.ok:
            return jsonify({"error": "AI service error"}), 502

        answer = result["candidates"][0]["content"]["parts"][0]["text"]
        return jsonify({"answer": answer})

    except Exception:
        return jsonify({"error": "Could not get an AI response"}), 500
