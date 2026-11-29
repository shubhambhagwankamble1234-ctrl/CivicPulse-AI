
import requests
from getpass import getpass

base = "http://127.0.0.1:5000/api/v1"

email = input("Admin email: ")
password = getpass("Admin password: ")

login = requests.post(
    f"{base}/auth/login",
    json={"email": email, "password": password}
)

print("\nADMIN LOGIN:", login.status_code)

if login.status_code != 200:
    print(login.text)
    raise SystemExit("Login failed")

headers = {
    "Authorization": f"Bearer {login.json()['token']}"
}

me = requests.get(
    f"{base}/auth/me",
    headers=headers
)
print("\nADMIN PROFILE:", me.status_code, me.json())

reports = requests.get(
    f"{base}/reports/",
    headers=headers
)
print("\nALL REPORTS:", reports.status_code, reports.json())

update = requests.patch(
    f"{base}/reports/4/status",
    headers=headers,
    json={"status": "in_progress"}
)

print("\nSTATUS UPDATE:", update.status_code, update.json())
