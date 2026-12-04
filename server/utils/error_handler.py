from flask import jsonify

def register_error_handlers(app):
    @app.errorhandler(413)
    def too_large(error):
        return jsonify({
            "error": "File is too large. Please select a file under 10 MB."
        }), 413

    @app.errorhandler(404)
    def not_found(error):
        return jsonify({"error": "API endpoint not found."}), 404

    @app.errorhandler(500)
    def internal_error(error):
        app.logger.exception("Unhandled server error")
        return jsonify({
            "error": "HAQ AI is temporarily unavailable. Please try again."
        }), 500
