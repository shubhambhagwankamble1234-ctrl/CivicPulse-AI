
import os

from flask import Flask, jsonify, send_from_directory

from app.config import Config
from app.extensions import db, enable_sqlite_foreign_keys
from app.models import User, Report
from app.routes.reports import reports_bp
from app.routes.auth import auth_bp


FRONTEND_DIR = os.path.abspath(
    os.path.join(os.path.dirname(__file__), "..", "..", "frontend")
)


def create_app():
    app = Flask(
        __name__,
        static_folder=FRONTEND_DIR,
        static_url_path="/static"
    )

    app.config.from_object(Config)

    os.makedirs(
        os.path.join(app.root_path, "..", "instance"),
        exist_ok=True
    )

    db.init_app(app)

    if app.config["SQLALCHEMY_DATABASE_URI"].startswith("sqlite:"):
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

    @app.get("/")
    def index():
        return send_from_directory(FRONTEND_DIR, "index.html")

    @app.get("/register")
    def register_page():
        return send_from_directory(FRONTEND_DIR, "register.html")

    @app.get("/dashboard")
    def dashboard_page():
        return send_from_directory(FRONTEND_DIR, "dashboard.html")

    @app.get("/new-report")
    def new_report_page():
        return send_from_directory(FRONTEND_DIR, "new-report.html")

    @app.get("/api/v1/health")
    def health_check():
        return jsonify({
            "status": "success",
            "message": "CivicPulse AI API is running",
            "version": "1.0"
        }), 200

    return app
