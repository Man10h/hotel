import { Link, Outlet } from "react-router-dom";

export default function AuthLayout() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-[radial-gradient(circle_at_top_left,_#d7e8ff_0,_#f7fbff_50%,_#fefeff_100%)] px-4 py-8">
      <div className="w-full max-w-md rounded-3xl border border-white/80 bg-white/90 p-8 shadow-card">
        <Link to="/" className="text-xl font-black text-brand-800">
          StayEase
        </Link>
        <Outlet />
      </div>
    </div>
  );
}
