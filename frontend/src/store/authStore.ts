import { create } from "zustand";
import { persist } from "zustand/middleware";
import { TOKEN_KEY } from "../services/api";
import * as authService from "../services/authService";
import * as userService from "../services/userService";
import type { UserResponse } from "../types/api";

type AuthStatus = "idle" | "loading" | "authenticated" | "unauthenticated";
type AppRole = "USER" | "ADMIN" | null;

interface AuthState {
  token: string | null;
  user: UserResponse | null;
  role: AppRole;
  status: AuthStatus;
  setToken: (token: string | null) => void;
  hydrate: () => Promise<void>;
  login: (email: string, password: string) => Promise<void>;
  register: (payload: authService.RegisterPayload) => Promise<void>;
  logout: () => void;
  refreshProfile: () => Promise<void>;
}

function normalizeRole(user: UserResponse | null, verifyRoles: string[] = []): AppRole {
  if (user?.role === "ADMIN" || verifyRoles.includes("ROLE_ADMIN")) return "ADMIN";
  if (user?.role === "USER" || verifyRoles.includes("ROLE_USER")) return "USER";
  return null;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      token: null,
      user: null,
      role: null,
      status: "idle",
      setToken: (token) => {
        if (token) localStorage.setItem(TOKEN_KEY, token);
        else localStorage.removeItem(TOKEN_KEY);
        set({ token });
      },
      hydrate: async () => {
        const token = get().token || localStorage.getItem(TOKEN_KEY);
        if (!token) {
          set({ status: "unauthenticated" });
          return;
        }
        try {
          set({ status: "loading" });
          localStorage.setItem(TOKEN_KEY, token);
          const claims = await authService.verify(token);
          const profile = await userService.getProfile();
          set({
            token,
            user: profile,
            role: normalizeRole(profile, claims.roles),
            status: "authenticated",
          });
        } catch {
          localStorage.removeItem(TOKEN_KEY);
          set({ token: null, user: null, role: null, status: "unauthenticated" });
        }
      },
      login: async (email, password) => {
        set({ status: "loading" });
        const token = await authService.login({ email, password });
        localStorage.setItem(TOKEN_KEY, token);
        const [claims, profile] = await Promise.all([
          authService.verify(token),
          userService.getProfile(),
        ]);
        set({
          token,
          user: profile,
          role: normalizeRole(profile, claims.roles),
          status: "authenticated",
        });
      },
      register: async (payload) => {
        await authService.register(payload);
      },
      logout: () => {
        localStorage.removeItem(TOKEN_KEY);
        set({ token: null, user: null, role: null, status: "unauthenticated" });
      },
      refreshProfile: async () => {
        const user = await userService.getProfile();
        set(() => ({
          user,
          role: normalizeRole(user),
        }));
      },
    }),
    {
      name: "booking-auth",
      partialize: (state) => ({ token: state.token }),
    }
  )
);
