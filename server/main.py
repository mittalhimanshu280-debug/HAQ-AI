
import re
from datetime import datetime
from zoneinfo import ZoneInfo

from flask import Flask, request, jsonify
from ddgs import DDGS
from ai_engine import ask_ai, analyze_file_ai


app = Flask(__name__)
app.config["MAX_CONTENT_LENGTH"] = 12 * 1024 * 1024

INDIA_TZ = ZoneInfo("Asia/Kolkata")

EN_STOP = {
    "the", "and", "for", "with", "from", "latest", "news",
    "today", "current", "recent", "about", "what", "when",
    "where", "how", "india", "2026", "2025", "tell", "me"
}

HI_STOP = {
    "में", "का", "की", "के", "और", "है", "हैं", "को",
    "से", "पर", "क्या", "कैसे", "कब", "बताओ", "बताएं",
    "आज", "ताजा", "नवीनतम", "संबंधित", "जुड़ी", "जुड़े"
}

AI_TERMS = [
    "artificial intelligence",
    "machine learning",
    "generative ai",
    "agentic ai",
    "deep learning",
    "large language model",
    "chatgpt",
    "openai",
    "google gemini",
    " ai ",
    "एआई",
    "कृत्रिम बुद्धिमत्ता",
    "मशीन लर्निंग"
]


def today_india():
    return datetime.now(INDIA_TZ).date()


def clean_text(value):
    return re.sub(r"\s+", " ", str(value or "")).strip()


def parse_publication_date(value):
    value = clean_text(value)

    if not value:
        return None

    try:
        return datetime.fromisoformat(
            value.replace("Z", "+00:00")
        ).date()
    except (ValueError, TypeError):
        pass

    formats = [
        "%Y-%m-%d", "%Y/%m/%d", "%d-%m-%Y",
        "%d/%m/%Y", "%b %d, %Y", "%B %d, %Y",
        "%d %b %Y", "%d %B %Y"
    ]

    for fmt in formats:
        try:
            return datetime.strptime(value, fmt).date()
        except ValueError:
            continue

    return None


def is_ai_query(query):
    q = query.lower()

    return (
        "ai" in re.findall(r"[a-z]+", q)
        or any(term in q for term in AI_TERMS)
    )


def is_news_query(query):
    q = query.lower()

    terms = [
        "news", "latest", "today", "recent", "current",
        "breaking", "updates", "समाचार", "ताजा",
        "आज", "नई खबर", "नवीनतम", "घोषणा"
    ]

    return any(term in q for term in terms)


def query_variants(query):
    variants = [query]

    q = query.lower()

    # Better English search phrase for Indian AI government news.
    india_words = ["india", "भारत", "भारतीय"]
    government_words = [
        "government", "सरकार", "सरकारी", "मंत्रालय",
        "घोषणा", "नीति", "योजना"
    ]

    if (
        is_ai_query(query)
        and any(word in q for word in india_words)
        and any(word in q for word in government_words)
    ):
        variants.append(
            "India artificial intelligence AI government "
            "latest announcements policies 2026"
        )

    # Remove duplicates while preserving order.
    return list(dict.fromkeys(variants))


def relevant_score(query, title, snippet):
    title = title.lower()
    body = snippet.lower()
    combined = " " + title + " " + body + " "

    query_words = re.findall(r"[^\W_]+", query.lower())

    keywords = {
        word for word in query_words
        if len(word) >= 2
        and word not in EN_STOP
        and word not in HI_STOP
    }

    score = 0
    matched = 0

    for word in keywords:
        if word in title:
            score += 4
            matched += 1
        elif word in body:
            score += 1
            matched += 1

    if is_ai_query(query):
        if any(term in combined for term in AI_TERMS):
            score += 5
        else:
            return 0

    return score


