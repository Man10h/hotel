import { useCallback, useEffect, useMemo, useState } from "react";
import { useSearchParams } from "react-router-dom";
import RoomCard from "../components/RoomCard";
import RoomSearchForm from "../components/RoomSearchForm";
import PageState from "../components/ui/PageState";
import Button from "../components/ui/Button";
import SectionTitle from "../components/ui/SectionTitle";
import type { RoomResponse, RoomSearchQuery } from "../types/api";
import * as roomService from "../services/roomService";

export default function RoomsPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [rooms, setRooms] = useState<RoomResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);

  const currentQuery = useMemo<RoomSearchQuery>(() => {
    return {
      roomNumber: searchParams.get("roomNumber") || undefined,
      pricePerNight: searchParams.get("pricePerNight")
        ? Number(searchParams.get("pricePerNight"))
        : undefined,
      floor: searchParams.get("floor") ? Number(searchParams.get("floor")) : undefined,
      roomType: searchParams.get("roomType") || undefined,
    };
  }, [searchParams]);

  const loadData = useCallback(
    async (activePage: number, query: RoomSearchQuery) => {
      setLoading(true);
      setError(null);
      try {
        const hasFilter = Object.values(query).some(Boolean);
        const response = hasFilter
          ? await roomService.searchRooms(query, activePage, 10)
          : await roomService.getRooms(activePage, 10);
        const safeRooms = (response.content ?? []).filter((room): room is RoomResponse => Boolean(room));
        setRooms(safeRooms);
        setTotalPages(response.totalPages || 1);
      } catch (err) {
        setError(err instanceof Error ? err.message : "Cannot load rooms");
      } finally {
        setLoading(false);
      }
    },
    []
  );

  useEffect(() => {
    void loadData(page, currentQuery);
  }, [currentQuery, loadData, page]);

  return (
    <section className="space-y-6">
      <SectionTitle
        title="Search Rooms"
        subtitle="Filter by room number, floor, room type and maximum price for better matches."
      />

      <RoomSearchForm
        onSearch={async (query) => {
          setPage(0);
          const params = new URLSearchParams();
          if (query.roomNumber) params.set("roomNumber", query.roomNumber);
          if (query.pricePerNight) params.set("pricePerNight", String(query.pricePerNight));
          if (query.floor) params.set("floor", String(query.floor));
          if (query.roomType) params.set("roomType", query.roomType);
          setSearchParams(params);
          await loadData(0, query);
        }}
        isLoading={loading}
      />

      {loading ? <PageState title="Searching rooms..." /> : null}
      {error ? <PageState title="Search failed" description={error} /> : null}
      {!loading && !error && rooms.length === 0 ? (
        <PageState title="No rooms found" description="Try adjusting the filter to broaden results." />
      ) : null}

      {!loading && !error && rooms.length > 0 ? (
        <>
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {rooms.map((room) => (
              <RoomCard key={room.id} room={room} />
            ))}
          </div>
          <div className="flex items-center justify-center gap-3">
            <Button
              variant="secondary"
              disabled={page <= 0}
              onClick={() => setPage((prev) => Math.max(prev - 1, 0))}
            >
              Previous
            </Button>
            <p className="text-sm font-semibold text-slate-700">
              Page {page + 1} / {totalPages}
            </p>
            <Button
              variant="secondary"
              disabled={page >= totalPages - 1}
              onClick={() => setPage((prev) => Math.min(prev + 1, totalPages - 1))}
            >
              Next
            </Button>
          </div>
        </>
      ) : null}
    </section>
  );
}
