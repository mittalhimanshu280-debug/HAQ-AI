
import os
import time
import base64
import logging
import requests

from core.model_router import get_gemini_models

logger = logging.getLogger(__name__)

CONNECT_TIMEOUT = int(os.getenv("AI_CONNECT_TIMEOUT", "8"))
READ_TIMEOUT = int(os.getenv("AI_READ_TIMEOUT", "45"))
MAX_OUTPUT_TOKENS = int(os.getenv("AI_MAX_OUTPUT_TOKENS", "4096"))


def generate_with_gemini(parts):
    api_key = os.environ.get("GEMINI_API_KEY")
    if not api_key:
        raise RuntimeError("GEMINI_API_KEY is missing in server settings")

    last_error = "No response from Gemini"
    models = get_gemini_models()

    for model in models:
        url = (
            "https://generativelanguage.googleapis.com/v1beta/models/"
            + model + ":generateContent"
        )

        payload = {
            "contents": [{"role": "user", "parts": parts}],
            "generationConfig": {"maxOutputTokens": MAX_OUTPUT_TOKENS}
        }

        try:
            response = requests.post(
                url,
                headers={
                    "Content-Type": "application/json",
                    "x-goog-api-key": api_key
                },
                json=payload,
                timeout=(CONNECT_TIMEOUT, READ_TIMEOUT)
            )

            if not response.ok:
                last_error = (
                    f"Gemini model {model} returned HTTP "
                    f"{response.status_code}: {response.text[:500]}"
                )
                logger.error(last_error)

                if response.status_code in (401, 403):
                    raise RuntimeError(last_error)

                if response.status_code in (429, 500, 502, 503, 504):
                    time.sleep(0.4)

                continue

            result = response.json()
            candidates = result.get("candidates") or []

            if not candidates:
                last_error = "Gemini returned no candidates"
                logger.warning("%s using %s", last_error, model)
                continue

            content = candidates[0].get("content") or {}
            answer = "".join(
                part.get("text", "")
                for part in content.get("parts", [])
                if isinstance(part, dict)
            ).strip()

            if answer:
                logger.info("Gemini success using model %s", model)
                return answer

            last_error = "Gemini returned an empty answer"

        except requests.Timeout as exc:
            last_error = f"Gemini timeout on {model}: {exc}"
            logger.warning(last_error)

        except requests.RequestException as exc:
            last_error = f"Gemini network error on {model}: {exc}"
            logger.warning(last_error)

        except RuntimeError:
            raise

        except Exception as exc:
            last_error = f"Gemini processing error on {model}: {exc}"
            logger.exception(last_error)

    raise RuntimeError(
        "All configured Gemini models failed. Last error: " + last_error
    )


def ask_ai(prompt):
    return generate_with_gemini([{"text": str(prompt)}])


def analyze_file_ai(prompt, file_bytes, mime_type):
    encoded_file = base64.b64encode(file_bytes).decode("ascii")

    return generate_with_gemini([
        {"text": str(prompt)},
        {"inline_data": {"mime_type": mime_type, "data": encoded_file}}
    ])
