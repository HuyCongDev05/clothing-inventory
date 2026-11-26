export type StockIssueStatus = "DRAFT" | "CONFIRMED" | "CANCELLED";

export interface StockIssueDetail {
  id: number;
  variantId: number;
  sku: string;
  productName: string;
  option1Value: string | null;
  option2Value: string | null;
  option3Value: string | null;
  quantity: number;
}

export interface StockIssue {
  id: number;
  code: string;
  issueDate: string;
  reason: string;
  recipientName: string | null;
  recipientDepartment: string | null;
  referenceCode: string | null;
  note: string | null;
  status: StockIssueStatus;
  createdById: number;
  createdByName: string;
  totalQuantity: number;
  createdAt: string;
  details: StockIssueDetail[];
  auditLogs: StockIssueAuditLog[];
}

export interface StockIssueAuditLog {
  id: number;
  action: string;
  note: string | null;
  createdById: number;
  createdByName: string;
  createdAt: string;
}

export interface StockIssueFormData {
  issueDate: string;
  reason: string;
  recipientName: string;
  recipientDepartment: string;
  referenceCode: string;
  note: string;
  details: { variantId: string; quantity: string }[];
}
