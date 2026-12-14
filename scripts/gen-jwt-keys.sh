#!/usr/bin/env bash
# Prints a fresh RSA key pair in the format .env expects (PEM body on one line).
set -euo pipefail
priv=$(openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 2>/dev/null)
pub=$(printf '%s\n' "$priv" | openssl pkey -pubout)
body() { grep -v -- '-----' | tr -d '\n'; }
echo "JWT_PRIVATE_KEY=$(printf '%s\n' "$priv" | body)"
echo "JWT_PUBLIC_KEY=$(printf '%s\n' "$pub" | body)"
