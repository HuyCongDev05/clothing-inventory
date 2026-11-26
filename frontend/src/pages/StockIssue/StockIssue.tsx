import { useCallback, useEffect, useMemo, useState } from "react";
import { Button } from "../../components/Button/Button";
import { Card, CardBody, CardHeader } from "../../components/Card/Card";
import { Input } from "../../components/Input/Input";
import { Modal } from "../../components/Modal/Modal";
import { Pagination } from "../../components/Pagination/Pagination";
import { SearchBox } from "../../components/SearchBox/SearchBox";
import { Select } from "../../components/Select/Select";
import { Table } from "../../components/Table/Table";
import { useToast } from "../../components/Toast/ToastContext";
import { getUserAuthorities } from "../../services/auth";
import { getAllVariantsPage, type ProductVariantDetailResponseDto } from "../../services/product";
import { createStockIssue, getStockIssuesPage, updateStockIssueStatus } from "../../services/stockIssue";
import type { StockIssue, StockIssueStatus } from "../../types/stockIssue.types";
import type { TableColumn } from "../../types/common.types";
import { formatDateTime, formatNumber } from "../../utils/formatters";
import styles from "./StockIssue.module.css";

const STATUS_LABEL: Record<StockIssueStatus, string> = {
  DRAFT: "Nháp",
  CONFIRMED: "Đã xác nhận",
  CANCELLED: "Đã hủy",
};

const STATUS_COLOR: Record<StockIssueStatus, string> = {
  DRAFT: styles.draft,
  CONFIRMED: styles.confirmed,
  CANCELLED: styles.cancelled,
};

