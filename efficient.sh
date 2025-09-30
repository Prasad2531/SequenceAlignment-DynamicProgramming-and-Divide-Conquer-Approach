#!/bin/bash

# ----------------------------------------------------
# Runs the EFFICIENT sequence alignment.
#
# Usage:
#   ./efficient.sh                (Runs all files in the predefined list)
#   ./efficient.sh <input> <output> (Runs for a single specified file)
# ----------------------------------------------------

# --- Compile Java files once at the start ---
echo "Compiling Java files..."
javac *.java
if [ $? -ne 0 ]; then
    echo "Compilation failed!"
    exit 1
fi
echo "--------------------------------------"

# Check the number of command-line arguments
if [ "$#" -eq 2 ]; then
    # --- Single File Mode ---
    INPUT_FILE=$1
    OUTPUT_FILE=$2

    if [ ! -f "$INPUT_FILE" ]; then
        echo "Error: Input file '$INPUT_FILE' not found."
        exit 1
    fi

    echo "Running EFFICIENT alignment for single file: $INPUT_FILE..."
    java Main "efficient" "$INPUT_FILE" "$OUTPUT_FILE"
    if [ $? -ne 0 ]; then
        echo "Java process failed for $INPUT_FILE."
    else
        echo "Efficient alignment finished. Results are in $OUTPUT_FILE"
    fi

else
    # --- Invalid Arguments ---
    echo "Error: Invalid number of arguments."
    echo "Usage: ./efficient.sh  OR  ./efficient.sh <inputFile> <outputFile>"
    exit 1
fi