import { useState, useEffect, type FormEvent } from "react";
import { useNavigate } from "react-router-dom";
import { Input } from "../../components/Input/Input";
import { Button } from "../../components/Button/Button";
import { ROUTES } from "../../constants/routes";
import { login, isAuthenticated } from "../../services/auth";
import { ApiError } from "../../services/api";
import { formatDateTime } from "../../utils/formatters";
import { useToast } from "../../components/Toast/ToastContext";
import styles from "./Login.module.css";

// Trang đăng nhập
export function Login() {
  const navigate = useNavigate();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const { showToast } = useToast();

  useEffect(() => {
    if (isAuthenticated()) {
      navigate(ROUTES.DASHBOARD, { replace: true });
    }
  }, [navigate]);

  // Xử lý submit
  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!username.trim() || !password.trim()) {
      showToast("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu", "warning");
      return;
    }
    setLoading(true);
    try {
      await login(username, password);
      navigate(ROUTES.DASHBOARD);
    } catch (err: unknown) {
      let errorMessage = "Đăng nhập thất bại. Vui lòng thử lại!";

      if (err instanceof ApiError) {
        const msg = (err.message || "").toLowerCase();
        const errData = err.data as Record<string, unknown> | undefined;
        const innerData = (
          errData?.data && typeof errData.data === "object"
            ? errData.data
            : errData
        ) as Record<string, unknown> | undefined;

        const dataStatusCode = errData?.statusCode;
        const code = typeof dataStatusCode === "number" ? dataStatusCode : err.status;
        const errorCode = innerData?.errorCode || errData?.errorCode;
        const isLockedFlag = innerData?.locked ?? errData?.locked;

        if (
          code === 423 ||
          errorCode === "ACCOUNT_LOCKED" ||
          isLockedFlag === true ||
          msg.includes("account is temporarily locked") ||
          msg.includes("temporarily locked")
        ) {
          const expirationRaw =
            typeof innerData?.lockoutExpiration === "string"
              ? innerData.lockoutExpiration
              : undefined;
          const unlockTime = expirationRaw ? formatDateTime(expirationRaw) : null;

          if (unlockTime) {
            errorMessage = `Tài khoản bị tạm khóa. Thời gian mở khóa: ${unlockTime}`;
          } else {
            const remMin =
              typeof innerData?.remainingMinutes === "number"
                ? innerData.remainingMinutes
                : typeof innerData?.remainingSeconds === "number"
                ? Math.ceil(innerData.remainingSeconds / 60)
                : null;
            errorMessage = remMin
              ? `Tài khoản bị tạm khóa. Vui lòng thử lại sau ${remMin} phút`
              : "Tài khoản bị tạm khóa. Vui lòng thử lại sau";
          }
        } else if (
          msg.includes("account is inactive") ||
          msg.includes("inactive") ||
          msg.includes("chưa được mở khóa")
        ) {
          errorMessage = "Tài khoản chưa được mở khóa";
        } else if (
          code === 401 ||
          msg.includes("wrong username or password") ||
          msg.includes("bad credentials") ||
          msg.includes("sai tài khoản") ||
          msg.includes("mật khẩu")
        ) {
          errorMessage = "Sai tài khoản hoặc mật khẩu";
        } else if (err.message && !err.message.startsWith("HTTP error")) {
          errorMessage = err.message;
        } else {
          errorMessage = "Máy chủ gặp lỗi";
        }
      } else if (err instanceof Error) {
        errorMessage = err.message;
      }
      showToast(errorMessage, "error");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className={styles.page}>
      <div className={styles.card}>
        <div className={styles.header}>
          <div className={styles.brandRow}>
            <div className={styles.brandIcon}>
              <i className="fi fi-rr-shirt" />
            </div>
            <span className={styles.brandName}>Clothing Inventory</span>
          </div>
          <h1 className={styles.title}>Đăng nhập</h1>
          <p className={styles.subtitle}>
            Nhập thông tin tài khoản để tiếp tục
          </p>
        </div>

        <form className={styles.form} onSubmit={handleSubmit}>
          <Input
            id="login-username"
            label="Tên đăng nhập"
            icon="fi fi-rr-user"
            placeholder="Nhập tên đăng nhập..."
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoComplete="username"
            autoFocus
          />

          <Input
            id="login-password"
            label="Mật khẩu"
            icon="fi fi-rr-lock"
            type="password"
            placeholder="Nhập mật khẩu..."
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
          />

          <Button
            id="login-submit"
            type="submit"
            size="md"
            loading={loading}
            style={{ width: "100%", height: 42 }}
          >
            Đăng nhập
          </Button>
        </form>
      </div>
    </div>
  );
}
