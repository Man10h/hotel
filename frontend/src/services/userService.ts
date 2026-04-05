import api from "./api";
import type { UserResponse } from "../types/api";

export interface UpdateProfilePayload {
  fullName: string;
  phone: string;
  gender: "MALE" | "FEMALE";
}

export async function getProfile(): Promise<UserResponse> {
  const { data } = await api.get<UserResponse>("/users/profile");
  return data;
}

export async function updateProfile(payload: UpdateProfilePayload): Promise<void> {
  await api.post("/users/profile", payload);
}
