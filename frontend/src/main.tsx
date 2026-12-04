import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { createBrowserRouter, RouterProvider } from "react-router";
import { Home } from "./pages/Home";
import "./styles.css";

// Las rutas de invitados (/e/:codigo), panel del organizador (/admin) y pantallas (/pantalla) llegan en la fase 1.
const router = createBrowserRouter([{ path: "/", element: <Home /> }]);

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <RouterProvider router={router} />
  </StrictMode>,
);
