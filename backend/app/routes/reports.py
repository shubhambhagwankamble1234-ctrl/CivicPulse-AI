from flask import Blueprint, request, jsonify, g
from sqlalchemy.exc import IntegrityError

from app.extensions import db
from app.models import Report
from app.services.auth import token_required, role_required


reports_bp = Blueprint("reports", __name__)


def report_to_dict(report):
    return {
        "id": report.id,
        "user_id": report.user_id,
        "category": report.category,
        "description": report.description,
        "location": report.location,
        "latitude": report.latitude,
        "longitude": report.longitude,
        "status": report.status,
        "priority": report.priority
    }



@reports_bp.route("/", methods=["POST"])
@token_required
def create_report():

    data = request.get_json(silent=True)

    if not isinstance(data, dict):
        return jsonify({
            "status": "error",
            "message": "Request body must contain a JSON object"
        }), 400

    required_fields = ["category", "description", "location"]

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

    if category not in ["pothole", "garbage", "road_damage"]:
        return jsonify({
            "status": "error",
            "message": "Invalid report category"
        }), 400

    if not description or len(description) > 1000:
        return jsonify({
            "status": "error",
            "message": "Description must contain 1 to 1000 characters"
        }), 400

    if not location or len(location) > 255:
        return jsonify({
            "status": "error",
            "message": "Location must contain 1 to 255 characters"
        }), 400

    latitude = data.get("latitude")
    longitude = data.get("longitude")

    # Both coordinates must be supplied together.
    if (latitude is None) != (longitude is None):
        return jsonify({
            "status": "error",
            "message": "Latitude and longitude must be provided together"
        }), 400

    if latitude is not None:

        # Booleans are not valid coordinates.
        if (
            isinstance(latitude, bool)
            or isinstance(longitude, bool)
            or not isinstance(latitude, (int, float))
            or not isinstance(longitude, (int, float))
        ):
            return jsonify({
                "status": "error",
                "message": "Coordinates must be numeric"
            }), 400

        try:
            latitude = float(latitude)
            longitude = float(longitude)
        except (ValueError, OverflowError):
            return jsonify({
                "status": "error",
                "message": "Invalid coordinates"
            }), 400

        import math

        if not math.isfinite(latitude) or not math.isfinite(longitude):
            return jsonify({
                "status": "error",
                "message": "Coordinates must be finite numbers"
            }), 400

        if not -90 <= latitude <= 90:
            return jsonify({
                "status": "error",
                "message": "Latitude must be between -90 and 90"
            }), 400

        if not -180 <= longitude <= 180:
            return jsonify({
                "status": "error",
                "message": "Longitude must be between -180 and 180"
            }), 400

    report = Report(
        user_id=g.current_user.id,
        category=category,
        description=description,
        location=location,
        latitude=latitude,
        longitude=longitude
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
        "report": report_to_dict(report)
    }), 201

@reports_bp.route("/", methods=["GET"])
@token_required
def get_reports():

    if g.current_user.role == "admin":
        reports = Report.query.order_by(
            Report.id.desc()
        ).all()
    else:
        reports = Report.query.filter_by(
            user_id=g.current_user.id
        ).order_by(Report.id.desc()).all()

    return jsonify({
        "status": "success",
        "count": len(reports),
        "reports": [
            report_to_dict(report)
            for report in reports
        ]
    }), 200


@reports_bp.route("/<int:report_id>", methods=["GET"])
@token_required
def get_report(report_id):

    report = db.session.get(Report, report_id)

    if report is None:
        return jsonify({
            "status": "error",
            "message": "Report not found"
        }), 404

    if (
        g.current_user.role != "admin"
        and report.user_id != g.current_user.id
    ):
        return jsonify({
            "status": "error",
            "message": "Report not found"
        }), 404

    return jsonify({
        "status": "success",
        "report": report_to_dict(report)
    }), 200
@reports_bp.route("/<int:report_id>/status", methods=["PATCH"])
@token_required
@role_required("admin")
def update_report_status(report_id):
    data = request.get_json(silent=True)

    if not isinstance(data, dict):
        return jsonify({
            "status": "error",
            "message": "Request body must contain a JSON object"
        }), 400

    new_status = data.get("status")

    allowed_statuses = [
        "pending",
        "in_progress",
        "resolved"
    ]

    if not isinstance(new_status, str):
        return jsonify({
            "status": "error",
            "message": "Status must be text"
        }), 400

    new_status = new_status.strip().lower()

    if new_status not in allowed_statuses:
        return jsonify({
            "status": "error",
            "message": "Invalid status"
        }), 400

    report = db.session.get(Report, report_id)

    if report is None:
        return jsonify({
            "status": "error",
            "message": "Report not found"
        }), 404

    report.status = new_status
    db.session.commit()

    return jsonify({
        "status": "success",
        "message": "Report status updated successfully",
        "report": report_to_dict(report)
    }), 200
