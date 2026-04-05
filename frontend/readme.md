# StayEase Frontend

Frontend Booking-style application built with React + Vite + TypeScript + TailwindCSS.

## Features

- User auth: register, login, logout
- Profile: view and update
- Rooms: list, search/filter, detail
- Booking: create, update, cancel, checkout link
- Admin: dashboard, room CRUD
- Cloudinary image upload (unsigned preset)
- Role-protected routing for USER/ADMIN
- Dockerized production build

## Tech Stack

- React 18 + Vite 5 + TypeScript
- TailwindCSS
- Axios
- React Router DOM
- Zustand

## Setup

1. Install dependencies

```bash
npm install
```

2. Create env file

```bash
cp .env.example .env
```

3. Update `.env` values

```env
VITE_API_BASE_URL=http://localhost:8080
VITE_CLOUDINARY_CLOUD_NAME=djuq2enmy
VITE_CLOUDINARY_UPLOAD_PRESET=unsigned_preset
```

Note: Never expose `CLOUDINARY_API_SECRET` in frontend code.

4. Run development

```bash
npm run dev
```

5. Build production

```bash
npm run build
```

## Docker

Build image:

```bash
docker build -t booking-clone .
```

Run container:

```bash
docker run -p 3000:80 booking-clone
```

## Project Structure

```text
src/
├── components/
├── hooks/
├── layouts/
├── pages/
│   ├── auth/
│   ├── user/
│   └── admin/
├── routes/
├── services/
├── store/
├── styles/
├── types/
└── App.tsx
```
