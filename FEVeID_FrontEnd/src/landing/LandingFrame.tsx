import { useEffect, type CSSProperties, type ReactNode } from "react";
import { MotionConfig, useReducedMotion } from "motion/react";
import { useLocation } from "react-router";
import { appTheme } from "../theme";
import { landingContent as content } from "./landingContent";
import styles from "./landing.module.css";

export function LandingFrame({ children }: { children: ReactNode }) {
  const location = useLocation();
  const reduced = useReducedMotion();
  useEffect(() => {
    if (!location.hash) {
      window.scrollTo({ top: 0, behavior: "instant" });
      return;
    }
    const frame = requestAnimationFrame(() => {
      document
        .getElementById(location.hash.slice(1))
        ?.scrollIntoView({ behavior: reduced ? "instant" : "smooth" });
    });
    return () => cancelAnimationFrame(frame);
  }, [location.key, location.hash, reduced]);
  const theme = {
    "--landing-primary": appTheme.token?.colorPrimary,
    "--landing-font": appTheme.token?.fontFamily,
  } as CSSProperties;
  return (
    <MotionConfig reducedMotion="user">
      <div id="dau-trang" className={styles.site} style={theme}>
        <a className={styles.skipLink} href="#noi-dung">
          {content.skipLink}
        </a>
        {children}
      </div>
    </MotionConfig>
  );
}
