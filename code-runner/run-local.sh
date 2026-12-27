#!/bin/sh
# Starts the code runner on a developer's machine. Then start the backend with CODE_RUNNER=localhost:5055.
cd "$(dirname "$0")" && exec docker compose up -d --build --remove-orphans
