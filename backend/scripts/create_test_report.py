
import requests
from getpass import getpass

base = "http://127.0.0.1:5000/api/v1"

email = input("Email: ")
password = getpass("Password: ")

login = requests.post(
    f"{base}/auth/login",
    json={"email": email, "password": password}
)

if login.status_code != 200:
    print("Login failed:", login.text)
    raise SystemExit

token = login.json()["token"]

response = requests.post(
    f"{base}/reports/",
    json={
        "category": "pothole",
        "description": "Test report from Alex account",
        "location": "Alandi, Pune"
    },
    headers={"Authorization": f"Bearer {token}"}
)

print("Status:", response.status_code)
print(response.json())
