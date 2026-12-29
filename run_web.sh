#!/usr/bin/env bash
set -e

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$DIR/web"

if [ ! -d "node_modules" ]; then
  echo "📦 Установка зависимостей..."
  npm install
fi

echo "⚙️ Сборка статической версии для Cloudflare Pages..."
npm run build

echo "🚀 Запуск локального сервера (порт 3000)..."
npx --yes serve -s out -l 3000
