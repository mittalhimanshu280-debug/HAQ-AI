import json
import logging

from flask import Flask, request, jsonify

from ai_engine import ask_ai, analyze_file_ai
from core.context_manager import build_chat_prompt
from core.tool_orchestrator import choose_task
from services.language_service import normalize_language
from services.search_service import search_web, today_india
from services.file_service import (
    ALLOWED_MIME_TYPES,
    MAX_FILE_BYTES,
    build_file_instruction
)
from utils.security import clean_input, security_headers
from utils.error_handler import register_error_handlers


app = Flask(__name__)
app.config["MAX_CONTENT_LENGTH"] = 12 * 1024 * 1024

logging.basicConfig(level=logging.INFO)

app.after_request(security_headers)
register_error_handlers(app)


def read_request_data():
    """
    Read JSON, form data or URL parameters safely.
    JSON values take priority over form and URL parameters.
    """
    data = {}

    # Read form fields first
    data.update(request.form.to_dict())

    # Read URL parameters
    data.update(request.args.to_dict())

    # Try normal JSON parsing
    json_data = request.get_json(silent=True)

    if isinstance(json_data, dict):
        data.update(json_data)

    # Fallback: try parsing the raw request body
    if not isinstance(json_data, dict):
        try:
            raw_body = request.get_data(
                cache=True,
                as_text=True
            )

            if raw_body.strip():
                parsed = json.loads(raw_body)

                if isinstance(parsed, dict):
                    data.update(parsed)

        except (ValueError, TypeError):
            pass

    return data


@app.get("/")
def home():
    return jsonify({
        "status": "HAQ AI server running",
        "platform": "HAQ AI",
        "version": "6.0.0",
        "architecture": "modular-monolith",
        "api": [
            "/ask",
            "/search",
            "/complaint",
            "/analyze-file",
            "/health"
        ]
    })


@app.get("/health")
def health():
    return jsonify({
        "status": "healthy",
        "version": "6.0.0"
    })


@app.post("/ask")
def ask():
    data = read_request_data()

    question = clean_input(
        data.get("question", ""),
        5000
    )

    language = normalize_language(
        data.get("language"),
        "user's language"
    )

    if not question:
        return jsonify({
            "error": "Question is required"
        }), 400

    try:
        answer = ask_ai(
            build_chat_prompt(question, language)
        )

        return jsonify({
            "answer": answer
        })

    except Exception:
        app.logger.exception("Chat AI error")

        return jsonify({
            "error": "HAQ AI is temporarily unavailable. Please try again."
        }), 503


@app.post("/search")
def live_search():
    data = read_request_data()

    # Accept different common search field names
    raw_query = (
        data.get("query")
        or data.get("question")
        or data.get("search_query")
        or data.get("q")
        or ""
    )

    query = clean_input(raw_query, 500)

    language = normalize_language(
        data.get("language"),
        "Hindi"
    )

    app.logger.info(
        "Search request received: content_type=%s, body_length=%s, fields=%s",
        request.content_type,
        request.content_length,
        list(data.keys())
    )

    if not query:
        return jsonify({
            "error": "Search query is required",
            "hint": "Send JSON with query, question, search_query or q."
        }), 400

    try:
        results = search_web(query)

        if not results:
            return jsonify({
                "error": (
                    "No relevant search results were found. "
                    "Please try a more specific query."
                ),
                "sources": [],
                "query": query
            }), 404

        sources = []

        for item in results:
            sources.append({
                "title": item["title"],
                "url": item["url"],
                "snippet": item["snippet"],
                "date": item["date"],
                "date_status": item["date_status"],
                "official_source": item["official_source"]
            })

        usable = [
            item for item in results
            if not item["future_date"]
        ]

        context = ""

        for index, item in enumerate(usable, start=1):
            context += (
                f"\nSource {index}:\n"
                f"Source type: "
                f"{'Official government domain' if item['official_source'] else 'Other web source'}\n"
                f"Title: {item['title']}\n"
                f"URL: {item['url']}\n"
                f"Publication date: {item['date'] or 'Not available'}\n"
                f"Date status: {item['date_status']}\n"
                f"Information: {item['snippet']}\n"
            )

        if not usable:
            context = (
                "No usable search results with non-future dates "
                "were available."
            )

        today = today_india().isoformat()

        prompt = (
            "You are HAQ AI, a careful live web research assistant. "
            f"Current date in India: {today}. Reply in {language}.\n"
            "Use only supplied search results as evidence. Never invent facts, "
            "dates, names or statistics. Do not present future-dated results as "
            "published. If date is missing, say unavailable. Distinguish claims "
            "supported by one source from those supported by multiple sources. "
            "Do not claim independent verification: only snippets and search "
            "provider metadata are available. If evidence is insufficient, say so. "
            "Start with a short summary, then explain findings, dates and limitations. "
            "\nUser question: " + query + "\nSearch results:\n" + context
        )

        answer = ask_ai(prompt)

        return jsonify({
            "answer": answer,
            "sources": sources,
            "query": query,
            "verification_date": today,
            "verification_note": (
                "Assessment uses search-provider metadata and snippets. "
                "Full independent fact-checking is not performed."
            )
        })

    except Exception:
        app.logger.exception("Live Search error")

        return jsonify({
            "error": "Live Search is temporarily unavailable."
        }), 503


