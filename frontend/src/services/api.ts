import axios from "axios";
import type { ApiErrorBody } from "../types/api";

const TOKEN_KEY = "auth_token";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080",
  timeout: 30000,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => {
    const body = response.data as ApiErrorBody | undefined;
    if (body && typeof body.code === "number" && body.code >= 400) {
      return Promise.reject(new Error(body.message || "Request failed"));
    }
    return response;
  },
  (error) => {
    const message =
      error?.response?.data?.message ??
      error?.message ??
      "Network error. Please try again.";
    return Promise.reject(new Error(message));
  }
);

export { TOKEN_KEY };
export default api;
