from flask import Flask, jsonify
from app.config import Config
from app.extensions import db, enable_sqlite_foreign_keys
from app.models import User, Report
from app.routes.reports import reports_bp
from app.routes.auth import auth_bp
import os



def create_app():
    app = Flask(__name__)

    app.config.from_object(Config)

    os.makedirs(
        os.path.join(app.root_path, "..", "instance"),
        exist_ok=True
    )

    db.init_app(app)
    enable_sqlite_foreign_keys(app)
    app.register_blueprint(
        reports_bp,
        url_prefix="/api/v1/reports"
    )

    app.register_blueprint(
        auth_bp,
        url_prefix="/api/v1/auth"
    )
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

