import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import SectionTitle from "../../components/ui/SectionTitle";
import PageState from "../../components/ui/PageState";
import * as roomService from "../../services/roomService";

export default function AdminDashboardPage() {
  const [roomCount, setRoomCount] = useState<number>(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const loadStats = async () => {
      try {
        setLoading(true);
        const response = await roomService.getRooms(0, 1);
        setRoomCount(response.totalElements ?? 0);
      } catch (err) {
        setError(err instanceof Error ? err.message : "Cannot load dashboard stats.");
      } finally {
        setLoading(false);
      }
    };
    void loadStats();
  }, []);

  if (loading) return <PageState title="Loading dashboard..." />;
  if (error) return <PageState title="Dashboard unavailable" description={error} />;

  return (
    <section className="space-y-6">
      <SectionTitle title="Admin Dashboard" subtitle="Manage your inventory and monitor room status." />

      <div className="grid gap-5 md:grid-cols-3">
        <article className="rounded-2xl border border-brand-100 bg-white p-5 shadow-card">
          <p className="text-sm uppercase tracking-wide text-brand-700">Total Rooms</p>
          <p className="mt-2 text-3xl font-black text-brand-900">{roomCount}</p>
        </article>
        <article className="rounded-2xl border border-brand-100 bg-white p-5 shadow-card">
          <p className="text-sm uppercase tracking-wide text-brand-700">Quick Action</p>
          <Link to="/admin/rooms" className="mt-2 inline-block text-lg font-black text-brand-900 hover:text-brand-700">
            Manage Room Catalog
          </Link>
        </article>
        <article className="rounded-2xl border border-brand-100 bg-white p-5 shadow-card">
          <p className="text-sm uppercase tracking-wide text-brand-700">Tip</p>
          <p className="mt-2 text-sm text-slate-700">
            Add high-quality images and clear room descriptions to improve conversion.
          </p>
        </article>
      </div>
    </section>
  );
}
