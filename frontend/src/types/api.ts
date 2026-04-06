export interface ApiErrorBody {
  message: string;
  reason?: string;
  code?: number;
}

export interface UserResponse {
  id: string;
  email: string;
  phone: string;
  fullName: string;
  enabled: boolean;
  role: "USER" | "ADMIN";
}

export interface ClaimsResponse {
  userId: string;
  email: string;
  roles: string[];
}

export interface RoomResponse {
  id: number;
  roomNumber: string;
  pricePerNight: number;
  floor: number;
  description: string;
  roomType: string;
  roomStatus: string;
  createdAt: string;
  updateAt: string;
  url: string[];
}

export interface BookingResponse {
  id: number;
  userId: string;
  roomResponse: RoomResponse | null;
  checkInDate: string;
  checkOutDate: string;
  totalPrice: number;
  status: string;
  sagaStatus: string;
  failureReason: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface PaymentResultResponse {
  paymentId: number;
  txnRef: string;
  bookingId: number;
  amount: number;
  status: "PENDING" | "SUCCESS" | "FAILED" | "CANCELLED" | "REFUNDED";
  transactionId: string | null;
  paidAt: string | null;
}

export interface PageableResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

export interface RoomSearchQuery {
  roomNumber?: string;
  pricePerNight?: number;
  floor?: number;
  roomType?: string;
}
