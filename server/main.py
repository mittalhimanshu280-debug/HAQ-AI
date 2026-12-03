
import os
from flask import Flask, request, jsonify
from ddgs import DDGS
from ai_engine import ask_ai, analyze_file_ai

app = Flask(__name__)
app.config["MAX_CONTENT_LENGTH"] = 12 * 1024 * 1024  # 12 MB


@app.get("/")
def home():
    return jsonify({
        "status": "HAQ AI server running",
        "platform": "HAQ AI",
        "version": "4.0"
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
        return jsonify({"answer": ask_ai(prompt)})
    except Exception:
        app.logger.exception("Chat AI error")
        return jsonify({
            "error": "HAQ AI is temporarily unavailable. Please try again."
        }), 503


@app.post("/search")
def live_search():
    data = request.get_json(silent=True) or {}
    query = str(data.get("query", "")).strip()
    language = str(data.get("language", "Hindi")).strip()

    if not query:
        return jsonify({"error": "Search query is required"}), 400

    if len(query) > 500:
        return jsonify({"error": "Search query is too long"}), 400

    try:
        raw_results = []

for backend in ("google", "bing", "brave", "duckduckgo"):
    try:
        with DDGS(timeout=12) as ddgs:
            raw_results = list(
                ddgs.text(
                    query,
                    region="in-en",
                    max_results=5,
                    backend=backend
                )
            )

        if raw_results:
            break

    except Exception as search_error:
        app.logger.warning(
            "Search backend %s failed: %s",
            backend,
            search_error
        )

if not raw_results:
    return jsonify({
        "error": "All search providers are temporarily unavailable."
    }), 503

        sources = []

        for item in raw_results:
            title = str(item.get("title", "")).strip()
            url = str(item.get("href", "")).strip()
            snippet = str(item.get("body", "")).strip()

            if title and url.startswith(("https://", "http://")):
                sources.append({
                    "title": title[:300],
                    "url": url[:1000],
                    "snippet": snippet[:1000]
                })

        if not sources:
            return jsonify({
                "answer": "No web results were found. Please try another search.",
                "sources": []
            })

        search_context = ""

        for index, source in enumerate(sources, start=1):
            search_context += (
                "\nSource " + str(index) + ":\n"
                "Title: " + source["title"] + "\n"
                "URL: " + source["url"] + "\n"
                "Information: " + source["snippet"] + "\n"
            )

        prompt = (
            "You are HAQ AI, an intelligent live web research assistant. "
            "Answer the user's question in " + language + ". "
            "Use the following live web search results as supporting context. "
            "Give a clear, useful and well-organized answer. "
            "Do not invent facts or claim that you verified something "
            "that the search results do not support. "
            "If sources disagree or information is incomplete, mention it. "
            "The source links will be shown separately to the user. "
            "\nUser question: " + query +
            "\nWeb search results:\n" + search_context
        )

        answer = ask_ai(prompt)

        return jsonify({
            "answer": answer,
            "sources": sources,
            "query": query
        })

    except Exception:
        app.logger.exception("Live web search error")
        return jsonify({
            "error": "Live Search is temporarily unavailable. Please try again."
        }), 503


@app.post("/complaint")
def complaint():
    data = request.get_json(silent=True) or {}
    problem = str(data.get("problem", "")).strip()
    company = str(data.get("company", "")).strip()
    language = str(data.get("language", "Hindi"))

    if not problem:
        return jsonify({"error": "Please describe your problem"}), 400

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
        return jsonify({"complaint": ask_ai(prompt)})
    except Exception:
        app.logger.exception("Complaint AI error")
        return jsonify({
            "error": "Complaint generator is temporarily unavailable."
        }), 503


@app.post("/analyze-file")
def analyze_file():
    uploaded_file = request.files.get("file")

    if not uploaded_file or not uploaded_file.filename:
        return jsonify({"error": "Please select an image or PDF file"}), 400

    mime_type = (uploaded_file.mimetype or "").lower()

    allowed_types = {
        "image/jpeg",
        "image/png",
        "image/webp",
        "application/pdf"
    }

    if mime_type not in allowed_types:
        return jsonify({
            "error": "Supported files: JPG, PNG, WEBP and PDF only."
        }), 400

    file_bytes = uploaded_file.read()

    if not file_bytes:
        return jsonify({"error": "The selected file is empty"}), 400

    if len(file_bytes) > 10 * 1024 * 1024:
        return jsonify({
            "error": "File is too large. Please select a file under 10 MB."
        }), 413

    language = str(request.form.get("language", "Hindi")).strip()
    task = str(request.form.get("task", "analyze")).strip().lower()
    question = str(request.form.get("question", "")).strip()

    if task == "scan":
        instruction = (
            "Act as a careful document scanner and data extractor. "
            "Read the uploaded bill, invoice, receipt or document. "
            "Extract the available information in a neat format: "
            "company or shop name, document date, invoice or bill number, "
            "customer details if visible, item names, quantities, prices, "
            "subtotal, tax, discount and final total. "
            "If a field is missing or unreadable, write 'Not visible'. "
            "Do not guess or invent any value."
        )
    elif task == "ask":
        instruction = (
            "Answer the user's question using the uploaded file as context. "
            "If the answer is not present in the file, say so clearly. "
            "Do not invent information. User question: " + question
        )
    elif task == "summarize":
        instruction = (
            "Summarize the uploaded file clearly. Explain its important "
            "points, dates, amounts, names and any action required. "
            "Do not invent missing information."
        )
    else:
        instruction = (
            "Carefully inspect the uploaded image or PDF. Explain what it "
            "contains, identify important details and answer helpfully. "
            "Do not guess unclear information."
        )

    prompt = (
        "You are HAQ AI's image and document understanding assistant. "
        "Reply in " + language + ". "
        + instruction
        + " Be accurate, use simple language and clearly mention uncertainty."
    )

    try:
        answer = analyze_file_ai(prompt, file_bytes, mime_type)
        return jsonify({
            "answer": answer,
            "filename": uploaded_file.filename,
            "file_type": mime_type,
            "task": task
        })
    except Exception:
        app.logger.exception("File analysis error")
        return jsonify({
            "error": "File analysis is temporarily unavailable. Please try again."
        }), 503


@app.errorhandler(413)
def file_too_large(error):
    return jsonify({
        "error": "File is too large. Please select a file under 10 MB."
    }), 413


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000)
