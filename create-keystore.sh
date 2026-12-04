#!/bin/sh
# Generates a release keystore for Monetra. Keep the file and passwords safe: losing them means you cannot update the app.
keytool -genkeypair -v -keystore monetra-release.jks -alias monetra -keyalg RSA -keysize 4096 -validity 10000
echo "Now copy keystore.properties.sample to keystore.properties and fill in the passwords."
