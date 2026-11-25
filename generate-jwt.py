#!/usr/bin/env python3

import argparse
import base64
import hmac
import json
import os
from pathlib import Path
import time
import uuid


def base64url(data):
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode("ascii")


def main():
    roles = {
        "admin": "ADMIN",
        "koor": "KOORDINATOR_BGN",
        "kepala": "KEPALA_SPPG",
    }
    parser = argparse.ArgumentParser(description="Buat JWT HS256 untuk mengetes SIMBG5 secara lokal.")
    parser.add_argument("role", choices=roles)
    args = parser.parse_args()

    secret = os.environ.get("JWT_SECRET")
    if secret is None:
        dotenv_path = Path(__file__).resolve().with_name(".env")
        if dotenv_path.is_file():
            for line in dotenv_path.read_text(encoding="utf-8").splitlines():
                name, separator, value = line.partition("=")
                if separator and name.strip() == "JWT_SECRET":
                    secret = value.lstrip()

    if not secret or not secret.strip() or len(secret.encode("utf-8")) < 32:
        parser.error("Isi JWT_SECRET di environment atau .env dengan secret UTF-8 minimal 32 byte.")

    account_id = str(uuid.uuid4())
    now = int(time.time())
    claims = {
        "sub": account_id,
        "role": roles[args.role],
        "nama": f"Pengguna Uji {roles[args.role]}",
        "username": f"uji-{args.role}",
        "user_id": account_id,
        "iat": now,
        "exp": now + 3600,
    }
    header = base64url(b'{"alg":"HS256","typ":"JWT"}')
    payload = base64url(json.dumps(claims).encode("utf-8"))
    signing_input = f"{header}.{payload}"
    signature = hmac.digest(secret.encode("utf-8"), signing_input.encode("ascii"), "sha256")
    print(f"{signing_input}.{base64url(signature)}")


if __name__ == "__main__":
    main()
