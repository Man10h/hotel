import api from "./api";
import type { PaymentResultResponse } from "../types/api";

export async function checkout(bookingId: number): Promise<string> {
  const { data } = await api.post<string>("/payment/checkout", { bookingId });
  return data;
}

export async function getPaymentResult(txnRef: string): Promise<PaymentResultResponse> {
  const { data } = await api.get<PaymentResultResponse>(`/payment/txn/${encodeURIComponent(txnRef)}`);
  return data;
}
