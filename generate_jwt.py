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
        "gizi": "AHLI_GIZI",
        "petugas": "PETUGAS_SPPG",
        "operator": "OPERATOR_SEKOLAH",
    }
    demo_accounts = {
        "admin": {"sub": "USR0901", "username": "admin", "nama": "Admin A10 Demo"},
        "koor": {"sub": "USR0902", "username": "koordinator_bgn", "nama": "Koordinator BGN Demo"},
        "kepala": {"sub": "USR0903", "username": "kepala_sppg", "nama": "Kepala Sppg Demo Lazuardi"},
    }
    parser = argparse.ArgumentParser(description="Buat JWT HS256 untuk mengetes SIMBG5 secara lokal.")
    parser.add_argument("role", choices=roles)
    parser.add_argument("mode", nargs="?", choices=["demo"], help="pakai akun data seed untuk role tersebut")
    args = parser.parse_args()
    if args.mode == "demo" and args.role not in demo_accounts:
        parser.error("Mode demo hanya untuk role admin, koor, dan kepala.")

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

    if args.mode == "demo":
        account = demo_accounts[args.role]
    else:
        account = {
            "sub": str(uuid.uuid4()),
            "username": f"uji-{args.role}",
            "nama": f"Pengguna Uji {roles[args.role]}",
        }

    now = int(time.time())
    claims = {
        "sub": account["sub"],
        "role": roles[args.role],
        "nama": account["nama"],
        "username": account["username"],
        "user_id": account["sub"],
        "iat": now,
        "exp": now + 3600,
    }
    if args.role in ["kepala", "gizi", "petugas"]:
        claims["dapurId"] = "DPR0901" if args.mode == "demo" else "DPR0001"
    header = base64url(b'{"alg":"HS256","typ":"JWT"}')
    payload = base64url(json.dumps(claims).encode("utf-8"))
    signing_input = f"{header}.{payload}"
    signature = hmac.digest(secret.encode("utf-8"), signing_input.encode("ascii"), "sha256")
    print(f"{signing_input}.{base64url(signature)}")


if __name__ == "__main__":
    main()
