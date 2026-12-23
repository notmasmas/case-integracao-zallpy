import { BrowserRouter, Route, Routes } from "react-router-dom";
import "./App.css";

import PanelBase from "./pages/PanelBase/PanelBase";
import Login from "./pages/LoginPage/LoginPage";
import LandingPage from "./pages/LandingPage/LandingPage";
import { AuthProvider } from "./context/AuthContext";
import { paths } from "./routes/routes";
import RegistrationPage from "./pages/RegistrationPage/RegistrationPage";
import RequireRole from "./routes/RequireRole";
import RequireSession from "./routes/RequireSession";
import SupportTicket from "./pages/SupportTicket/SupportTicket";
import SupportPanelHome from "./pages/SupportPanelHome/SupportPanelHome";
import CustomerPanelHome from "./pages/CustomerPanelHome/CustomerPanelHome";
import TicketsQueue from "./pages/TicketsQueue/TicketsQueue";
import SupportScorePage from "./pages/SupportScorePage/SupportScorePage";
import ManagerPanelHome from "./pages/ManagerPanelHome/ManagerPanelHome";
import ManagerTickets from "./pages/ManagerTickets/ManagerTickets";
import FaqRoute from "./routes/FaqRoute";
import PanelFaqPage from "./pages/PanelFaqPage/PanelFaqPage";
import CustomerMonitoring from "./pages/CustomerMonitoring/CustomerMonitoring";

function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path={paths.landing} element={<LandingPage />} />
          <Route path={paths.login} element={<Login />} />
          <Route path={paths.registration} element={<RegistrationPage />} />
          <Route path={paths.faq} element={<FaqRoute />}>
            <Route element={<RequireSession />}>
              <Route element={<PanelBase />}>
                <Route index element={<PanelFaqPage />} />
              </Route>
            </Route>
          </Route>
          <Route element={<RequireSession />}>
            <Route element={<RequireRole role="CUSTOMER" />}>
              <Route element={<PanelBase />}>
                <Route
                  path={paths.customer.home}
                  element={<CustomerPanelHome />}
                />
                <Route
                  path={paths.customer.tickets}
                  element={<SupportTicket />}
                />
                <Route
                  path={paths.customer.monitoring}
                  element={<CustomerMonitoring />}
                />
              </Route>
            </Route>
            <Route element={<RequireRole role="SUPPORT" />}>
              <Route element={<PanelBase />}>
                <Route
                  path={paths.support.home}
                  element={<SupportPanelHome />}
                />
                <Route
                  path={paths.support.tickets}
                  element={<TicketsQueue />}
                />
                <Route
                  path={paths.support.score}
                  element={<SupportScorePage />}
                />
              </Route>
            </Route>
            <Route element={<RequireRole role="MANAGER" />}>
              <Route element={<PanelBase />}>
                <Route
                  path={paths.manager.home}
                  element={<ManagerPanelHome />}
                />
                <Route
                  path={paths.manager.tickets}
                  element={<ManagerTickets />}
                />
              </Route>
            </Route>
          </Route>
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  );
}

export default App;
