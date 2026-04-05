import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import Input from "../components/ui/Input";
import Button from "../components/ui/Button";
import PageState from "../components/ui/PageState";
import * as roomService from "../services/roomService";
import * as bookingService from "../services/bookingService";
import type { RoomResponse } from "../types/api";
import { useAuth } from "../hooks/useAuth";
import { formatCurrency } from "../utils/format";

export default function RoomDetailPage() {
  const { id } = useParams();
  const roomId = Number(id);
  const [room, setRoom] = useState<RoomResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [checkInDate, setCheckInDate] = useState("");
  const [checkOutDate, setCheckOutDate] = useState("");
  const [bookingLoading, setBookingLoading] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    if (Number.isNaN(roomId)) {
      setError("Invalid room id");
      setLoading(false);
      return;
    }
    const loadRoom = async () => {
      try {
        setLoading(true);
        const result = await roomService.getRoomById(roomId);
        setRoom(result);
      } catch (err) {
        setError(err instanceof Error ? err.message : "Cannot load room detail");
      } finally {
        setLoading(false);
      }
    };
    void loadRoom();
  }, [roomId]);

  if (loading) return <PageState title="Loading room detail..." />;
  if (error) return <PageState title="Failed to load room detail" description={error} />;
  if (!room) return <PageState title="Room not found" />;

  const roomImage = room.url?.[0] ?? "https://placehold.co/1024x680?text=Room";

  return (
    <section className="space-y-6">
      <Link to="/rooms" className="text-sm font-semibold text-brand-700 hover:text-brand-900">
        ← Back to room list
      </Link>

      <div className="grid gap-6 lg:grid-cols-[1.2fr_0.8fr]">
        <article className="overflow-hidden rounded-3xl border border-brand-100 bg-white shadow-card">
          <img src={roomImage} alt={room.roomNumber} className="h-80 w-full object-cover" />
          <div className="space-y-4 p-6">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <h1 className="text-3xl font-black text-brand-900">Room {room.roomNumber}</h1>
              <span className="rounded-full bg-brand-50 px-3 py-1 text-xs font-bold text-brand-700">
                {room.roomStatus}
              </span>
            </div>
            <p className="text-slate-700">{room.description}</p>
            <div className="grid gap-3 rounded-xl bg-brand-50/60 p-4 text-sm text-brand-900 md:grid-cols-3">
              <div>
                <p className="text-xs uppercase text-brand-700">Room Type</p>
                <p className="font-bold">{room.roomType}</p>
              </div>
              <div>
                <p className="text-xs uppercase text-brand-700">Floor</p>
                <p className="font-bold">{room.floor}</p>
              </div>
              <div>
                <p className="text-xs uppercase text-brand-700">Price</p>
                <p className="font-bold">{formatCurrency(room.pricePerNight)}/night</p>
              </div>
            </div>
          </div>
        </article>

        <aside className="rounded-3xl border border-brand-100 bg-white p-6 shadow-card">
          <h2 className="text-2xl font-black text-brand-900">Book this room</h2>
          <p className="mt-1 text-sm text-slate-600">Choose your dates and complete reservation in one flow.</p>

          {!isAuthenticated ? (
            <div className="mt-6 space-y-3">
              <p className="text-sm text-slate-700">You need to sign in before booking.</p>
              <Button onClick={() => navigate("/login")}>Go to Login</Button>
            </div>
          ) : (
            <form
              className="mt-6 space-y-4"
              onSubmit={async (event) => {
                event.preventDefault();
                if (!checkInDate || !checkOutDate) {
                  setMessage("Please select check-in and check-out dates.");
                  return;
                }
                try {
                  setBookingLoading(true);
                  setMessage(null);
                  await bookingService.createBooking({
                    roomId: room.id,
                    checkInDate,
                    checkOutDate,
                    paymentMethod: "VNPAY",
                  });
                  setMessage("Booking created successfully. Please continue payment in My Bookings.");
                } catch (err) {
                  setMessage(err instanceof Error ? err.message : "Cannot create booking.");
                } finally {
                  setBookingLoading(false);
                }
              }}
            >
              <Input
                label="Check-in date"
                type="date"
                value={checkInDate}
                onChange={(e) => setCheckInDate(e.target.value)}
              />
              <Input
                label="Check-out date"
                type="date"
                value={checkOutDate}
                onChange={(e) => setCheckOutDate(e.target.value)}
              />
              <div className="flex gap-3">
                <Button isLoading={bookingLoading} type="submit">
                  Reserve
                </Button>
                <Button
                  type="button"
                  variant="secondary"
                  onClick={async () => {
                    try {
                      // Quick path to payment for latest booking is not available in API docs.
                      // Redirect user to booking page where each booking has checkout action.
                      navigate("/bookings");
                    } catch (err) {
                      setMessage(err instanceof Error ? err.message : "Cannot proceed to payment.");
                    }
                  }}
                >
                  Go to My Bookings
                </Button>
              </div>
              {message ? <p className="rounded-xl bg-brand-50 p-3 text-sm text-brand-800">{message}</p> : null}
            </form>
          )}
        </aside>
      </div>
    </section>
  );
}
