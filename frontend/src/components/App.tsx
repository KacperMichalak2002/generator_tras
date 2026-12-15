import { BrowserRouter, Navigate, Route, Routes } from "react-router";
import useHealthLog from "../hooks/useHealthLog";
import useSessionCheck from "../hooks/useSessionCheck";
import MapPage from "../pages/MapPage";
import RequireAuth from "./RequireAuth";
import ProfilePage from "../pages/ProfilePage";
import SavedRoutesPage from "../pages/SavedRoutesPage";
import AuthPage from "../pages/AuthPage";

function App() {
  useHealthLog();
  useSessionCheck();
  return (
    <BrowserRouter useTransitions={false}>
      <Routes>
        <Route path="/" element={<MapPage />} />
        <Route
          path="/profil"
          element={
            <RequireAuth>
              <ProfilePage />
            </RequireAuth>
          }
        />
        <Route
          path="/trasy"
          element={
            <RequireAuth>
              <SavedRoutesPage />
            </RequireAuth>
          }
        />
        <Route path="/logowanie" element={<AuthPage mode="login" />} />
        <Route path="/rejestracja" element={<AuthPage mode="register" />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
