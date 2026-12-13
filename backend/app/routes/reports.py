import uuid
import math

from flask import (
    Blueprint, request, jsonify, g, current_app
)

from sqlalchemy.exc import IntegrityError

from app.extensions import db
from app.models import Report
from app.services.auth import token_required, role_required
from app.services.storage import (
    upload_report_image,
    delete_report_image,
    create_signed_image_url
)

from app.services.yolo import detect_image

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
        "image_path": report.image_path,
        "status": report.status,
        "priority": report.priority
    }
def validate_image(file):
    if not file or not file.filename:
        return None, None, None

    file_bytes = file.stream.read(5 * 1024 * 1024 + 1)

    if not file_bytes:
        raise ValueError("Selected image is empty")

    if len(file_bytes) > 5 * 1024 * 1024:
        raise ValueError("Image size must not exceed 5 MB")

    signatures = [
        (
            file_bytes.startswith(b"\xff\xd8\xff"),
            "jpg",
            "image/jpeg"
        ),
        (
            file_bytes.startswith(b"\x89PNG\r\n\x1a\n"),
            "png",
            "image/png"
        ),
        (
            (
                file_bytes.startswith(b"RIFF")
                and file_bytes[8:12] == b"WEBP"
            ),
            "webp",
            "image/webp"
        )
    ]

    for valid, extension, content_type in signatures:
        if valid:
            return file_bytes, extension, content_type

    raise ValueError("Only valid JPG, PNG and WEBP images are allowed")


@reports_bp.route("/", methods=["POST"])
@token_required
def create_report():

    image_file = None

    if request.mimetype == "multipart/form-data":
        data = request.form.to_dict()
        image_file = request.files.get("image")

        for field in ["latitude", "longitude"]:
            value = data.get(field)

            if value == "" or value is None:
                data[field] = None
            else:
                try:
                    data[field] = float(value)
                except (ValueError, TypeError):
                    return jsonify({
                        "status": "error",
                        "message": f"{field} must be numeric"
                    }), 400
    else:
        data = request.get_json(silent=True)

    if not isinstance(data, dict):
        return jsonify({
            "status": "error",
            "message": "Request body must contain a JSON object"
        }), 400

    try:
        image_bytes, image_extension, image_content_type = validate_image(image_file)
    except ValueError as error:
        return jsonify({
            "status": "error",
            "message": str(error)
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
    image_path = None

    if image_bytes:
        image_path = (
            f"reports/{g.current_user.id}/"
            f"{uuid.uuid4().hex}.{image_extension}"
        )

        try:
            upload_report_image(
                image_bytes,
                image_path,
                image_content_type
            )
        except Exception:
            current_app.logger.exception(
                "Could not upload report image"
            )
            return jsonify({
                "status": "error",
                "message": "Image upload failed. Please try again."
            }), 502
    report = Report(
        user_id=g.current_user.id,
        category=category,
        description=description,
        location=location,
        latitude=latitude,
        longitude=longitude,
        image_path=image_path
    )

    db.session.add(report)

    try:
        db.session.commit()
    except IntegrityError:
        db.session.rollback()

        if image_path:
            try:
                delete_report_image(image_path)
            except Exception:
                current_app.logger.exception(
                    "Could not clean up uploaded report image"
                )

        return jsonify({
            "status": "error",
            "message": "Could not save report due to a database constraint"
        }), 400

    return jsonify({
        "status": "success",
        "message": "Report created successfully",
        "report": report_to_dict(report)
    }), 201

@reports_bp.route("/analyze", methods=["POST"])
@token_required
def analyze_report_image():

    image_file = request.files.get("image")

    try:
        image_bytes, _, _ = validate_image(image_file)

    except ValueError as error:
        return jsonify({
            "status": "error",
            "message": str(error)
        }), 400

    if not image_bytes:
        return jsonify({
            "status": "error",
            "message": "Image is required"
        }), 400

    try:
        result = detect_image(image_bytes)

    except ValueError as error:
        return jsonify({
            "status": "error",
            "message": str(error)
        }), 400

    except Exception:
        current_app.logger.exception(
            "YOLO image analysis failed"
        )

        return jsonify({
            "status": "error",
            "message": "AI image analysis failed"
        }), 500

    return jsonify({
        "status": "success",
        "analysis": result
    }), 200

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
@reports_bp.route("/<int:report_id>/image-url", methods=["GET"])
@token_required
def get_report_image_url(report_id):

    report = db.session.get(Report, report_id)

    if report is None or (
        g.current_user.role != "admin"
        and report.user_id != g.current_user.id
    ):
        return jsonify({
            "status": "error",
            "message": "Report not found"
        }), 404

    if not report.image_path:
        return jsonify({
            "status": "error",
            "message": "No image attached to this report"
        }), 404

    try:
        signed_url = create_signed_image_url(report.image_path)

    except Exception:
        current_app.logger.exception(
            "Could not generate signed image URL for report %s",
            report_id
        )
        return jsonify({
            "status": "error",
            "message": "Could not retrieve report image"
        }), 502

    return jsonify({
        "status": "success",
        "image_url": signed_url,
        "expires_in": 3600
    }), 200
@reports_bp.route("/<int:report_id>/status", methods=["PATCH"])
@token_required
@role_required("admin")
def update_report_status(report_id):
    data = request.get_json(silent=True)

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
