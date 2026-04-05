import { Link, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../hooks/useAuth";
import Button from "../components/ui/Button";

export default function MainLayout() {
  const { isAuthenticated, isAdmin, logout } = useAuth();
  const navigate = useNavigate();

  return (
    <div className="min-h-screen">
      <header className="sticky top-0 z-30 border-b border-brand-100 bg-white/95 backdrop-blur">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-4">
          <Link to="/" className="text-xl font-black text-brand-800">
            StayEase
          </Link>
          <nav className="hidden items-center gap-4 text-sm font-semibold text-slate-700 md:flex">
            <Link to="/rooms" className="hover:text-brand-700">
              Rooms
            </Link>
            {isAuthenticated ? (
              <>
                <Link to="/bookings" className="hover:text-brand-700">
                  My Bookings
                </Link>
                <Link to="/profile" className="hover:text-brand-700">
                  Profile
                </Link>
                {isAdmin ? (
                  <>
                    <Link to="/admin" className="hover:text-brand-700">
                      Admin
                    </Link>
                    <Link to="/admin/rooms" className="hover:text-brand-700">
                      Manage Rooms
                    </Link>
                  </>
                ) : null}
              </>
            ) : null}
          </nav>
          <div className="flex items-center gap-2">
            {isAuthenticated ? (
              <Button
                variant="secondary"
                onClick={() => {
                  logout();
                  navigate("/");
                }}
              >
                Logout
              </Button>
            ) : (
              <>
                <Button variant="ghost" onClick={() => navigate("/login")}>
                  Login
                </Button>
                <Button onClick={() => navigate("/register")}>Register</Button>
              </>
            )}
          </div>
        </div>
      </header>
      <main className="mx-auto w-full max-w-7xl px-4 py-8">
        <Outlet />
      </main>
    </div>
  );
}
