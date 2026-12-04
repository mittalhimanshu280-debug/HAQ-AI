import os

def get_gemini_models():
    """Return configured Gemini models in priority order."""
    raw = os.getenv(
        "GEMINI_MODELS",
        "gemini-3.8-flash,gemini-3.5-flash-lite"
    )
    models = [item.strip() for item in raw.split(",") if item.strip()]
    return models or ["gemini-3.8-flash"]
