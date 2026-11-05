#!/usr/bin/env bash
# Jalankan Kasir Toko di Linux/macOS. Build otomatis bila jar belum ada (butuh JDK 17+ dan Maven).
set -e
cd "$(dirname "$0")"
if [ ! -f target/kasir-toko.jar ]; then
  echo "Membangun aplikasi, tunggu sebentar..."
  mvn -q -DskipTests package
fi
exec java -jar target/kasir-toko.jar