def search_web(query):
    collected = []
    seen_urls = set()

    variants = query_variants(query)

    for search_query in variants:

        # Dedicated news search.
        if is_news_query(query):
            try:
                with DDGS(timeout=7) as ddgs:
                    results = list(
                        ddgs.news(
                            search_query,
                            region="in-en",
                            safesearch="moderate",
                            timelimit="m",
                            max_results=6
                        )
                    )

                for item in results:
                    item = dict(item)
                    item["_search_type"] = "news"
                    collected.append(item)

            except Exception:
                app.logger.exception("News search failed")

        # Try independent text search backends.
        # Do not stop after the first backend returns results.
        for backend in ("bing", "duckduckgo"):
            try:
                with DDGS(timeout=7) as ddgs:
                    results = list(
                        ddgs.text(
                            search_query,
                            region="in-en",
                            safesearch="moderate",
                            max_results=6,
                            backend=backend
                        )
                    )

                for item in results:
                    item = dict(item)
                    item["_search_type"] = backend
                    collected.append(item)

            except Exception:
                app.logger.exception(
                    "Search backend %s failed", backend
                )

    ranked = []
    today = today_india()

    for item in collected:
        title = clean_text(item.get("title"))

        url = clean_text(
            item.get("href") or item.get("url")
        )

        snippet = clean_text(
            item.get("body")
            or item.get("excerpt")
            or item.get("description")
        )

        if not title or not url.startswith(("https://", "http://")):
            continue

        if url in seen_urls:
            continue

        seen_urls.add(url)

        score = relevant_score(query, title, snippet)

        # Reject unrelated results for AI-specific searches.
        if is_ai_query(query) and score == 0:
            continue

        # Reject obvious mismatches for short Latin queries.
        query_words = re.findall(r"[a-zA-Z]{4,}", query.lower())

        if (
            len(query_words) == 1
            and query_words[0] not in EN_STOP
            and query_words[0] not in (title + " " + snippet).lower()
        ):
            continue

        raw_date = clean_text(
            item.get("date")
            or item.get("published")
            or item.get("published_date")
        )

        published_date = parse_publication_date(raw_date)

        if published_date is None:
            date_status = "Date not available"
            date_value = ""
        elif published_date > today:
            date_status = "Future date - not verified"
            date_value = published_date.isoformat()
        else:
            date_status = "Publication date reported by search provider"
            date_value = published_date.isoformat()

        ranked.append({
            "title": title[:300],
            "url": url[:1000],
            "snippet": snippet[:1000],
            "score": score,
            "date": date_value,
            "date_status": date_status,
            "future_date": bool(
                published_date and published_date > today
            )
        })

    ranked.sort(
        key=lambda item: (
            item["future_date"],
            -item["score"]
        )
    )

    return ranked[:8]


@app.get("/")
def home():
    return jsonify({
        "status": "HAQ AI server running",
        "platform": "HAQ AI",
        "version": "4.4"
    })


@app.get("/health")
def health():
    return jsonify({
        "status": "healthy",
        "version": "4.4"
    })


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
        ranked_results = search_web(query)

        if not ranked_results:
            return jsonify({
                "error": (
                    "No relevant search results were found. "
                    "Please try a more specific query."
                ),
                "sources": [],
                "query": query
            }), 404

        sources = []

        for item in ranked_results:
            sources.append({
                "title": item["title"],
                "url": item["url"],
                "snippet": item["snippet"],
                "date": item["date"],
                "date_status": item["date_status"]
            })

        usable_results = [
            item for item in ranked_results
            if not item["future_date"]
        ]

        search_context = ""

        for index, source in enumerate(usable_results, start=1):
            search_context += (
                "\nSource " + str(index) + ":\n"
                "Title: " + source["title"] + "\n"
                "URL: " + source["url"] + "\n"
                "Publication date: "
                + (source["date"] or "Not available") + "\n"
                "Date status: " + source["date_status"] + "\n"
                "Information: " + source["snippet"] + "\n"
            )

        if not usable_results:
            search_context = (
                "No usable search results with non-future dates "
                "were available. Do not present news claims as confirmed."
            )

        today = today_india().isoformat()

        prompt = (
            "You are HAQ AI, a careful live web research assistant. "
            "Current date in India: " + today + ". "
            "Answer in " + language + ".\n\n"

            "STRICT RULES:\n"
            "1. Use only supplied search results as evidence.\n"
            "2. Never invent facts, dates, names or statistics.\n"
            "3. Never present future-dated articles as published.\n"
            "4. If a date is missing, say unavailable.\n"
            "5. Distinguish single-source claims from multiple-source support.\n"
            "6. Do not call a claim verified unless the evidence supports it.\n"
            "7. Search snippets may be incomplete; say so when relevant.\n"
            "8. Do not describe old information as the latest news.\n"
            "9. If evidence is insufficient, say so honestly.\n\n"

            "ANSWER FORMAT:\n"
            "Start with a short summary.\n"
            "Mention available publication dates.\n"
            "Explain source support and limitations.\n"
            "Source links are displayed separately.\n\n"

            "User question: " + query +
            "\nSearch results:\n" + search_context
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
        return jsonify({
            "error": "Please select an image or PDF file"
        }), 400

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
        return jsonify({
            "error": "The selected file is empty"
        }), 400

    if len(file_bytes) > 10 * 1024 * 1024:
        return jsonify({
            "error": "File is too large. Please select a file under 10 MB."
        }), 413

    language = str(
        request.form.get("language", "Hindi")
    ).strip()

    task = str(
        request.form.get("task", "analyze")
    ).strip().lower()

    question = str(
        request.form.get("question", "")
    ).strip()

    if task == "scan":
        instruction = (
            "Act as a careful document scanner and data extractor. "
            "Read the uploaded bill, invoice, receipt or document. "
            "Extract company name, date, bill number, customer details, "
            "item names, quantities, prices, subtotal, tax, discount "
            "and final total. If a field is missing or unreadable, "
            "write 'Not visible'. Do not guess or invent any value."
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
        answer = analyze_file_ai(
            prompt,
            file_bytes,
            mime_type
        )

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
