
from flask import Flask, jsonify


def create_app():
    app = Flask(__name__)

    @app.get("/api/v1/health")
    def health_check():
        return jsonify({
            "status": "success",
            "message": "CivicPulse AI API is running",
            "version": "1.0"
        }), 200

    return app
