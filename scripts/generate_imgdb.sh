#!/bin/bash

# History in AReality - Image Database Generator
# Requires arcoreimg tool from the ARCore SDK

DB_NAME="louvre_paintings_m1"
OUTPUT_DIR="../app/src/main/assets/ar"
IMAGE_LIST="louvre_images.txt"

mkdir -p "$OUTPUT_DIR"

if ! command -v arcoreimg &> /dev/null; then
    echo "Error: arcoreimg tool not found in PATH."
    echo "Download the ARCore SDK and add the tools directory to your PATH."
    exit 1
fi

# Example image list generation if not present
if [ ! -f "$IMAGE_LIST" ]; then
    echo "Creating sample image list: $IMAGE_LIST"
    echo "mona_lisa_reference|mona_lisa.jpg|0.53" > "$IMAGE_LIST"
    echo "Note: mona_lisa.jpg must exist in the current directory."
fi

echo "Building ARCore image database: $DB_NAME.imgdb"
arcoreimg build-db \
    --input_image_list_path="$IMAGE_LIST" \
    --output_db_path="$OUTPUT_DIR/$DB_NAME.imgdb"

if [ $? -eq 0 ]; then
    echo "Success: $OUTPUT_DIR/$DB_NAME.imgdb created."
else
    echo "Failed to build image database."
fi
