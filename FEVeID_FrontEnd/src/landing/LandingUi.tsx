import { useRef, type ReactNode } from "react";
import {
  motion,
  useReducedMotion,
  useScroll,
  useTransform,
} from "motion/react";
import { landingContent as content } from "./landingContent";
import styles from "./landing.module.css";

export function Reveal({
  children,
  className,
}: {
  children: ReactNode;
  className?: string;
}) {
  const reduced = useReducedMotion();
  return (
    <motion.div
      className={className}
      initial={false}
      whileInView={reduced ? undefined : { y: [12, 0], opacity: [0.8, 1] }}
      viewport={{ once: true, amount: 0.15 }}
      transition={{ duration: 0.45 }}
    >
      {children}
    </motion.div>
  );
}

export function ParallaxImage({ src, alt }: { src: string; alt: string }) {
  const ref = useRef<HTMLDivElement>(null);
  const reduced = useReducedMotion();
  const { scrollYProgress } = useScroll({
    target: ref,
    offset: ["start end", "end start"],
  });
  const y = useTransform(scrollYProgress, [0, 1], [-10, 10]);
  return (
    <div ref={ref} className={styles.parallaxImage}>
      <motion.img
        src={src}
        alt={alt}
        width={800}
        height={600}
        loading="lazy"
        style={{ y: reduced ? 0 : y }}
      />
    </div>
  );
}

export function LandingImage({
  src,
  fallback,
  alt,
  width = 800,
  height = 600,
}: {
  src: string;
  fallback: string;
  alt: string;
  width?: number;
  height?: number;
}) {
  return (
    <img
      src={src}
      alt={alt}
      width={width}
      height={height}
      loading="lazy"
      onError={(event) => {
        if (event.currentTarget.getAttribute("src") !== fallback)
          event.currentTarget.src = fallback;
      }}
    />
  );
}

export function LoadingCards({
  label,
  count = 3,
}: {
  label: string;
  count?: number;
}) {
  return (
    <div role="status" aria-label={label} className={styles.cardGrid}>
      {Array.from({ length: count }, (_, index) => (
        <div key={index} className={styles.skeletonCard} aria-hidden="true">
          <div className={styles.skeletonImage} />
          <div className={styles.skeletonLine} />
          <div className={styles.skeletonLine} />
        </div>
      ))}
    </div>
  );
}

export function DataMessage({
  children,
  retry,
  isError = false,
}: {
  children: ReactNode;
  retry?: () => void;
  isError?: boolean;
}) {
  return (
    <div className={styles.dataMessage} role={isError ? "alert" : "status"}>
      <p>{children}</p>
      {retry && (
        <button className={styles.textButton} type="button" onClick={retry}>
          {content.retry}
        </button>
      )}
    </div>
  );
}
