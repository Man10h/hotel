# 🚀 Frontend Agent Instructions

## 🎯 Objective
Build a modern frontend web application that:
- Uses APIs defined in `api.docs`
- Uploads and manages images via Cloudinary
- UI/UX inspired by https://www.booking.com/
- Built with Vite + TailwindCSS
- Dockerized for deployment
- Supports full User + Admin features

---

## 🧠 Tech Stack
- Framework: React (Vite)
- Styling: TailwindCSS
- HTTP Client: Axios
- Routing: React Router
- State Management: Zustand or Context API
- Image Upload: Cloudinary
- Containerization: Docker

---

## 🔐 Environment Variables
CLOUDINARY_API_KEY=829565713471837  
CLOUDINARY_API_SECRET=oHpiWWc8qqRFZUkj-kBtXhsVcJ8  
CLOUDINARY_CLOUD_NAME=djuq2enmy  

⚠️ IMPORTANT:
- Never expose API_SECRET on frontend
- Use unsigned upload or backend proxy

---

## ☁️ Cloudinary Upload

Endpoint:
https://api.cloudinary.com/v1_1/djuq2enmy/image/upload

```js
const uploadImage = async (file) => {
  const formData = new FormData();
  formData.append("file", file);
  formData.append("upload_preset", "unsigned_preset");

  const res = await fetch(
    "https://api.cloudinary.com/v1_1/djuq2enmy/image/upload",
    {
      method: "POST",
      body: formData,
    }
  );

  return await res.json();
};
```

---

## 🔌 API Integration

- Read from `api.docs`
- Create `/src/services/api.js`

```js
import axios from "axios";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

export default api;
```

---

## 🔐 AUTH & ROLE SYSTEM

- Store token in localStorage
- Store user info (role: user/admin)
- Protect routes:
  - User routes
  - Admin routes

---

## 👤 USER FEATURES

### Authentication
- Register account
- Login
- Logout

### Profile
- View profile
- Update profile

### Room Features
- View all rooms
- Filter rooms (price, location, date, capacity...)
- View room detail

### Booking
- Book room
- View booked rooms
- Cancel booking
- Update booking (change date/time)

---

## 🛠️ ADMIN FEATURES

- Add room
- Edit room
- Delete room

---

## 🎨 UI/UX (Booking.com Style)

- Clean UI
- Blue theme
- Search bar with filters
- Card layout rooms
- Responsive
- Sticky header

---

## 📄 PAGES

### Public
- Home
- Search Results
- Room Detail

### Auth
- Login
- Register

### User
- Profile
- My Bookings

### Admin
- Dashboard
- Manage Rooms (CRUD)

---

## 📁 STRUCTURE

```
src/
 ├── components/
 ├── pages/
 │    ├── auth/
 │    ├── user/
 │    ├── admin/
 ├── services/
 ├── hooks/
 ├── store/
 ├── layouts/
 ├── routes/
 └── App.jsx
```

---

## 🧭 ROUTING

- `/` → Home
- `/login`
- `/register`
- `/rooms`
- `/rooms/:id`
- `/profile`
- `/bookings`
- `/admin`
- `/admin/rooms`

---

## ⚡ SETUP

```bash
npm create vite@latest my-app
cd my-app
npm install
npm install axios react-router-dom zustand
npm install -D tailwindcss postcss autoprefixer
npx tailwindcss init -p
```

---

## 🎨 TAILWIND

```js
module.exports = {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: { extend: {} },
  plugins: [],
};
```

```css
@tailwind base;
@tailwind components;
@tailwind utilities;
```

---

## 🐳 DOCKER

### Dockerfile

```Dockerfile
FROM node:18-alpine AS build

WORKDIR /app
COPY package*.json ./
RUN npm install

COPY . .
RUN npm run build

FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
```

---

### .dockerignore

```
node_modules
dist
.git
.gitignore
Dockerfile
```

---

## ▶️ RUN

```bash
docker build -t booking-clone .
docker run -p 3000:80 booking-clone
```

---

## ✅ CHECKLIST

### User
- [ ] Register
- [ ] Login / Logout
- [ ] Profile view/update
- [ ] View rooms
- [ ] Filter rooms
- [ ] Book room
- [ ] View bookings
- [ ] Cancel booking
- [ ] Update booking

### Admin
- [ ] Add room
- [ ] Edit room
- [ ] Delete room

---

## 🚨 NOTES

- Do NOT hardcode API
- Use reusable components
- Handle loading + error states
- Protect routes by role
- Optimize performance

---

## 🎉 END GOAL

A full Booking.com-style app:
- User + Admin system
- Room booking system
- Cloudinary upload
- API integrated
- Docker ready