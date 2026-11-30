import MapView from "../components/feature/map/MapView";
import RoutePanel from "../components/feature/routePanel/RoutePanel";
import UserMenu from "../components/feature/userMenu/UserMenu";

function MapPage() {
  return (
    <main className="relative flex h-full overflow-hidden">
      <MapView />
      <RoutePanel />
      <UserMenu />
    </main>
  );
}

export default MapPage;
