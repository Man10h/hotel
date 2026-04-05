import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import SectionTitle from "../components/ui/SectionTitle";
import RoomSearchForm from "../components/RoomSearchForm";
import RoomCard from "../components/RoomCard";
import PageState from "../components/ui/PageState";
import Button from "../components/ui/Button";
import * as roomService from "../services/roomService";
import type { RoomResponse, RoomSearchQuery } from "../types/api";

export default function HomePage() {
  const [rooms, setRooms] = useState<RoomResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const navigate = useNavigate();

  useEffect(() => {
    const loadRooms = async () => {
      try {
        setLoading(true);
        const response = await roomService.getRooms(0, 6);
        const safeRooms = (response.content ?? []).filter((room): room is RoomResponse => Boolean(room));
        setRooms(safeRooms);
      } catch (err) {
        setError(err instanceof Error ? err.message : "Cannot load rooms");
      } finally {
        setLoading(false);
      }
    };
    void loadRooms();
  }, []);

  const onSearch = async (payload: RoomSearchQuery) => {
    const search = new URLSearchParams();
    if (payload.roomNumber) search.set("roomNumber", payload.roomNumber);
    if (payload.pricePerNight) search.set("pricePerNight", String(payload.pricePerNight));
    if (payload.floor) search.set("floor", String(payload.floor));
    if (payload.roomType) search.set("roomType", payload.roomType);
    navigate(`/rooms?${search.toString()}`);
  };

  return (
    <div className="space-y-10">
      <section className="overflow-hidden rounded-3xl bg-[linear-gradient(130deg,_#0d3e92_0%,_#1a61dd_45%,_#79afff_100%)] px-6 py-12 text-white shadow-card md:px-12">
        <div className="grid items-center gap-8 md:grid-cols-2">
          <div className="space-y-5">
            <p className="inline-block rounded-full bg-white/20 px-3 py-1 text-xs font-semibold uppercase tracking-wider">
              Booking-inspired UI
            </p>
            <h1 className="text-4xl font-black leading-tight md:text-5xl">
              Find your next stay with comfort and confidence
            </h1>
            <p className="max-w-lg text-sm text-blue-50 md:text-base">
              Search, compare and reserve rooms in seconds with a modern booking experience for both guests and admins.
            </p>
            <Link to="/rooms">
              <Button variant="secondary">Explore Rooms</Button>
            </Link>
          </div>
          <div className="rounded-2xl bg-white/95 p-4">
            <RoomSearchForm onSearch={onSearch} />
          </div>
        </div>
      </section>

      <section className="space-y-6">
        <div className="flex items-center justify-between gap-4">
          <SectionTitle title="Featured Rooms" subtitle="Fresh picks for your next business or leisure trip." />
          <Link to="/rooms" className="text-sm font-bold text-brand-700 hover:text-brand-800">
            View all rooms
          </Link>
        </div>

        {loading ? <PageState title="Loading rooms..." /> : null}
        {error ? <PageState title="Could not load rooms" description={error} /> : null}
        {!loading && !error && rooms.length === 0 ? <PageState title="No rooms available yet" /> : null}

        {!loading && !error && rooms.length > 0 ? (
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {rooms.map((room) => (
              <RoomCard key={room.id} room={room} />
            ))}
          </div>
        ) : null}
      </section>
    </div>
  );
}