@app.post("/complaint")
def complaint():
    data = read_request_data()

    problem = clean_input(
        data.get("problem", ""),
        5000
    )

    company = clean_input(
        data.get("company", ""),
        200
    )

    language = normalize_language(
        data.get("language"),
        "Hindi"
    )

    if not problem:
        return jsonify({
            "error": "Please describe your problem"
        }), 400

    prompt = (
        "You are HAQ AI, a consumer complaint writing assistant. "
        "Create a professional, polite but firm complaint letter in "
        + language + ". "
        "Company: " + (company or "Concerned Company") + ". "
        "Problem: " + problem + ". "
        "Include subject, facts, requested resolution and placeholders "
        "for name, order number, date and contact details. "
        "Never invent facts, laws, evidence or legal deadlines. "
        "Make it ready to copy."
    )

    try:
        answer = ask_ai(prompt)

        return jsonify({
            "complaint": answer
        })

    except Exception:
        app.logger.exception("Complaint AI error")

        return jsonify({
            "error": "Complaint generator is temporarily unavailable."
        }), 503


@app.post("/analyze-file")
def analyze_file():
    uploaded = request.files.get("file")

    if not uploaded or not uploaded.filename:
        return jsonify({
            "error": "Please select an image or PDF file"
        }), 400

    mime_type = (
        uploaded.mimetype or ""
    ).lower()

    if mime_type not in ALLOWED_MIME_TYPES:
        return jsonify({
            "error": "Supported files: JPG, PNG, WEBP and PDF only."
        }), 400

    file_bytes = uploaded.read(
        MAX_FILE_BYTES + 1
    )

    if not file_bytes:
        return jsonify({
            "error": "The selected file is empty"
        }), 400

    if len(file_bytes) > MAX_FILE_BYTES:
        return jsonify({
            "error": "File is too large. Please select a file under 10 MB."
        }), 413

    language = normalize_language(
        request.form.get("language"),
        "Hindi"
    )

    task = choose_task(
        request.form.get("task")
    )

    question = clean_input(
        request.form.get("question", ""),
        3000
    )

    instruction = build_file_instruction(
        task,
        question
    )

    prompt = (
        "You are HAQ AI's image and document understanding assistant. "
        "Reply in " + language + ". "
        + instruction
        + " Be accurate, use simple language and clearly mention uncertainty."
    )

    try:
        answer = analyze_file_ai(
            prompt,
            file_bytes,
            mime_type
        )

        return jsonify({
            "answer": answer,
            "filename": clean_input(
                uploaded.filename,
                200
            ),
            "file_type": mime_type,
            "task": task
        })

    except Exception:
        app.logger.exception("File analysis error")

        return jsonify({
            "error": (
                "File analysis is temporarily unavailable. "
                "Please try again."
            )
        }), 503


if __name__ == "__main__":
    app.run(
        host="0.0.0.0",
        port=5000
    )
    
