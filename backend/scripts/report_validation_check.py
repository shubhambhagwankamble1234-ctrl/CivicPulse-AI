
import requests
from getpass import getpass

BASE = "http://127.0.0.1:5000/api/v1"

email = input("Test citizen email: ")
password = getpass("Test citizen password: ")

login = requests.post(
    f"{BASE}/auth/login",
    json={
        "email": email,
        "password": password
    }
)

if login.status_code != 200:
    raise SystemExit("Login failed")

headers = {
    "Authorization": f"Bearer {login.json()['token']}"
}


tests = [
    (
        "Valid coordinates",
        {
            "category": "pothole",
            "description": "Validation test",
            "location": "Alandi",
            "latitude": 18.6776,
            "longitude": 73.8987
        },
        201
    ),
    (
        "Latitude out of range",
        {
            "category": "pothole",
            "description": "Invalid latitude",
            "location": "Alandi",
            "latitude": 100,
            "longitude": 73.8987
        },
        400
    ),
    (
        "Longitude out of range",
        {
            "category": "garbage",
            "description": "Invalid longitude",
            "location": "Alandi",
            "latitude": 18.6776,
            "longitude": 200
        },
        400
    ),
    (
        "Only one coordinate",
        {
            "category": "road_damage",
            "description": "Missing longitude",
            "location": "Alandi",
            "latitude": 18.6776
        },
        400
    ),
    (
        "Oversized description",
        {
            "category": "pothole",
            "description": "A" * 1001,
            "location": "Alandi"
        },
        400
    ),
    (
        "Invalid category",
        {
            "category": "water_leakage",
            "description": "Testing category",
            "location": "Alandi"
        },
        400
    )
]

for name, payload, expected in tests:
    response = requests.post(
        f"{BASE}/reports/",
        headers=headers,
        json=payload
    )

    result = "PASS" if response.status_code == expected else "FAIL"

    print(
        f"{result} | {name} | "
        f"Expected: {expected} | Actual: {response.status_code}"
    )

    if result == "FAIL":
        print(response.text)
