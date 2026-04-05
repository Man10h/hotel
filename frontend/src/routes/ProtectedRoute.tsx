import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../hooks/useAuth";
import PageState from "../components/ui/PageState";

interface Props {
  requireAdmin?: boolean;
}

export default function ProtectedRoute({ requireAdmin = false }: Props) {
  const { status, isAuthenticated, isAdmin } = useAuth();
  const location = useLocation();

  if (status === "loading" || status === "idle") {
    return <PageState title="Checking session..." description="Please wait a moment." />;
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  }

  if (requireAdmin && !isAdmin) {
    return <PageState title="Access denied" description="You do not have admin permissions." />;
  }

  return <Outlet />;
}
