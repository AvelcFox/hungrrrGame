# Инструкция по деплою на Cloudflare Pages

Проект настроен для статического экспорта Next.js (`output: "export"`), что идеально подходит для бесплатного хостинга **Cloudflare Pages**.

---

## ⚡ Быстрый деплой через панель Cloudflare

1. Зайдите в [Cloudflare Dashboard](https://dash.cloudflare.com/) → **Workers & Pages** → **Create application** → **Pages** → **Connect to Git**.
2. Выберите ваш репозиторий с проектом.
3. В настройках сборки (**Build settings**) укажите:
   - **Framework preset**: `Next.js (Static Export)` или `None`
   - **Build command**: `cd web && npm run build` (или `npm run build`, если корень проекта в `web`)
   - **Build output directory**: `web/out` (или `out`, если root directory выставлен в `web`)
   - **Node.js Version** (Environment variable): `NODE_VERSION = 20` или выше (например, `20.18.0` / `22`)
4. Нажмите **Save and Deploy**.

Сайт будет опубликован на домене вида `*.pages.dev` с глобальным бесплатным CDN, HTTPS и защитой от DDoS.

---

## 💻 Локальный предпросмотр статической сборки

Чтобы проверить, как сайт работает в статическом виде:
```bash
cd web
npm run build
npm run preview
```
Сайт будет запущен на `http://localhost:3000`.

---

## 🗄️ Хранение данных в статическом режиме
- База данных (турниры, заявки, баны, таймауты) работает автономно прямо в браузере через `localStorage`.
- Доступен моментальный **«Экспорт JSON»** и **«Импорт JSON»** в панели судьи: вы можете выгрузить файл базы данных и перенести на другое устройство или поделиться с коллегами-судьями.
- Начальные данные заполняются автоматически при первом открытии сайта.
