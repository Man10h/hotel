import api from "./api";

export async function checkout(bookingId: number): Promise<string> {
  const { data } = await api.post<string>("/payment/checkout", { bookingId });
  return data;
}
