import SidePanel from "../../layout/SidePanel/SidePanel";
import RouteForm from "./RouteForm";
import VariantList from "./VariantList";

function RoutePanel() {
  return (
    <SidePanel title="Generator tras">
      <RouteForm />
      <VariantList />
    </SidePanel>
  );
}

export default RoutePanel;
