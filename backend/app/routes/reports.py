
from flask import Blueprint, request, jsonify
from app.extensions import db
from app.models import Report, User
from sqlalchemy.exc import IntegrityError

reports_bp = Blueprint("reports", __name__)


@reports_bp.route("/", methods=["POST"])
def create_report():

    data = request.get_json(silent=True)

    # Check whether request contains a JSON object
    if not isinstance(data, dict):
        return jsonify({
            "status": "error",
            "message": "Request body must contain a JSON object"
        }), 400

    # Check required fields
    required_fields = [
        "user_id",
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

    # Validate user ID
    user_id = data["user_id"]

    if isinstance(user_id, bool) or not isinstance(user_id, int) or user_id <= 0:
        return jsonify({
            "status": "error",
            "message": "user_id must be a positive integer"
        }), 400

    # Validate text fields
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

    # Validate category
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

    # Check whether user exists
    user = db.session.get(User, user_id)

    if user is None:
        return jsonify({
            "status": "error",
            "message": "User does not exist"
        }), 400

    # Create report
    report = Report(
        user_id=user_id,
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
