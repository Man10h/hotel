import { useEffect, useState } from "react";
import Input from "../../components/ui/Input";
import Button from "../../components/ui/Button";
import PageState from "../../components/ui/PageState";
import * as bookingService from "../../services/bookingService";
import * as paymentService from "../../services/paymentService";
import type { BookingResponse } from "../../types/api";
import { formatCurrency, toInputDate } from "../../utils/format";

interface ModifyFormState {
  checkInDate: string;
  checkOutDate: string;
}

export default function MyBookingsPage() {
  const [bookings, setBookings] = useState<BookingResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [selectedBookingId, setSelectedBookingId] = useState<number | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState<string | null>(null);
  const [bookingDetailCache, setBookingDetailCache] = useState<Record<number, BookingResponse>>({});
  const [editingId, setEditingId] = useState<number | null>(null);
  const [modifyForm, setModifyForm] = useState<ModifyFormState>({
    checkInDate: "",
    checkOutDate: "",
  });

  const loadBookings = async () => {
    try {
      setLoading(true);
      setError(null);
      const response = await bookingService.getMyBookings(0, 20);
      const safeBookings = (response.content ?? []).filter((booking): booking is BookingResponse => Boolean(booking));
      setBookings(safeBookings);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Cannot load booking list.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadBookings();
  }, []);

  const openBookingDetail = async (bookingId: number) => {
    setSelectedBookingId(bookingId);
    setDetailError(null);

    if (bookingDetailCache[bookingId]) return;

    try {
      setDetailLoading(true);
      const detail = await bookingService.getBookingById(bookingId);
      setBookingDetailCache((prev) => ({ ...prev, [bookingId]: detail }));
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : "Cannot load booking details.");
    } finally {
      setDetailLoading(false);
    }
  };

  if (loading) return <PageState title="Loading your bookings..." />;
  if (error) return <PageState title="Could not load bookings" description={error} />;
  const bookingDetail = selectedBookingId !== null ? bookingDetailCache[selectedBookingId] ?? null : null;
  const detailedRoom = bookingDetail?.roomResponse ?? null;

  return (
    <section className="space-y-5">
      <h1 className="text-3xl font-black text-brand-900">My Bookings</h1>
      {message ? <p className="rounded-xl bg-brand-50 p-3 text-sm text-brand-800">{message}</p> : null}
      {bookings.length === 0 ? (
        <PageState title="You do not have any bookings yet." description="Book a room from the room listing page." />
      ) : (
        bookings.map((booking) => (
          <article
            key={booking.id}
            className="rounded-2xl border border-brand-100 bg-white p-5 shadow-card"
          >
            <div className="grid gap-4 md:grid-cols-[1fr_auto]">
              <div className="space-y-1">
                <h2 className="text-xl font-bold text-brand-900">
                  Booking #{booking.id}
                </h2>
                <p className="text-sm text-slate-700">
                  {booking.checkInDate} to {booking.checkOutDate}
                </p>
                <p className="text-sm text-slate-700">
                  Total: <span className="font-bold">{formatCurrency(booking.totalPrice)}</span>
                </p>
                <p className="text-xs font-semibold uppercase tracking-wide text-brand-700">
                  {booking.status} / {booking.sagaStatus}
                </p>
              </div>

              <div className="flex flex-wrap items-start gap-2">
                <Button variant="secondary" onClick={() => void openBookingDetail(booking.id)}>
                  View details
                </Button>
                <Button
                  variant="secondary"
                  onClick={async () => {
                    try {
                      setMessage(null);
                      const checkoutUrl = await paymentService.checkout(booking.id);
                      window.open(checkoutUrl, "_blank", "noopener,noreferrer");
                    } catch (err) {
                      setMessage(err instanceof Error ? err.message : "Cannot open payment URL.");
                    }
                  }}
                >
                  Checkout
                </Button>
                <Button
                  variant="ghost"
                  disabled={!booking.roomResponse}
                  onClick={() => {
                    setEditingId(booking.id);
                    setModifyForm({
                      checkInDate: toInputDate(booking.checkInDate),
                      checkOutDate: toInputDate(booking.checkOutDate),
                    });
                  }}
                >
                  Update
                </Button>
                <Button
                  variant="danger"
                  onClick={async () => {
                    try {
                      setMessage(null);
                      await bookingService.cancelBooking(booking.id);
                      setBookingDetailCache((prev) => {
                        const next = { ...prev };
                        delete next[booking.id];
                        return next;
                      });
                      setMessage(`Booking #${booking.id} canceled successfully.`);
                      await loadBookings();
                    } catch (err) {
                      setMessage(err instanceof Error ? err.message : "Cancel booking failed.");
                    }
                  }}
                >
                  Cancel
                </Button>
              </div>
            </div>

            {editingId === booking.id && booking.roomResponse ? (
              <form
                className="mt-4 grid gap-3 rounded-xl bg-slate-50 p-4 md:grid-cols-3"
                onSubmit={async (event) => {
                  event.preventDefault();
                  try {
                    setMessage(null);
                    if (!booking.roomResponse) {
                      setMessage("Cannot update this booking because room information is unavailable.");
                      return;
                    }
                    await bookingService.modifyBooking(booking.id, {
                      roomId: booking.roomResponse.id,
                      checkInDate: modifyForm.checkInDate,
                      checkOutDate: modifyForm.checkOutDate,
                    });
                    setBookingDetailCache((prev) => {
                      const next = { ...prev };
                      delete next[booking.id];
                      return next;
                    });
                    setMessage(`Booking #${booking.id} updated successfully.`);
                    setEditingId(null);
                    await loadBookings();
                  } catch (err) {
                    setMessage(err instanceof Error ? err.message : "Update booking failed.");
                  }
                }}
              >
                <Input
                  label="Check-in"
                  type="date"
                  value={modifyForm.checkInDate}
                  onChange={(e) => setModifyForm((prev) => ({ ...prev, checkInDate: e.target.value }))}
                />
                <Input
                  label="Check-out"
                  type="date"
                  value={modifyForm.checkOutDate}
                  onChange={(e) => setModifyForm((prev) => ({ ...prev, checkOutDate: e.target.value }))}
                />
                <div className="flex items-end gap-2">
                  <Button type="submit">Save</Button>
                  <Button type="button" variant="secondary" onClick={() => setEditingId(null)}>
                    Close
                  </Button>
                </div>
              </form>
            ) : null}
          </article>
        ))
      )}

      {selectedBookingId !== null ? (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4"
          onClick={() => {
            setSelectedBookingId(null);
            setDetailError(null);
          }}
        >
          <article
            className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-2xl bg-white p-6 shadow-card"
            onClick={(event) => event.stopPropagation()}
          >
            <div className="mb-4 flex items-start justify-between gap-3">
              <div>
                <h2 className="text-2xl font-black text-brand-900">Booking #{selectedBookingId}</h2>
                <p className="text-sm text-slate-600">{`Detailed booking information from /bookings/${selectedBookingId}`}</p>
              </div>
              <Button
                type="button"
                variant="ghost"
                onClick={() => {
                  setSelectedBookingId(null);
                  setDetailError(null);
                }}
              >
                Close
              </Button>
            </div>

            {detailLoading && !bookingDetail ? <PageState title="Loading booking details..." /> : null}
            {detailError ? (
              <p className="rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-700">{detailError}</p>
            ) : null}

            {bookingDetail ? (
              <div className="space-y-4">
                <div className="grid gap-3 rounded-xl bg-slate-50 p-4 sm:grid-cols-2">
                  <p className="text-sm text-slate-700">
                    <span className="font-semibold">Status:</span> {bookingDetail.status}
                  </p>
                  <p className="text-sm text-slate-700">
                    <span className="font-semibold">Saga status:</span> {bookingDetail.sagaStatus}
                  </p>
                  <p className="text-sm text-slate-700">
                    <span className="font-semibold">Check-in:</span> {bookingDetail.checkInDate}
                  </p>
                  <p className="text-sm text-slate-700">
                    <span className="font-semibold">Check-out:</span> {bookingDetail.checkOutDate}
                  </p>
                  <p className="text-sm text-slate-700">
                    <span className="font-semibold">Total:</span> {formatCurrency(bookingDetail.totalPrice)}
                  </p>
                  <p className="text-sm text-slate-700">
                    <span className="font-semibold">User:</span> {bookingDetail.userId}
                  </p>
                  <p className="text-sm text-slate-700">
                    <span className="font-semibold">Created:</span> {bookingDetail.createdAt}
                  </p>
                  <p className="text-sm text-slate-700">
                    <span className="font-semibold">Updated:</span> {bookingDetail.updatedAt}
                  </p>
                </div>

                {bookingDetail.failureReason ? (
                  <p className="rounded-xl border border-amber-200 bg-amber-50 p-3 text-sm text-amber-800">
                    <span className="font-semibold">Failure reason:</span> {bookingDetail.failureReason}
                  </p>
                ) : null}

                {detailedRoom ? (
                  <div className="space-y-2 rounded-xl border border-brand-100 p-4">
                    <h3 className="text-lg font-bold text-brand-900">Room information</h3>
                    <p className="text-sm text-slate-700">
                      <span className="font-semibold">Room:</span> {detailedRoom.roomNumber}
                    </p>
                    <p className="text-sm text-slate-700">
                      <span className="font-semibold">Type:</span> {detailedRoom.roomType}
                    </p>
                    <p className="text-sm text-slate-700">
                      <span className="font-semibold">Floor:</span> {detailedRoom.floor}
                    </p>
                    <p className="text-sm text-slate-700">
                      <span className="font-semibold">Price/night:</span> {formatCurrency(detailedRoom.pricePerNight)}
                    </p>
                    <p className="text-sm text-slate-700">
                      <span className="font-semibold">Status:</span> {detailedRoom.roomStatus}
                    </p>
                  </div>
                ) : (
                  <p className="rounded-xl border border-slate-200 bg-slate-50 p-3 text-sm text-slate-700">
                    Room information is unavailable for this booking.
                  </p>
                )}
              </div>
            ) : null}
          </article>
        </div>
      ) : null}
    </section>
  );
}
