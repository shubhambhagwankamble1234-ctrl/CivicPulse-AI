import requests
from getpass import getpass

base = "http://127.0.0.1:5000/api/v1"

email = input("Your registered email: ")
password = getpass("Your password: ")

login = requests.post(
    f"{base}/auth/login",
    json={"email": email, "password": password}
)

print("Login status:", login.status_code)

if login.status_code != 200:
    print(login.text)
    raise SystemExit

token = login.json()["token"]

response = requests.get(
    f"{base}/reports/",
    headers={"Authorization": f"Bearer {token}"}
)

print("Reports status:", response.status_code)
print(response.json())
