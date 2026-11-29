import os
import sys

BACKEND_DIR = os.path.abspath(
    os.path.join(os.path.dirname(__file__), "..")
)

sys.path.insert(0, BACKEND_DIR)

import getpass
import re

from app import create_app
from app.extensions import db
from app.models import User
from werkzeug.security import generate_password_hash


def main():
    app = create_app()

    with app.app_context():
        print("\n=== CivicPulse AI Admin Setup ===\n")

        name = input("Admin name: ").strip()
        email = input("Admin email: ").strip().lower()

        if not name or len(name) > 100:
            print("Invalid name.")
            return

        if not re.fullmatch(r"[^@\s]+@[^@\s]+\.[^@\s]+", email):
            print("Invalid email.")
            return

        if User.query.filter_by(email=email).first():
            print("An account with this email already exists.")
            return

        password = getpass.getpass("Admin password: ")
        confirm = getpass.getpass("Confirm password: ")

        if len(password) < 12:
            print("Password must be at least 12 characters.")
            return

        if password != confirm:
            print("Passwords do not match.")
            return

        admin = User(
            name=name,
            email=email,
            password_hash=generate_password_hash(password),
            role="admin"
        )

        db.session.add(admin)
        db.session.commit()

        print("\nAdmin account created successfully.")
        print("Email:", email)
        print("Role: admin")


if __name__ == "__main__":
    main()
