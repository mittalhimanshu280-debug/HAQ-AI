
import os
import time
import requests


MODELS = [
    "gemini-3.8-flash",
    "gemini-3.5-flash-lite"
]


def ask_ai(prompt):
    api_key = os.environ.get("GEMINI_API_KEY")

    if not api_key:
        raise Exception("AI key is not configured")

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
                                "parts": [
                                    {"text": prompt}
                                ]
                            }
                        ]
                    },
                    timeout=45
                )

                if response.ok:
                    result = response.json()
                    return result["candidates"][0]["content"]["parts"][0]["text"]

                if response.status_code not in [429, 500, 503]:
                    break

                if attempt == 0:
                    time.sleep(3)

            except requests.RequestException:
                if attempt == 0:
                    time.sleep(3)

    raise Exception("AI is temporarily busy. Please try again.")
