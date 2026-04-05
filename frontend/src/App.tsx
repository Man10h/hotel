import { useEffect } from "react";
import AppRoutes from "./routes/AppRoutes";
import { useAuth } from "./hooks/useAuth";

export default function App() {
  const { hydrate } = useAuth();

  useEffect(() => {
    void hydrate();
  }, [hydrate]);

  return <AppRoutes />;
}
