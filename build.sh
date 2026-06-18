#!/bin/bash
set -e

lein deps
lein uberjar

echo "Build finished."
echo "Server: java -jar target/uberjar/url-shortener-0.1.0-standalone.jar 8080"
echo "Client: java -jar target/uberjar/url-shortener-0.1.0-standalone.jar"
