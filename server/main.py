
import re
from flask import Flask, request, jsonify
from ddgs import DDGS
from ai_engine import ask_ai, analyze_file_ai

app = Flask(__name__)
app.config["MAX_CONTENT_LENGTH"] = 12 * 1024 * 1024


@app.get("/")
def home():
    return jsonify({
        "status": "HAQ AI server running",
        "platform": "HAQ AI",
        "version": "4.2"
    })


@app.get("/health")
def health():
    return jsonify({"status": "healthy"})


def clean_text(value):
    return re.sub(r"\s+", " ", str(value or "")).strip()


def is_ai_query(query):
    q = query.lower()
    return any(term in q for term in [
        " ai ", " ai", "ai ", "artificial intelligence",
        "machine learning", "generative ai", "chatgpt",
        "llm", "एआई", "कृत्रिम बुद्धिमत्ता"
    ])


def is_news_query(query):
    q = query.lower()
    return any(term in q for term in [
        "news", "latest", "today", "recent", "current",
        "updates", "breaking", "समाचार", "ताजा", "आज"
    ])


def relevant_score(query, item):
    title = clean_text(item.get("title", "")).lower()
    body = clean_text(item.get("body", "")).lower()
    combined = title + " " + body

    words = re.findall(r"[a-zA-Z]{3,}", query.lower())
    stop_words = {
        "the", "and", "for", "with", "from", "latest",
        "news", "today", "current", "recent", "about",
        "what", "when", "where", "how", "india"
    }

    keywords = set(w for w in words if w not in stop_words)
    score = 0

    for word in keywords:
        if word in title:
            score += 3
        elif word in body:
            score += 1

    if is_ai_query(query):
        ai_terms = [
            "artificial intelligence", "machine learning",
            "generative ai", " ai ", "chatgpt",
            "large language model", "deep learning"
        ]

        if any(term in " " + combined + " " for term in ai_terms):
            score += 5
        else:
            return 0

    if is_news_query(query):
        news_terms = [
            "announced", "launch", "launched", "report",
            "today", "2026", "2025", "latest", "news",
            "policy", "funding", "startup", "update"
        ]

        if any(term in combined for term in news_terms):
            score += 2

    return score


def search_web(query):
    collected = []
    seen_urls = set()

    # For news queries, try the dedicated news search first.
    if is_news_query(query):
        try:
            with DDGS(timeout=15) as ddgs:
                news_results = list(
                    ddgs.news(
                        query,
                        region="in-en",
                        safesearch="moderate",
                        timelimit="m",
                        max_results=8
                    )
                )

            for item in news_results:
                item = dict(item)
                item["body"] = (
                    item.get("body")
                    or item.get("excerpt")
                    or item.get("description")
                    or ""
                )
                item["href"] = (
                    item.get("url")
                    or item.get("href")
                    or ""
                )
                collected.append(item)

        except Exception:
            app.logger.exception("News search failed")

    # Also search the normal web across available providers.
    for backend in ("google", "bing", "brave", "duckduckgo"):
        try:
            with DDGS(timeout=12) as ddgs:
                results = list(
                    ddgs.text(
                        query,
                        region="in-en",
                        max_results=8,
                        backend=backend
                    )
                )

            collected.extend(results)

        except Exception:
            app.logger.exception(
                "Web search provider %s failed", backend
            )

    ranked = []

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

        score = relevant_score(query, {
            "title": title,
            "body": snippet
        })

        # For AI searches, reject results unrelated to AI.
        if is_ai_query(query) and score == 0:
            continue

        ranked.append({
            "title": title[:300],
            "url": url[:1000],
            "snippet": snippet[:1000],
            "score": score,
            "date": clean_text(
                item.get("date") or item.get("published")
            )[:100]
        })

    ranked.sort(key=lambda x: x["score"], reverse=True)

    return ranked[:8]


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
                    "No sufficiently relevant search results found. "
                    "Please try a more specific search query."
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
                "date": item["date"]
            })

        search_context = ""

        for index, source in enumerate(sources, start=1):
            search_context += (
                "\nSource " + str(index) + ":\n"
                "Title: " + source["title"] + "\n"
                "URL: " + source["url"] + "\n"
                "Date: " + (source["date"] or "Not provided") + "\n"
                "Information: " + source["snippet"] + "\n"
            )

        prompt = (
            "You are HAQ AI, an intelligent live web research assistant. "
            "Answer the user's question in " + language + ". "
            "Use the supplied search results as evidence. "
            "Prioritize recent information when the question asks for news "
            "or latest updates. "
            "Explain important facts clearly and mention dates when available. "
            "Compare sources if they disagree. "
            "Never invent facts, dates, statistics or events. "
            "Do not claim that information is verified if it is not. "
            "If the sources are insufficient, clearly say what is missing. "
            "Do not use general background information as recent news. "
            "Source links will be displayed separately. "
            "\nUser question: " + query +
            "\nSearch results:\n" + search_context
        )

        answer = ask_ai(prompt)

        return jsonify({
            "answer": answer,
            "sources": sources,
            "query": query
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
            "Extract company name, date, bill number, customer details, "
            "item names, quantities, prices, subtotal, tax, discount "
            "and final total. "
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
