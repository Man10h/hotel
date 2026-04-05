import api from "./api";
import type { PageableResponse, RoomResponse, RoomSearchQuery } from "../types/api";

export interface CreateRoomPayload {
  roomNumber: string;
  pricePerNight: number;
  floor: number;
  description: string;
  roomType: string;
  url: string[];
}

export interface UpdateRoomPayload {
  roomNumber: string;
  pricePerNight: number;
  floor: number;
  description: string;
  roomType: string;
}

export async function getRooms(page = 0, size = 10): Promise<PageableResponse<RoomResponse>> {
  const { data } = await api.get<PageableResponse<RoomResponse>>("/rooms", {
    params: { page, size },
  });
  return data;
}

export async function getRoomById(id: number): Promise<RoomResponse> {
  const { data } = await api.get<RoomResponse>(`/rooms/${id}`);
  return data;
}

export async function searchRooms(
  payload: RoomSearchQuery,
  page = 0,
  size = 10
): Promise<PageableResponse<RoomResponse>> {
  const { data } = await api.post<PageableResponse<RoomResponse>>("/rooms/search", payload, {
    params: { page, size },
  });
  return data;
}

export async function createRoom(payload: CreateRoomPayload): Promise<void> {
  await api.post("/rooms", payload);
}

export async function updateRoom(id: number, payload: UpdateRoomPayload): Promise<void> {
  await api.post(`/rooms/${id}`, payload);
}

export async function deleteRoom(id: number): Promise<void> {
  await api.delete(`/rooms/${id}`);
}
