import re
from flask import jsonify

def clean_input(value, limit=5000):
    value = str(value or "").strip()
    value = re.sub(r"[\x00-\x08\x0b\x0c\x0e-\x1f]", "", value)
    return value[:limit]

def validate_json_field(data, key, limit=5000):
    return clean_input(data.get(key, ""), limit)

def security_headers(response):
    response.headers["X-Content-Type-Options"] = "nosniff"
    response.headers["X-Frame-Options"] = "DENY"
    response.headers["Referrer-Policy"] = "no-referrer"
    response.headers["Cache-Control"] = "no-store"
    return response

def bad_request(message, status=400):
    return jsonify({"error": message}), status
