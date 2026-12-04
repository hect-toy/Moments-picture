import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { createBrowserRouter, Outlet, RouterProvider } from "react-router";
import { AuthProvider, RequireAuth } from "./admin/AuthContext";
import { EventDetailPage } from "./admin/EventDetailPage";
import { EventsPage } from "./admin/EventsPage";
import { LoginPage } from "./admin/LoginPage";
import { GalleryPage } from "./gallery/GalleryPage";
import { GuestPage } from "./guest/GuestPage";
import { Home } from "./pages/Home";
import "./styles.css";

const router = createBrowserRouter([
  { path: "/", element: <Home /> },
  { path: "/e/:slug", element: <GuestPage /> },
  { path: "/e/:slug/galeria", element: <GalleryPage /> },
  {
    path: "/admin",
    element: (
      <AuthProvider>
        <Outlet />
      </AuthProvider>
    ),
    children: [
      { path: "entrar", element: <LoginPage /> },
      { index: true, element: <RequireAuth><EventsPage /></RequireAuth> },
      { path: "eventos/:id", element: <RequireAuth><EventDetailPage /></RequireAuth> },
    ],
  },
]);

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <RouterProvider router={router} />
  </StrictMode>,
);
