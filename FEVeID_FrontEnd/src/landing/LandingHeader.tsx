import { useRef, useState } from "react";
import { Link, useLocation } from "react-router";
import { useMe } from "../auth/useMe";
import { landingContent as content } from "./landingContent";
import styles from "./landing.module.css";

export function LandingHeader() {
  const me = useMe();
  const location = useLocation();
  const [open, setOpen] = useState(false);
  const toggle = useRef<HTMLButtonElement>(null);
  return (
    <header
      className={styles.header}
      onKeyDown={(event) => {
        if (event.key === "Escape" && open) {
          setOpen(false);
          toggle.current?.focus();
        }
      }}
    >
      <div className={styles.headerInner}>
        {/* Thay logo chữ tại đây khi có logo chính thức. */}
        <Link className={styles.brand} to="/" onClick={() => setOpen(false)}>
          {content.brand}
        </Link>
        <button
          className={styles.menuToggle}
          type="button"
          ref={toggle}
          aria-expanded={open}
          aria-controls="landing-navigation"
          aria-label={open ? content.closeMenu : content.openMenu}
          onClick={() => setOpen(!open)}
        >
          <span aria-hidden="true">{open ? "×" : "☰"}</span>
        </button>
        <nav
          id="landing-navigation"
          aria-label={content.navigationLabel}
          className={`${styles.navigation} ${open ? styles.navigationOpen : ""}`}
        >
          {content.nav.map((item) => (
            <Link key={item.href} to={item.href} onClick={() => setOpen(false)}>
              {item.label}
            </Link>
          ))}
          <Link
            className={styles.scheduleLink}
            to={content.eventsLink.href}
            onClick={() => setOpen(false)}
          >
            {content.eventsLink.label}
          </Link>
        </nav>
        <div className={styles.headerAction}>
          {me.isPending ? (
            <span
              className={styles.sessionSkeleton}
              role="status"
              aria-label={content.checkingSession}
            />
          ) : (
            <Link
              className={styles.smallButton}
              to={me.isSuccess ? "/app" : "/login"}
              state={
                me.isSuccess
                  ? undefined
                  : {
                      from: location.pathname + location.search + location.hash,
                    }
              }
              onClick={() => setOpen(false)}
            >
              {me.isSuccess ? content.memberArea : content.login}
            </Link>
          )}
        </div>
      </div>
    </header>
  );
}
