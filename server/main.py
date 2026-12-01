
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
                    answer = result["candidates"][0]["content"]["parts"][0]["text"]
                    print("SUCCESS MODEL:", model, flush=True)
                    return jsonify({"answer": answer})

                print(
                    "MODEL ERROR:", model,
                    response.status_code,
                    response.text,
                    flush=True
                )

                if response.status_code not in [429, 500, 503]:
                    break

                if attempt == 0:
                    time.sleep(3)

            except requests.RequestException as error:
                print("REQUEST ERROR:", model, repr(error), flush=True)
                if attempt == 0:
                    time.sleep(3)

    return jsonify({
        "error": "AI is temporarily busy. Please try again shortly."
    }), 503


if __name__ == "__main__":
    app.run()
