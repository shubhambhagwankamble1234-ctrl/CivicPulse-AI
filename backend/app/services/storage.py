
import requests
from urllib.parse import quote
from flask import current_app


def upload_report_image(file_bytes, file_path, content_type):
    """Upload an image to the private Supabase Storage bucket."""

    supabase_url = current_app.config.get("SUPABASE_URL")
    service_key = current_app.config.get("SUPABASE_SERVICE_ROLE_KEY")

    if not supabase_url or not service_key:
        raise RuntimeError("Supabase Storage configuration is missing")

    bucket = "civicpulse-reports"
    safe_bucket = quote(bucket, safe="")
    safe_path = quote(file_path, safe="/")

    url = (
        f"{supabase_url.rstrip('/')}/storage/v1/object/"
        f"{safe_bucket}/{safe_path}"
    )

    headers = {
        "apikey": service_key,
        "Authorization": f"Bearer {service_key}",
        "Content-Type": content_type,
        "x-upsert": "false",
    }

    response = requests.post(
        url,
        headers=headers,
        data=file_bytes,
        timeout=30,
    )

    if response.status_code not in (200, 201):
        current_app.logger.error(
            "Supabase image upload failed: HTTP %s",
            response.status_code,
        )
        raise RuntimeError("Image upload to storage failed")

    return file_path


def delete_report_image(file_path):
    """Delete an uploaded image after a failed database operation."""

    supabase_url = current_app.config.get("SUPABASE_URL")
    service_key = current_app.config.get("SUPABASE_SERVICE_ROLE_KEY")

    if not supabase_url or not service_key:
        raise RuntimeError("Supabase Storage configuration is missing")

    bucket = "civicpulse-reports"
    safe_bucket = quote(bucket, safe="")

    url = (
        f"{supabase_url.rstrip('/')}/storage/v1/object/"
        f"{safe_bucket}"
    )

    headers = {
        "apikey": service_key,
        "Authorization": f"Bearer {service_key}",
        "Content-Type": "application/json",
    }

    response = requests.delete(
        url,
        headers=headers,
        json={"prefixes": [file_path]},
        timeout=30,
    )

    if response.status_code not in (200, 204):
        current_app.logger.error(
            "Supabase image cleanup failed: HTTP %s",
            response.status_code,
        )
        raise RuntimeError("Image cleanup failed")


def create_signed_image_url(file_path):
    """Generate a temporary URL for a private report image."""

    supabase_url = current_app.config.get("SUPABASE_URL")
    service_key = current_app.config.get("SUPABASE_SERVICE_ROLE_KEY")

    if not supabase_url or not service_key:
        raise RuntimeError("Supabase Storage configuration is missing")

    bucket = "civicpulse-reports"
    safe_bucket = quote(bucket, safe="")
    safe_path = quote(file_path, safe="/")

    base_url = supabase_url.rstrip("/")

    url = (
        f"{base_url}/storage/v1/object/sign/"
        f"{safe_bucket}/{safe_path}"
    )

    headers = {
        "apikey": service_key,
        "Authorization": f"Bearer {service_key}",
        "Content-Type": "application/json",
    }

    response = requests.post(
        url,
        headers=headers,
        json={"expiresIn": 3600},
        timeout=30,
    )

    if response.status_code != 200:
        current_app.logger.error(
            "Signed image URL generation failed: HTTP %s",
            response.status_code,
        )
        raise RuntimeError("Could not generate signed image URL")

    signed_path = response.json().get("signedURL")

    if not signed_path:
        raise RuntimeError("Supabase did not return a signed image URL")

    if signed_path.startswith("https://") or signed_path.startswith("http://"):
        return signed_path

    if signed_path.startswith("/storage/v1/"):
        return f"{base_url}{signed_path}"

    if signed_path.startswith("/"):
        return f"{base_url}/storage/v1{signed_path}"

    return f"{base_url}/storage/v1/{signed_path}"
