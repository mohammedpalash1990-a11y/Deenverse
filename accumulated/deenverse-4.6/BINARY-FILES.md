# Binary files

APK/PNG files are stored as `.b64` (base64) because the GitHub connector push only accepts UTF-8 text. Decode each with `base64 -d file.b64 > file` (drop the `.b64` suffix). SHA-256 hashes of the originals are in `MANIFEST-sha256.txt`.