function localDateTime() {
  const now = new Date();
  const pad = (value: number) => String(value).padStart(2, "0");
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}T${pad(now.getHours())}:${pad(now.getMinutes())}`;
}

function variantLabel(variant: ProductVariantDetailResponseDto) {
  const attributes = Object.values(variant.attributes ?? {}).filter(Boolean).join(" / ");
  return `${variant.productName} · ${variant.sku}${attributes ? ` · ${attributes}` : ""}`;
}

export function StockIssuePage() {
  const { showToast } = useToast();
  const canCreate = getUserAuthorities().includes("warehouse-staff");
  const canConfirm = canCreate;
  const [items, setItems] = useState<StockIssue[]>([]);
  const [keyword, setKeyword] = useState("");
  const [status, setStatus] = useState<StockIssueStatus | "">("");
  const [page, setPage] = useState(1);
  const [total, setTotal] = useState(0);
  const [pageSize, setPageSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [showCreate, setShowCreate] = useState(false);
  const [selected, setSelected] = useState<StockIssue | null>(null);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const data = await getStockIssuesPage(page, keyword.trim() || undefined, status || undefined);
      setItems(data.items);
      setTotal(data.totalElements);
      setPageSize(data.pageSize);
    } catch (error) {
      showToast(error instanceof Error ? error.message : "Không thể tải phiếu xuất kho", "error");
    } finally {
      setLoading(false);
    }
  }, [keyword, page, showToast, status]);

  useEffect(() => { void load(); }, [load]);

  async function changeStatus(issue: StockIssue, next: StockIssueStatus) {
    try {
      const updated = await updateStockIssueStatus(issue.id, next);
      setItems((current) => current.map((item) => item.id === issue.id ? updated : item));
      setSelected(updated);
      showToast(next === "CONFIRMED" ? "Đã xác nhận xuất kho" : "Đã hủy phiếu xuất", "success");
    } catch (error) {
      showToast(error instanceof Error ? error.message : "Không thể cập nhật phiếu xuất", "error");
    }
  }

  const columns: TableColumn<StockIssue>[] = useMemo(() => [
    { key: "code", label: "Mã phiếu", render: (value) => <strong>{String(value)}</strong> },
    { key: "issueDate", label: "Ngày xuất", render: (value) => formatDateTime(String(value)) },
    { key: "reason", label: "Lý do" },
    { key: "totalQuantity", label: "Số lượng", align: "right", render: (value) => formatNumber(Number(value)) },
    { key: "status", label: "Trạng thái", render: (value) => {
      const current = value as StockIssueStatus;
      return <span className={`${styles.status} ${STATUS_COLOR[current]}`}>{STATUS_LABEL[current]}</span>;
    } },
    { key: "createdByName", label: "Người lập" },
    { key: "actions", label: "", align: "right", render: (_, row) => (
      <Button size="sm" variant="ghost" onClick={() => setSelected(row)}>Chi tiết</Button>
    ) },
  ], []);

  return (
    <div className={styles.container}>
      <div className={styles.header}>
        <div>
          <h1 className={styles.title}>Phiếu xuất kho</h1>
          <p className={styles.subtitle}>Theo dõi và ghi nhận các giao dịch xuất hàng</p>
        </div>
        {canCreate && <Button icon="fi fi-rr-plus" onClick={() => setShowCreate(true)}>Tạo phiếu xuất</Button>}
      </div>

      <Card>
        <CardHeader title="Danh sách phiếu xuất" />
        <CardBody>
          <div className={styles.filters}>
            <SearchBox value={keyword} onChange={(event) => { setKeyword(event.target.value); setPage(1); }} onClear={() => { setKeyword(""); setPage(1); }} placeholder="Tìm mã phiếu, lý do..." />
            <Select value={status} onChange={(event) => { setStatus(event.target.value as StockIssueStatus | ""); setPage(1); }} options={[{ value: "DRAFT", label: "Nháp" }, { value: "CONFIRMED", label: "Đã xác nhận" }, { value: "CANCELLED", label: "Đã hủy" }]} placeholder="Tất cả trạng thái" />
          </div>
          {loading ? <div className={styles.empty}>Đang tải...</div> : items.length === 0 ? <div className={styles.empty}>Chưa có phiếu xuất kho</div> : <Table columns={columns} data={items} rowKey="id" />}
          <Pagination pagination={{ page, pageSize, total }} onPageChange={setPage} />
        </CardBody>
      </Card>

      <Modal isOpen={showCreate} onClose={() => setShowCreate(false)} title="Tạo phiếu xuất kho" size="xl">
        <StockIssueForm onClose={() => setShowCreate(false)} onCreated={async () => { setShowCreate(false); setPage(1); await load(); }} />
      </Modal>

      <Modal isOpen={Boolean(selected)} onClose={() => setSelected(null)} title={selected ? `Chi tiết ${selected.code}` : "Chi tiết phiếu xuất"} size="lg">
        {selected && <div className={`${styles.detail} ${styles.printable}`}>
          <div className={styles.detailGrid}><span>Lý do<strong>{selected.reason}</strong></span><span>Ngày xuất<strong>{formatDateTime(selected.issueDate)}</strong></span><span>Người nhận<strong>{selected.recipientName || "—"}</strong></span><span>Bộ phận<strong>{selected.recipientDepartment || "—"}</strong></span><span>Mã tham chiếu<strong>{selected.referenceCode || "—"}</strong></span><span>Người lập<strong>{selected.createdByName}</strong></span><span>Trạng thái<strong className={`${styles.status} ${STATUS_COLOR[selected.status]}`}>{STATUS_LABEL[selected.status]}</strong></span></div>
          <div className={styles.detailList}>{selected.details.map((detail) => <div className={styles.detailRow} key={detail.id}><span>{detail.productName} · {detail.sku}</span><strong>{formatNumber(detail.quantity)}</strong></div>)}</div>
          {selected.note && <p className={styles.note}>Ghi chú: {selected.note}</p>}
          <div className={styles.audit}><strong>Lịch sử thao tác</strong>{(selected.auditLogs ?? []).map((log) => <div className={styles.auditRow} key={log.id}><span>{log.note}</span><small>{log.createdByName} · {formatDateTime(log.createdAt)}</small></div>)}</div>
          <div className={styles.actions}><Button type="button" variant="secondary" onClick={() => window.print()}>In phiếu</Button>{canConfirm && selected.status === "DRAFT" && <><Button variant="danger" onClick={() => void changeStatus(selected, "CANCELLED")}>Hủy phiếu</Button><Button onClick={() => void changeStatus(selected, "CONFIRMED")}>Xác nhận xuất kho</Button></>}</div>
        </div>}
      </Modal>
    </div>
  );
}

function StockIssueForm({ onClose, onCreated }: { onClose: () => void; onCreated: () => Promise<void> }) {
  const { showToast } = useToast();
  const [variants, setVariants] = useState<ProductVariantDetailResponseDto[]>([]);
  const [issueDate, setIssueDate] = useState(localDateTime());
  const [reason, setReason] = useState("Bán hàng");
  const [recipientName, setRecipientName] = useState("");
  const [recipientDepartment, setRecipientDepartment] = useState("");
  const [referenceCode, setReferenceCode] = useState("");
  const [note, setNote] = useState("");
  const [details, setDetails] = useState([{ variantId: "", quantity: "" }]);
  const [saving, setSaving] = useState(false);

  useEffect(() => { getAllVariantsPage().then(setVariants).catch(() => showToast("Không thể tải danh sách sản phẩm", "error")); }, [showToast]);

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    const validDetails = details.filter((item) => item.variantId && Number(item.quantity) > 0);
    if (!reason.trim() || validDetails.length === 0) { showToast("Vui lòng nhập lý do và ít nhất một sản phẩm", "error"); return; }
    try {
      setSaving(true);
      await createStockIssue({ issueDate: `${issueDate}:00`, reason: reason.trim(), recipientName: recipientName.trim() || undefined, recipientDepartment: recipientDepartment.trim() || undefined, referenceCode: referenceCode.trim() || undefined, note: note.trim() || undefined, details: validDetails.map((item) => ({ variantId: Number(item.variantId), quantity: Number(item.quantity) })) });
      showToast("Tạo phiếu xuất thành công", "success");
      await onCreated();
    } catch (error) { showToast(error instanceof Error ? error.message : "Không thể tạo phiếu xuất", "error"); } finally { setSaving(false); }
  }

  return <form className={styles.form} onSubmit={submit}>
    <div className={styles.formRow}><Input label="Ngày xuất" type="datetime-local" value={issueDate} onChange={(event) => setIssueDate(event.target.value)} required /><Select label="Lý do" value={reason} onChange={(event) => setReason(event.target.value)} options={[{ value: "Bán hàng", label: "Bán hàng" }, { value: "Chuyển kho", label: "Chuyển kho" }, { value: "Hàng hỏng", label: "Hàng hỏng" }, { value: "Điều chỉnh", label: "Điều chỉnh" }]} /></div>
    <div className={styles.formRow}><Input label="Người nhận" value={recipientName} onChange={(event) => setRecipientName(event.target.value)} placeholder="Tên người nhận hoặc khách hàng" /><Input label="Bộ phận nhận" value={recipientDepartment} onChange={(event) => setRecipientDepartment(event.target.value)} placeholder="Bộ phận/cửa hàng" /></div>
    <Input label="Mã tham chiếu" value={referenceCode} onChange={(event) => setReferenceCode(event.target.value)} placeholder="Mã đơn hàng, vận đơn hoặc chứng từ" />
    <Input label="Ghi chú" value={note} onChange={(event) => setNote(event.target.value)} placeholder="Thông tin bổ sung" />
    <div className={styles.lines}><div className={styles.linesHeader}><strong>Sản phẩm xuất</strong><Button type="button" size="sm" variant="ghost" onClick={() => setDetails([...details, { variantId: "", quantity: "" }])}>Thêm dòng</Button></div>{details.map((detail, index) => <div className={styles.line} key={index}><Select value={detail.variantId} onChange={(event) => setDetails(details.map((item, i) => i === index ? { ...item, variantId: event.target.value } : item))} options={variants.map((variant) => ({ value: String(variant.variantId), label: `${variantLabel(variant)} · Tồn ${variant.quantityOnHand}` }))} placeholder="Chọn sản phẩm" /><Input type="number" min="1" value={detail.quantity} onChange={(event) => setDetails(details.map((item, i) => i === index ? { ...item, quantity: event.target.value } : item))} placeholder="Số lượng" /><button type="button" className={styles.remove} onClick={() => setDetails(details.filter((_, i) => i !== index))} aria-label="Xóa dòng"><i className="fi fi-rr-trash" /></button></div>)}</div>
    <div className={styles.actions}><Button type="button" variant="secondary" onClick={onClose}>Đóng</Button><Button type="submit" loading={saving}>Lưu phiếu</Button></div>
  </form>;
}
