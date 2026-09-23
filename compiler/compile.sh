#!/bin/sh
# Compile execution script for Reverse Overleaf Sandbox
# Enforces safe flags and deterministic output paths.

set -e

TARGET_FILE="${1:-main.tex}"
BASE_NAME="$(basename "$TARGET_FILE" .tex)"
OUTPUT_DIR="output"
LOGS_DIR="logs"

# Ensure output directories exist
mkdir -p "$OUTPUT_DIR" "$LOGS_DIR"

if [ ! -f "$TARGET_FILE" ]; then
    echo "ERROR: Source file '$TARGET_FILE' does not exist." >&2
    exit 1
fi

LOG_FILE="$LOGS_DIR/compile.log"

echo "=== Starting XeLaTeX compilation: $TARGET_FILE ===" > "$LOG_FILE"
date >> "$LOG_FILE"

# Execute XeLaTeX without shell-escape and halting on errors
set +e
xelatex \
    -interaction=nonstopmode \
    -halt-on-error \
    -no-shell-escape \
    -output-directory="$OUTPUT_DIR" \
    "$TARGET_FILE" >> "$LOG_FILE" 2>&1
EXIT_CODE=$?
set -e

if [ $EXIT_CODE -ne 0 ]; then
    echo "=== XeLaTeX compilation failed with exit code $EXIT_CODE ===" >> "$LOG_FILE"
    exit $EXIT_CODE
fi

if [ ! -f "$OUTPUT_DIR/$BASE_NAME.pdf" ]; then
    echo "=== XeLaTeX reported 0 exit code but output PDF was not found ===" >> "$LOG_FILE"
    exit 2
fi

echo "=== XeLaTeX compilation successful ===" >> "$LOG_FILE"
exit 0
