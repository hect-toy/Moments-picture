import { createContext, useContext, useEffect, useState, type ReactNode } from "react";
import { Navigate, useLocation } from "react-router";
import { auth, type Me } from "../api";

type AuthState = { me: Me | null; loading: boolean; setMe: (me: Me | null) => void };

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [me, setMe] = useState<Me | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    auth.me().then(setMe).catch(() => setMe(null)).finally(() => setLoading(false));
  }, []);

  return <AuthContext.Provider value={{ me, loading, setMe }}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth fuera de AuthProvider");
  return ctx;
}

export function RequireAuth({ children }: { children: ReactNode }) {
  const { me, loading } = useAuth();
  const location = useLocation();
  if (loading) return <main className="page"><p>Cargando…</p></main>;
  if (!me) return <Navigate to="/admin/entrar" replace state={{ from: location.pathname }} />;
  return <>{children}</>;
}
