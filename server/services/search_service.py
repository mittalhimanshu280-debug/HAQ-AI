
import logging
import re
from datetime import datetime
from zoneinfo import ZoneInfo
from urllib.parse import urlsplit

from ddgs import DDGS

logger = logging.getLogger(__name__)

INDIA_TZ = ZoneInfo("Asia/Kolkata")

OFFICIAL_DOMAINS = (
    "pib.gov.in",
    "meity.gov.in",
    "indiaai.gov.in",
    "digitalindia.gov.in",
    "india.gov.in",
)

AI_TERMS = (
    "artificial intelligence",
    "machine learning",
    "generative ai",
    "agentic ai",
    "deep learning",
    "large language model",
    "chatgpt",
    "openai",
    "google gemini",
    "indiaai",
    "ai mission",
    "एआई",
    "कृत्रिम बुद्धिमत्ता",
    "मशीन लर्निंग",
)

EN_STOP = {
    "the", "and", "for", "with", "from", "latest",
    "news", "today", "current", "recent", "about",
    "what", "when", "where", "how", "india",
    "tell", "me", "in"
}

HI_STOP = {
    "में", "का", "की", "के", "और", "है", "हैं",
    "को", "से", "पर", "क्या", "कैसे", "कब",
    "बताओ", "बताएं", "आज", "ताजा", "नवीनतम",
    "संबंधित", "जुड़ी", "जुड़े"
}


def clean_text(value):
    return re.sub(r"\s+", " ", str(value or "")).strip()


def today_india():
    return datetime.now(INDIA_TZ).date()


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

    formats = (
        "%Y-%m-%d",
        "%Y/%m/%d",
        "%d-%m-%Y",
        "%d/%m/%Y",
        "%b %d, %Y",
        "%B %d, %Y",
        "%d %b %Y",
        "%d %B %Y",
    )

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

    terms = (
        "news", "latest", "today", "recent",
        "current", "breaking", "updates",
        "समाचार", "ताजा", "आज", "नई खबर",
        "नवीनतम", "घोषणा", "खबर", "खबरें"
    )

    return any(term in q for term in terms)


def is_government_query(query):
    q = query.lower()

    terms = (
        "government", "सरकार", "सरकारी",
        "मंत्रालय", "घोषणा", "नीति",
        "योजना", "पॉलिसी", "ministry",
        "policy", "official"
    )

    return any(term in q for term in terms)


def is_official_url(url):
    try:
        host = (
            urlsplit(url).hostname or ""
        ).lower().removeprefix("www.")

        return any(
            host == domain or host.endswith("." + domain)
            for domain in OFFICIAL_DOMAINS
        )

    except Exception:
        return False


def query_variants(query):
    variants = [query]

    if is_ai_query(query) and is_government_query(query):
        variants.append(
            "India artificial intelligence AI government "
            "announcements policies schemes"
        )

    elif is_ai_query(query) and is_news_query(query):
        variants.append(
            "India latest artificial intelligence AI news"
        )

    return list(dict.fromkeys(variants))


def relevant_score(query, title, snippet, url):
    title_lower = title.lower()
    body_lower = snippet.lower()

    combined = " " + title_lower + " " + body_lower + " "

    words = re.findall(r"[^\W_]+", query.lower())

    keywords = {
        word for word in words
        if len(word) >= 2
        and word not in EN_STOP
        and word not in HI_STOP
    }

    score = 0

    for word in keywords:
        if word in title_lower:
            score += 4
        elif word in body_lower:
            score += 1

    if is_ai_query(query):
        if any(term in combined for term in AI_TERMS):
            score += 5
        else:
            return 0

    if is_government_query(query) and is_official_url(url):
        score += 8

    return score


def search_web(query):
    collected = []
    seen_urls = set()

    variants = query_variants(query)

    for search_query in variants:
        try:
            logger.info(
                "Trying automatic search: query_length=%s",
                len(search_query)
            )

            with DDGS(timeout=8) as ddgs:
                items = ddgs.text(
                    search_query,
                    region="in-en",
                    safesearch="moderate",
                    max_results=10,
                    backend="auto"
                )

            if items:
                logger.info(
                    "Automatic search returned %s results",
                    len(items)
                )

                collected.extend(
                    dict(item) for item in items
                )
            else:
                logger.warning(
                    "Automatic search returned zero results"
                )

        except Exception as exc:
            logger.warning(
                "Automatic search failed: %s",
                str(exc)[:300]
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

        if not title:
            continue

        if not url.startswith(("https://", "http://")):
            continue

        if url in seen_urls:
            continue

        seen_urls.add(url)

        score = relevant_score(
            query, title, snippet, url
        )

        if is_ai_query(query) and score == 0:
            continue

        raw_date = (
            item.get("date")
            or item.get("published")
            or item.get("published_date")
        )

        pub_date = parse_publication_date(raw_date)

        future = bool(
            pub_date and pub_date > today
        )

        ranked.append({
            "title": title[:300],
            "url": url[:1000],
            "snippet": snippet[:1000],
            "score": score,
            "date": (
                pub_date.isoformat()
                if pub_date else ""
            ),
            "date_status": (
                "Future date - not verified"
                if future
                else "Publication date reported by search provider"
                if pub_date
                else "Date not available"
            ),
            "future_date": future,
            "official_source": is_official_url(url),
        })

    ranked.sort(
        key=lambda item: (
            item["future_date"],
            (
                not item["official_source"]
                if is_government_query(query)
                else False
            ),
            -item["score"],
        )
    )

    results = ranked[:8]

    logger.info(
        "Search completed: query_length=%s results=%s",
        len(query),
        len(results)
    )

    return results
