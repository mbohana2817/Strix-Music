#!/data/data/com.termux/files/usr/bin/bash
set -e

REPO="https://github.com/mbohana2817/Strix-Music.git"
BACKUP="/sdcard/Download/Strix-Music-Backup"
TEMP="$HOME/strix-old-backup"

echo "=== STRIX MUSIC MIGRATION ==="

pkg install git zip -y

if [ -d "$TEMP" ]; then
  rm -rf "$TEMP"
fi

echo "[1/5] Download project lama..."
git clone --branch main --single-branch "$REPO" "$TEMP"

echo "[2/5] Membuat backup ZIP..."
mkdir -p "$BACKUP"
zip -qr "$BACKUP/Strix-Music-Old-Project.zip" "$TEMP" -x "*/.git/*"

echo "[3/5] Backup riwayat Git..."
git -C "$TEMP" bundle create \
"$BACKUP/Strix-Music-Old-History.bundle" --all

echo "[4/5] Memastikan repository tujuan..."
cd "$(dirname "$0")"
git fetch origin main
OLD_SHA=$(git rev-parse refs/remotes/origin/main)

echo "Backup tersimpan:"
echo "$BACKUP"

echo "[5/5] Mengganti branch main dengan project baru..."
echo "PERHATIAN: isi branch main lama akan diganti."
read -r -p "Ketik GANTI untuk melanjutkan: " CONFIRM

if [ "$CONFIRM" != "GANTI" ]; then
  echo "Dibatalkan. Repository GitHub tidak diubah."
  exit 0
fi

git push \
--force-with-lease="refs/heads/main:$OLD_SHA" \
origin HEAD:refs/heads/main

echo "MIGRASI BERHASIL!"
echo "Backup lama ada di $BACKUP"
