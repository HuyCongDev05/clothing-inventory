import { createBrowserRouter, RouterProvider, Navigate } from "react-router-dom";
import type { ReactNode } from "react";
import { DashboardLayout } from "./layouts/DashboardLayout/DashboardLayout";
import { Dashboard } from "./pages/Dashboard/Dashboard";
import { WarehouseReceiptPage } from "./pages/Coordinator/WarehouseReceipt/WarehouseReceipt";
import { PurchaseOrderPage } from "./pages/Coordinator/PurchaseOrder/PurchaseOrder";
import { ProductList } from "./pages/WarehouseStaff/ProductList/ProductList";
import { CreateProduct } from "./pages/WarehouseStaff/CreateProduct/CreateProduct";
import { SupplierManagement } from "./pages/StoreKeeper/SupplierManagement/SupplierManagement";
import { SupplierContact } from "./pages/StoreKeeper/SupplierContact/SupplierContact";
import { Login } from "./pages/Login/Login";
import { Profile } from "./pages/Profile/Profile";
import { UserManagement } from "./pages/Admin/UserManagement/UserManagement";
import { ROUTES } from "./constants/routes";
import { ToastProvider } from "./components/Toast/ToastProvider";
import { WarehouseContextProvider } from "./context/WarehouseContext";
import { StockIssuePage } from "./pages/StockIssue/StockIssue";
import { getUserAuthorities } from "./services/auth";

function RoleGuard({ roles, children }: { roles: string[]; children: ReactNode }) {
  const allowed = roles.some((role) => getUserAuthorities().includes(role));
  return allowed ? children : <Navigate to={ROUTES.PROFILE} replace />;
}

const router = createBrowserRouter([
  {
    path: ROUTES.LOGIN,
    element: <Login />,
  },
  {
    path: "/",
    element: <DashboardLayout />,
    children: [
      {
        index: true,
        element: <RoleGuard roles={["admin"]}><Dashboard /></RoleGuard>,
      },
      {
        path: ROUTES.STOCK_ISSUES,
        element: <RoleGuard roles={["warehouse-staff"]}><StockIssuePage /></RoleGuard>,
      },
      {
        path: ROUTES.COORDINATOR_ORDER,
        element: <RoleGuard roles={["coordinator"]}><PurchaseOrderPage /></RoleGuard>,
      },
      {
        path: ROUTES.COORDINATOR_RECEIPT,
        element: <RoleGuard roles={["admin", "coordinator", "warehouse-staff"]}><WarehouseReceiptPage /></RoleGuard>,
      },
      {
        path: ROUTES.WAREHOUSE_PRODUCTS,
        element: <RoleGuard roles={["warehouse-staff"]}><ProductList /></RoleGuard>,
      },
      {
        path: ROUTES.PRODUCTS,
        element: <RoleGuard roles={["warehouse-staff"]}><ProductList /></RoleGuard>,
      },
      {
        path: ROUTES.PRODUCT_DETAIL,
        element: <RoleGuard roles={["warehouse-staff"]}><ProductList /></RoleGuard>,
      },
      {
        path: ROUTES.WAREHOUSE_CREATE_PRODUCT,
        element: <RoleGuard roles={["warehouse-staff"]}><CreateProduct /></RoleGuard>,
      },
      {
        path: ROUTES.STOREKEEPER_SUPPLIERS,
        element: <RoleGuard roles={["store-keeper"]}><SupplierManagement /></RoleGuard>,
      },
      {
        path: ROUTES.STOREKEEPER_CONTACT,
        element: <RoleGuard roles={["store-keeper"]}><SupplierContact /></RoleGuard>,
      },
      {
        path: ROUTES.PROFILE,
        element: <Profile />,
      },
      {
        path: ROUTES.ADMIN_USERS,
        element: <RoleGuard roles={["admin"]}><UserManagement /></RoleGuard>,
      },
      {
        path: "*",
        element: <Navigate to={ROUTES.LOGIN} replace />,
      },
    ],
  },
]);

export default function App() {
  return (
    <WarehouseContextProvider>
      <ToastProvider>
        <RouterProvider router={router} />
      </ToastProvider>
    </WarehouseContextProvider>
  );
}
