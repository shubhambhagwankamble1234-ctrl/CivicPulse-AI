from flask import Blueprint, request, jsonify, g
from sqlalchemy.exc import IntegrityError

from app.extensions import db
from app.models import Report
from app.services.auth import token_required


reports_bp = Blueprint("reports", __name__)


@reports_bp.route("/", methods=["POST"])
@token_required
def create_report():

    data = request.get_json(silent=True)

    if not isinstance(data, dict):
        return jsonify({
            "status": "error",
            "message": "Request body must contain a JSON object"
        }), 400

    required_fields = [
        "category",
        "description",
        "location"
    ]

    for field in required_fields:
        if field not in data or data[field] is None:
            return jsonify({
                "status": "error",
                "message": f"{field} is required"
            }), 400

    category = data["category"]
    description = data["description"]
    location = data["location"]

    if not all(isinstance(value, str) for value in [
        category, description, location
    ]):
        return jsonify({
            "status": "error",
            "message": "Category, description and location must be text"
        }), 400

    category = category.strip().lower()
    description = description.strip()
    location = location.strip()

    if not category or not description or not location:
        return jsonify({
            "status": "error",
            "message": "Category, description and location cannot be empty"
        }), 400

    allowed_categories = [
        "pothole",
        "garbage",
        "road_damage"
    ]

    if category not in allowed_categories:
        return jsonify({
            "status": "error",
            "message": "Invalid report category"
        }), 400

    report = Report(
        user_id=g.current_user.id,
        category=category,
        description=description,
        location=location,
        latitude=data.get("latitude"),
        longitude=data.get("longitude")
    )

    db.session.add(report)

    try:
        db.session.commit()

    except IntegrityError:
        db.session.rollback()

        return jsonify({
            "status": "error",
            "message": "Could not save report due to a database constraint"
        }), 400

    return jsonify({
        "status": "success",
        "message": "Report created successfully",
        "report": {
            "id": report.id,
            "category": report.category,
            "status": report.status,
            "priority": report.priority
        }
    }), 201
