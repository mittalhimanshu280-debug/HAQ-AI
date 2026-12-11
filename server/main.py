
import json
import logging
from datetime import date

from flask import Flask, request, jsonify

from ai_engine import ask_ai, analyze_file_ai
from core.context_manager import build_chat_prompt
from core.tool_orchestrator import choose_task
from services.language_service import normalize_language
from services.search_service import (
    search_web,
    today_india,
    is_weather_query,
)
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

# Weather results older than this are not used as current evidence.
MAX_WEATHER_AGE_DAYS = 3


def read_request_data():
    """
    Read JSON, form data or URL parameters safely.
    JSON values take priority over form and URL parameters.
    """
    data = {}

    data.update(request.form.to_dict())
    data.update(request.args.to_dict())

    json_data = request.get_json(silent=True)

    if isinstance(json_data, dict):
        data.update(json_data)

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


def get_result_date(item):
    """
    Convert a search result date into a date object.
    Return None when the date is missing or invalid.
    """
    value = str(item.get("date") or "").strip()

    if not value:
        return None

    try:
        return date.fromisoformat(value)
    except (ValueError, TypeError):
        return None


def assess_result_freshness(item, today, weather_query):
    """
    Assess whether a search result is usable for the answer.
    """
    result_date = get_result_date(item)

    if item.get("future_date"):
        return False, "Future date - excluded"

    if weather_query:
        if result_date is None:
            return False, "Weather publication date unavailable - excluded"

        age_days = (today - result_date).days

        if age_days < 0:
            return False, "Future date - excluded"

        if age_days > MAX_WEATHER_AGE_DAYS:
            return False, "Old weather information - excluded"

        return True, "Recent weather result"

    return True, (
        "Publication date available"
        if result_date
        else "Publication date unavailable"
    )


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

        today = today_india()
        today_string = today.isoformat()

        weather_query = is_weather_query(query)

        usable = []
        sources = []

        for item in results:
            is_usable, freshness_status = (
                assess_result_freshness(
                    item,
                    today,
                    weather_query
                )
            )

            sources.append({
                "title": item.get("title", ""),
                "url": item.get("url", ""),
                "snippet": item.get("snippet", ""),
                "date": item.get("date", ""),
                "date_status": item.get("date_status", ""),
                "official_source": item.get(
                    "official_source", False
                ),
                "freshness_status": freshness_status,
                "usable_for_current_answer": is_usable,
            })

            if is_usable:
                usable.append(item)

        context = ""

        for index, item in enumerate(usable, start=1):
            context += (
                f"\nSource {index}:\n"
                f"Source type: "
                f"{'Official government domain' if item.get('official_source') else 'Other web source'}\n"
                f"Title: {item.get('title', '')}\n"
                f"URL: {item.get('url', '')}\n"
                f"Publication date: {item.get('date') or 'Not available'}\n"
                f"Date status: {item.get('date_status', '')}\n"
                f"Information: {item.get('snippet', '')}\n"
            )

        if not usable:
            if weather_query:
                context = (
                    "No recent weather results were found. "
                    "All available weather results were either older "
                    "than the allowed freshness window or had no "
                    "verifiable publication date. "
                    "Do not use these old results as current weather "
                    "information. Clearly tell the user that current "
                    "weather information could not be confirmed."
                )
            else:
                context = (
                    "No usable search results were available. "
                    "Clearly tell the user that the available evidence "
                    "is insufficient."
                )

        prompt = (
            "You are HAQ AI, a careful live web research assistant. "
            f"Current date in India: {today_string}. "
            f"Reply in {language}.\n"
            "Use only the supplied search results as evidence. "
            "Never invent facts, dates, names or statistics. "
            "Do not present future-dated results as published. "
            "If a publication date is missing, say it is unavailable. "
            "Distinguish claims supported by one source from claims "
            "supported by multiple sources. "
            "Do not claim independent verification when only snippets "
            "and search-provider metadata are available. "
            "If evidence is insufficient, clearly say so. "
            "Do not turn old information into current information. "
            "For weather questions, if no recent usable weather results "
            "are supplied, do not provide a current temperature, forecast, "
            "rainfall, fog alert or warning from memory. "
            "Clearly state that current weather information could not "
            "be confirmed from the available search results. "
            "Start with a short summary, then explain findings, dates "
            "and limitations.\n"
            "User question: " + query +
            "\nSearch results:\n" + context
        )

        answer = ask_ai(prompt)

        return jsonify({
            "answer": answer,
            "sources": sources,
            "query": query,
            "verification_date": today_string,
            "verification_note": (
                "Assessment uses search-provider metadata and snippets. "
                "Full independent fact-checking is not performed. "
                "Weather results older than "
                + str(MAX_WEATHER_AGE_DAYS)
                + " days, or without a publication date, are excluded "
                "from current-weather answer context."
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
