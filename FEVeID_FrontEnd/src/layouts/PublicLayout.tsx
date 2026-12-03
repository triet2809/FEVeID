import { Outlet } from "react-router";
import { LandingFrame } from "../landing/LandingFrame";
import { LandingHeader } from "../landing/LandingHeader";
import { LandingFooter } from "../landing/LandingFooter";
import styles from "../landing/landing.module.css";

// Khách và thành viên dùng chung khung công khai, không có RequireAuth.
export function PublicLayout() {
  return (
    <LandingFrame>
      <LandingHeader />
      <main id="noi-dung" tabIndex={-1} className={styles.publicMain}>
        <div className="page">
          <Outlet />
        </div>
      </main>
      <LandingFooter />
    </LandingFrame>
  );
}
