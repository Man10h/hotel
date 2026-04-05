import { useMemo } from "react";
import { useAuthStore } from "../store/authStore";

export function useAuth() {
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const role = useAuthStore((s) => s.role);
  const status = useAuthStore((s) => s.status);
  const login = useAuthStore((s) => s.login);
  const register = useAuthStore((s) => s.register);
  const logout = useAuthStore((s) => s.logout);
  const hydrate = useAuthStore((s) => s.hydrate);
  const refreshProfile = useAuthStore((s) => s.refreshProfile);

  return useMemo(
    () => ({
      token,
      user,
      role,
      status,
      isAuthenticated: Boolean(token && user),
      isAdmin: role === "ADMIN",
      login,
      register,
      logout,
      hydrate,
      refreshProfile,
    }),
    [token, user, role, status, login, register, logout, hydrate, refreshProfile]
  );
}
