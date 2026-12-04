def normalize_language(value, default="Hindi"):
    value = str(value or "").strip()
    if not value:
        return default
    return value[:80]
