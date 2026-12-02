import os
import time
import base64
import logging
import requests

logger = logging.getLogger(__name__)

MODELS = [
    "gemini-3.8-flash",
    "gemini-3.5-flash-lite"
]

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

        for attempt in range(2):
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
                        ]
                    },
                    timeout=90
                )

                if not response.ok:
                    last_error = (
                        "Gemini model "
                        + model
                        + " returned HTTP "
                        + str(response.status_code)
                        + ": "
                        + response.text[:1000]
                    )

                    logger.error(last_error)

                    if response.status_code in [429, 500, 503]:
                        if attempt == 0:
                            time.sleep(3)
                            continue

                    break

                result = response.json()
                candidates = result.get("candidates", [])

                if not candidates:
                    last_error = (
                        "Gemini returned no candidates: "
                        + str(result)[:1000]
                    )
                    logger.error(last_error)
                    break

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
                break

            except requests.RequestException as error:
                last_error = "Gemini network error: " + str(error)
                logger.exception("Gemini request failed")

                if attempt == 0:
                    time.sleep(3)

    raise Exception(last_error)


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
