import api from "./api";
import type { ClaimsResponse, UserResponse } from "../types/api";

export interface LoginPayload {
  email: string;
  password: string;
}

export interface RegisterPayload extends LoginPayload {
  fullName: string;
  phone: string;
  gender: "MALE" | "FEMALE";
}

export async function login(payload: LoginPayload): Promise<string> {
  const { data } = await api.post<string>("/auth/login", payload);
  return data;
}

export async function register(payload: RegisterPayload): Promise<void> {
  await api.post("/auth/register", payload);
}

export async function verify(token: string): Promise<ClaimsResponse> {
  const { data } = await api.post<ClaimsResponse>(
    "/auth/verify",
    undefined,
    {
      headers: {
        Authorization: `Bearer ${token}`,
      },
    }
  );
  return data;
}

export async function checkUser(payload: LoginPayload): Promise<UserResponse> {
  const { data } = await api.post<UserResponse>("/users/check", payload);
  return data;
}
