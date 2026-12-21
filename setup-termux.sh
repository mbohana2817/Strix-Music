#!/data/data/com.termux/files/usr/bin/bash
set -e

REPO_URL="${1:-https://github.com/mbohana2817/Strix-Music.git}"

echo "== Setup Git untuk project =="
if ! command -v git >/dev/null 2>&1; then
  pkg update -y
  pkg install git -y
fi

git config --global init.defaultBranch main
git config --global pull.rebase false

if [ ! -d .git ]; then
  git init
fi

git branch -M main
if git remote get-url origin >/dev/null 2>&1; then
  git remote set-url origin "$REPO_URL"
else
  git remote add origin "$REPO_URL"
fi

git add .
if ! git diff --cached --quiet; then
  git -c user.name="Han" -c user.email="han@users.noreply.github.com" commit -m "Initial project import"
fi

echo
echo "Remote: $(git remote get-url origin)"
echo
echo "Setup lokal selesai."
echo "Login GitHub sekali sebelum push:"
echo "  git push -u origin main"
echo "Gunakan Personal Access Token (PAT) saat Git meminta password; jangan tulis token di file."
echo "Setelah push pertama, jalankan ./update setiap selesai mengedit."
