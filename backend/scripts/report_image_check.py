
import requests
from getpass import getpass

base = "http://127.0.0.1:5000/api/v1"

email = input("Your registered email: ")
password = getpass("Your password: ")
report_id = input("Report ID with an uploaded image: ").strip()

if not report_id.isdigit():
    print("Invalid report ID")
    raise SystemExit

login = requests.post(
    f"{base}/auth/login",
    json={"email": email, "password": password}
)

print("Login status:", login.status_code)

if login.status_code != 200:
    print("Login failed")
    raise SystemExit

token = login.json()["token"]

response = requests.get(
    f"{base}/reports/{report_id}/image-url",
    headers={"Authorization": f"Bearer {token}"}
)

print("Image endpoint status:", response.status_code)

if response.status_code == 200:
    data = response.json()
    print("Image URL generated:", bool(data.get("image_url")))
    print("URL expiry (seconds):", data.get("expires_in"))
else:
    print(response.json())
