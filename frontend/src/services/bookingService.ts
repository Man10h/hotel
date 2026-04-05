import api from "./api";
import type { BookingResponse, PageableResponse } from "../types/api";

export interface CreateBookingPayload {
  roomId: number;
  checkInDate: string;
  checkOutDate: string;
  paymentMethod: string;
}

export interface ModifyBookingPayload {
  roomId: number;
  checkInDate: string;
  checkOutDate: string;
}

export async function getBookingById(id: number): Promise<BookingResponse> {
  const { data } = await api.get<BookingResponse>(`/bookings/${id}`);
  return data;
}

export async function getMyBookings(page = 0, size = 10): Promise<PageableResponse<BookingResponse>> {
  const { data } = await api.get<PageableResponse<BookingResponse>>("/bookings/my", {
    params: { page, size },
  });
  return data;
}

export async function createBooking(payload: CreateBookingPayload): Promise<void> {
  await api.post("/bookings", payload);
}

export async function modifyBooking(id: number, payload: ModifyBookingPayload): Promise<void> {
  await api.post(`/bookings/${id}/modify`, payload);
}

export async function cancelBooking(id: number): Promise<void> {
  await api.post(`/bookings/${id}/cancel`);
}
