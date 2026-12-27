#!/bin/sh
set -eu

store="${SIGNING_STORE:-/keys/signing.p12}"
if [ ! -f "$store" ]; then
    umask 077
    keytool -genkeypair -alias tox-auth -keyalg RSA -keysize 2048         -validity 3650 -dname "CN=tox-auth" -storetype PKCS12         -keystore "$store" -storepass:env SIGNING_PASSWORD
fi

exec java -jar /app/app.jar
