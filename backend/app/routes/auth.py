import re

from flask import Blueprint, request, jsonify, g
from sqlalchemy.exc import IntegrityError
from werkzeug.security import (
    generate_password_hash,
    check_password_hash
)

from app.extensions import db
from app.models import User
from app.services.auth import generate_auth_token, token_required


auth_bp = Blueprint("auth", __name__)


@auth_bp.route("/register", methods=["POST"])
def register():

    data = request.get_json(silent=True)

    if not isinstance(data, dict):
        return jsonify({
            "status": "error",
            "message": "JSON object is required"
        }), 400

    name = data.get("name")
    email = data.get("email")
    password = data.get("password")

    if not all([name, email, password]):
        return jsonify({
            "status": "error",
            "message": "Name, email and password are required"
        }), 400

    if not all(isinstance(value, str) for value in [
        name, email, password
    ]):
        return jsonify({
            "status": "error",
            "message": "All fields must be text"
        }), 400

    name = name.strip()
    email = email.strip().lower()

    if not name or len(name) > 100:
        return jsonify({
            "status": "error",
            "message": "Name must contain 1 to 100 characters"
        }), 400

    if not re.fullmatch(r"[^@\s]+@[^@\s]+\.[^@\s]+", email):
        return jsonify({
            "status": "error",
            "message": "Enter a valid email address"
        }), 400

    if len(password) < 8:
        return jsonify({
            "status": "error",
            "message": "Password must contain at least 8 characters"
        }), 400

    if User.query.filter_by(email=email).first():
        return jsonify({
            "status": "error",
            "message": "Email is already registered"
        }), 409

    user = User(
        name=name,
        email=email,
        password_hash=generate_password_hash(password),
        role="citizen"
    )

    db.session.add(user)

    try:
        db.session.commit()
    except IntegrityError:
        db.session.rollback()
        return jsonify({
            "status": "error",
            "message": "Could not create account"
        }), 409

    token = generate_auth_token(user.id)

    return jsonify({
        "status": "success",
        "message": "Registration successful",
        "token": token,
        "user": {
            "id": user.id,
            "name": user.name,
            "email": user.email,
            "role": user.role
        }
    }), 201


@auth_bp.route("/login", methods=["POST"])
def login():

    data = request.get_json(silent=True)

    if not isinstance(data, dict):
        return jsonify({
            "status": "error",
            "message": "JSON object is required"
        }), 400

    email = data.get("email")
    password = data.get("password")

    if not isinstance(email, str) or not isinstance(password, str):
        return jsonify({
            "status": "error",
            "message": "Email and password are required"
        }), 400

    user = User.query.filter_by(
        email=email.strip().lower()
    ).first()

    if user is None or not check_password_hash(
        user.password_hash, password
    ):
        return jsonify({
            "status": "error",
            "message": "Invalid email or password"
        }), 401

    token = generate_auth_token(user.id)

    return jsonify({
        "status": "success",
        "message": "Login successful",
        "token": token,
        "user": {
            "id": user.id,
            "name": user.name,
            "email": user.email,
            "role": user.role
        }
    }), 200


@auth_bp.route("/me", methods=["GET"])
@token_required
def get_current_user():

    user = g.current_user

    return jsonify({
        "status": "success",
        "user": {
            "id": user.id,
            "name": user.name,
            "email": user.email,
            "role": user.role
        }
    }), 200