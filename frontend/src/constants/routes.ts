export const ROUTES = {
  LOGIN: "/login",
  DASHBOARD: "/",

  COORDINATOR_SUPPLIER: "/coordinator/suppliers",
  COORDINATOR_ORDER: "/coordinator/purchase-order",
  COORDINATOR_RECEIPT: "/coordinator/warehouse-receipt",
  COORDINATOR_PAYMENT: "/coordinator/payment",
  STOCK_ISSUES: "/stock-issues",

  WAREHOUSE_PRODUCTS: "/warehouse/products",
  WAREHOUSE_CREATE_PRODUCT: "/warehouse/products/create",
  PRODUCTS: "/products",
  PRODUCT_DETAIL: "/products/:id",

  STOREKEEPER_SUPPLIERS: "/storekeeper/suppliers",
  STOREKEEPER_CONTACT: "/storekeeper/contact",
  PROFILE: "/profile",
  ADMIN_USERS: "/admin/users",
} as const;
