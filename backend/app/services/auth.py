from functools import wraps

from flask import current_app, request, jsonify, g
from itsdangerous import (
    URLSafeTimedSerializer,
    BadSignature,
    SignatureExpired
)

from app.models import User
from app.extensions import db


def generate_auth_token(user_id):
    serializer = URLSafeTimedSerializer(
        current_app.config["SECRET_KEY"]
    )

    return serializer.dumps(
        {"user_id": user_id},
        salt="civicpulse-auth"
    )


def token_required(function):
    @wraps(function)
    def decorated(*args, **kwargs):

        auth_header = request.headers.get("Authorization", "")

        if not auth_header.startswith("Bearer "):
            return jsonify({
                "status": "error",
                "message": "Authentication token is required"
            }), 401

        token = auth_header.split(" ", 1)[1].strip()

        if not token:
            return jsonify({
                "status": "error",
                "message": "Authentication token is required"
            }), 401

        serializer = URLSafeTimedSerializer(
            current_app.config["SECRET_KEY"]
        )

        try:
            payload = serializer.loads(
                token,
                salt="civicpulse-auth",
                max_age=current_app.config["AUTH_TOKEN_MAX_AGE"]
            )

        except SignatureExpired:
            return jsonify({
                "status": "error",
                "message": "Authentication token has expired"
            }), 401

        except BadSignature:
            return jsonify({
                "status": "error",
                "message": "Invalid authentication token"
            }), 401

        user = db.session.get(User, payload.get("user_id"))

        if user is None:
            return jsonify({
                "status": "error",
                "message": "User account not found"
            }), 401

        g.current_user = user

        return function(*args, **kwargs)

    return decorated


def role_required(*allowed_roles):
    def decorator(function):
        @wraps(function)
        def decorated(*args, **kwargs):

            if g.current_user.role not in allowed_roles:
                return jsonify({
                    "status": "error",
                    "message": "You do not have permission to perform this action"
                }), 403

            return function(*args, **kwargs)

        return decorated

    return decorator
