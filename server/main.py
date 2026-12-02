
from flask import Flask, request, jsonify
from ai_engine import ask_ai

app = Flask(__name__)

@app.get("/")
def home():
    return jsonify({
        "status": "HAQ AI server running",
        "platform": "HAQ AI",
        "version": "2.0"
    })

@app.get("/health")
def health():
    return jsonify({"status": "healthy"})

@app.post("/ask")
def ask():
    data = request.get_json(silent=True) or {}

    question = str(data.get("question", "")).strip()
    language = str(data.get("language", "user's language"))

    if not question:
        return jsonify({"error": "Question is required"}), 400

    prompt = (
        "You are HAQ AI, a helpful multilingual Indian AI assistant. "
        "Reply in " + language + ". "
        "Explain consumer rights in simple language when relevant. "
        "Give accurate and useful answers. "
        "Never invent laws, facts or legal guarantees. "
        "If uncertain, clearly say so. "
        "Question: " + question
    )

    try:
        answer = ask_ai(prompt)
        return jsonify({"answer": answer})
    except Exception:
        app.logger.exception("Chat AI error")
        return jsonify({
            "error": "HAQ AI is temporarily unavailable. Please try again."
        }), 503

@app.post("/complaint")
def complaint():
    data = request.get_json(silent=True) or {}

    problem = str(data.get("problem", "")).strip()
    company = str(data.get("company", "")).strip()
    language = str(data.get("language", "Hindi"))

    if not problem:
        return jsonify({
            "error": "Please describe your problem"
        }), 400

    prompt = (
        "You are HAQ AI, an Indian consumer complaint writing assistant. "
        "Create a professional, polite but firm complaint letter. "
        "Write in " + language + ". "
        "Company name: " + (company or "Concerned Company") + ". "
        "Consumer problem: " + problem + ". "
        "Include a subject, facts, requested resolution, "
        "and placeholders for name, order number, date and contact details. "
        "Never invent facts, laws, evidence or legal deadlines. "
        "Make the letter ready to copy and send."
    )

    try:
        answer = ask_ai(prompt)
        return jsonify({"complaint": answer})
    except Exception:
        app.logger.exception("Complaint AI error")
        return jsonify({
            "error": "Complaint generator is temporarily unavailable."
        }), 503

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000)
