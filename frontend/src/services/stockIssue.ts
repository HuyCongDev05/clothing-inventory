import { apiFetch } from "./api";
import type { ApiResponse } from "../types/common.types";
import type { StockIssue, StockIssueStatus } from "../types/stockIssue.types";

interface BackendPage<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface StockIssuePage {
  items: StockIssue[];
  page: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
}

export interface StockIssuePayload {
  issueDate: string;
  reason: string;
  recipientName?: string;
  recipientDepartment?: string;
  referenceCode?: string;
  note?: string;
  details: { variantId: number; quantity: number }[];
}

export async function getStockIssuesPage(
  page = 1,
  keyword?: string,
  status?: StockIssueStatus,
): Promise<StockIssuePage> {
  const params = new URLSearchParams({ page: String(page) });
  if (keyword) params.set("keyword", keyword);
  if (status) params.set("status", status);
  const response = await apiFetch<ApiResponse<BackendPage<StockIssue>>>(
    `/stock-issues?${params.toString()}`,
  );
  const data = response.data;
  return {
    items: data.items ?? [],
    page: data.page,
    pageSize: data.size,
    totalElements: data.totalElements,
    totalPages: data.totalPages,
  };
}

export async function createStockIssue(payload: StockIssuePayload): Promise<StockIssue> {
  const response = await apiFetch<ApiResponse<StockIssue>>("/stock-issues", {
    method: "POST",
    body: JSON.stringify(payload),
  });
  return response.data;
}

export async function updateStockIssueStatus(
  id: number,
  status: StockIssueStatus,
): Promise<StockIssue> {
  const response = await apiFetch<ApiResponse<StockIssue>>(`/stock-issues/${id}/status`, {
    method: "PATCH",
    body: JSON.stringify({ status }),
  });
  return response.data;
}
