import logging
import re
import requests
import xml.etree.ElementTree as ET

from datetime import datetime
from email.utils import parsedate_to_datetime
from html import unescape
from urllib.parse import urlencode
from zoneinfo import ZoneInfo

logger = logging.getLogger(__name__)

INDIA_TZ = ZoneInfo("Asia/Kolkata")

RSS_URL = "https://news.google.com/rss/search"

HEADERS = {
    "User-Agent": (
        "Mozilla/5.0 (Linux; Android 10) "
        "AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36"
    )
}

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


def clean_text(value):
    value = unescape(str(value or ""))
    value = re.sub(r"<[^>]+>", " ", value)
    return re.sub(r"\s+", " ", value).strip()


def today_india():
    return datetime.now(INDIA_TZ).date()


def parse_publication_date(value):
    value = clean_text(value)

    if not value:
        return None

    try:
        parsed = parsedate_to_datetime(value)
        return parsed.date()
    except Exception:
        pass

    try:
        return datetime.fromisoformat(
            value.replace("Z", "+00:00")
        ).date()
    except Exception:
        return None


def is_ai_query(query):
    q = query.lower()

    return (
        "ai" in re.findall(r"[a-z]+", q)
        or any(term in q for term in AI_TERMS)
    )


def is_government_query(query):
    q = query.lower()

    terms = (
        "government", "सरकार", "सरकारी",
        "मंत्रालय", "घोषणा", "नीति",
        "योजना", "policy", "official",
        "ministry"
    )

    return any(term in q for term in terms)


def is_official_url(url):
    try:
        from urllib.parse import urlsplit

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
            "India artificial intelligence government "
            "announcements policies schemes"
        )

    elif is_ai_query(query):
        variants.append(
            "India latest artificial intelligence AI news"
        )

    return list(dict.fromkeys(variants))


def search_google_news(query):
    params = {
        "q": query,
        "hl": "en-IN",
        "gl": "IN",
        "ceid": "IN:en",
    }

    url = RSS_URL + "?" + urlencode(params)

    response = requests.get(
        url,
        headers=HEADERS,
        timeout=(8, 15),
    )

    response.raise_for_status()

    root = ET.fromstring(response.content)

    results = []

    for item in root.findall(".//item"):
        title = clean_text(item.findtext("title"))
        link = clean_text(item.findtext("link"))
        description = clean_text(
            item.findtext("description")
        )
        pub_date = clean_text(item.findtext("pubDate"))

        source_element = item.find("source")
        source_name = (
            clean_text(source_element.text)
            if source_element is not None
            else ""
        )

        if not title or not link:
            continue

        results.append({
            "title": title,
            "href": link,
            "body": description,
            "date": pub_date,
            "source": source_name,
        })

    return results


def relevant_score(query, title, snippet, url):
    title_lower = title.lower()
    body_lower = snippet.lower()

    combined = title_lower + " " + body_lower

    words = re.findall(r"[^\W_]+", query.lower())

    stop_words = {
        "the", "and", "for", "with", "from",
        "latest", "news", "today", "current",
        "recent", "about", "what", "when",
        "where", "how", "india", "tell", "me",
        "में", "का", "की", "के", "और",
        "है", "हैं", "को", "से", "पर",
        "क्या", "कैसे", "आज", "ताजा",
        "नवीनतम"
    }

    keywords = {
        word for word in words
        if len(word) >= 2 and word not in stop_words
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

    for search_query in query_variants(query):
        try:
            logger.info(
                "Trying Google News RSS: query_length=%s",
                len(search_query)
            )

            items = search_google_news(search_query)

            logger.info(
                "Google News RSS returned %s results",
                len(items)
            )

            collected.extend(items)

        except requests.RequestException as exc:
            logger.warning(
                "Google News RSS network error: %s",
                str(exc)[:300]
            )

        except Exception as exc:
            logger.warning(
                "Google News RSS failed: %s",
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
            item.get("body") or item.get("description")
        )

        if not title or not url.startswith("https://"):
            continue

        if url in seen_urls:
            continue

        seen_urls.add(url)

        score = relevant_score(
            query, title, snippet, url
        )

        if is_ai_query(query) and score == 0:
            continue

        pub_date = parse_publication_date(
            item.get("date")
        )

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
    
