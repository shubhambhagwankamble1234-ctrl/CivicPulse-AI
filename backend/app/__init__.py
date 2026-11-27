from flask import Flask, jsonify
from app.config import Config
from app.extensions import db
from app.models import User
import os



def create_app():
    app = Flask(__name__)

    app.config.from_object(Config)

    os.makedirs(
        os.path.join(app.root_path, "..", "instance"),
        exist_ok=True
    )

    db.init_app(app)

    with app.app_context():
        db.create_all()

    @app.get("/api/v1/health")
    def health_check():
        return jsonify({
            "status": "success",
            "message": "CivicPulse AI API is running",
            "version": "1.0"
        }), 200

    return app

