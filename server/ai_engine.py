
import os
import time
import base64
import logging
import requests

logger = logging.getLogger(__name__)

# Primary model first, backup model second
MODELS = [
    "gemini-3.8-flash",
    "gemini-3.5-flash-lite"
]

CONNECT_TIMEOUT = 8
READ_TIMEOUT = 30


def generate_with_gemini(parts):
    api_key = os.environ.get("GEMINI_API_KEY")

    if not api_key:
        raise Exception("GEMINI_API_KEY is missing in server settings")

    last_error = "No response from Gemini"

    for model in MODELS:
        url = (
            "https://generativelanguage.googleapis.com/v1beta/models/"
            + model
            + ":generateContent"
        )

        try:
            response = requests.post(
                url,
                headers={
                    "Content-Type": "application/json",
                    "x-goog-api-key": api_key
                },
                json={
                    "contents": [
                        {
                            "role": "user",
                            "parts": parts
                        }
                    ],
                    "generationConfig": {
                        "maxOutputTokens": 4096
                    }
                },
                timeout=(CONNECT_TIMEOUT, READ_TIMEOUT)
            )

            if not response.ok:
                last_error = (
                    "Gemini model "
                    + model
                    + " returned HTTP "
                    + str(response.status_code)
                    + ": "
                    + response.text[:800]
                )

                logger.error(last_error)

                # Try backup model for server or capacity errors
                if response.status_code in (429, 500, 502, 503, 504):
                    continue

                # Do not retry invalid request or authentication errors
                if response.status_code in (400, 401, 403):
                    raise Exception(last_error)

                continue

            result = response.json()
            candidates = result.get("candidates", [])

            if not candidates:
                last_error = (
                    "Gemini returned no candidates: "
                    + str(result)[:800]
                )
                logger.error(last_error)
                continue

            content = candidates[0].get("content", {})
            response_parts = content.get("parts", [])

            answer = "".join(
                part.get("text", "")
                for part in response_parts
            ).strip()

            if answer:
                logger.info("Gemini success using %s", model)
                return answer

            last_error = "Gemini returned an empty answer"
            logger.error(last_error)

        except requests.Timeout as error:
            last_error = (
                "Gemini timeout on "
                + model
                + ": "
                + str(error)
            )
            logger.warning(last_error)
            continue

        except requests.RequestException as error:
            last_error = (
                "Gemini network error on "
                + model
                + ": "
                + str(error)
            )
            logger.exception(last_error)
            continue

        except Exception as error:
            last_error = str(error)
            logger.exception("Gemini processing failed")
            continue

    raise Exception(
        "All Gemini models failed. Last error: " + last_error
    )


def ask_ai(prompt):
    return generate_with_gemini([
        {"text": prompt}
    ])


def analyze_file_ai(prompt, file_bytes, mime_type):
    encoded_file = base64.b64encode(file_bytes).decode("utf-8")

    parts = [
        {"text": prompt},
        {
            "inline_data": {
                "mime_type": mime_type,
                "data": encoded_file
            }
        }
    ]

    return generate_with_gemini(parts)
