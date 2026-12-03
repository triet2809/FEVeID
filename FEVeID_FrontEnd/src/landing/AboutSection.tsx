import { useEffect, useRef, useState } from "react";
import { animate, useInView, useReducedMotion } from "motion/react";
import { landingContent as content, landingStats } from "./landingContent";
import { ParallaxImage, Reveal } from "./LandingUi";
import styles from "./landing.module.css";

function StatValue({
  value,
  suffix = "",
}: {
  value: number | null;
  suffix?: string;
}) {
  const ref = useRef<HTMLSpanElement>(null);
  const inView = useInView(ref, { once: true });
  const reduced = useReducedMotion();
  const [display, setDisplay] = useState(value ?? 0);
  useEffect(() => {
    if (value === null || !inView || reduced) return;
    const animation = animate(0, value, {
      duration: 1.1,
      onUpdate: (latest) => setDisplay(Math.round(latest)),
    });
    return () => animation.stop();
  }, [value, inView, reduced]);
  return (
    <span
      ref={ref}
      className={value === null ? styles.statPending : styles.statValue}
    >
      {value === null ? (
        content.about.pendingValue
      ) : (
        <>
          <span aria-hidden="true">
            {(reduced ? value : display).toLocaleString("vi-VN")}
            {suffix}
          </span>
          <span className={styles.srOnly}>
            {value.toLocaleString("vi-VN")}
            {suffix}
          </span>
        </>
      )}
    </span>
  );
}

export function AboutSection() {
  const about = content.about;
  return (
    <section
      id="gioi-thieu"
      className={styles.section}
      aria-labelledby="about-title"
    >
      <div className={styles.container}>
        <Reveal className={styles.aboutGrid}>
          <figure className={styles.aboutFigure}>
            <ParallaxImage src={about.image} alt={about.imageAlt} />
            <figcaption>{about.caption}</figcaption>
          </figure>
          <div>
            <p className={styles.eyebrow}>{about.label}</p>
            <h2 id="about-title">{about.title}</h2>
            {about.paragraphs.map((paragraph) => (
              <p key={paragraph}>{paragraph}</p>
            ))}
          </div>
        </Reveal>
        <dl className={styles.stats}>
          {landingStats.map((stat) => (
            <div key={stat.label}>
              <dt>{stat.label}</dt>
              <dd>
                <StatValue value={stat.value} suffix={stat.suffix} />
              </dd>
            </div>
          ))}
        </dl>
        {landingStats.some((stat) => stat.value === null) && (
          <p className={styles.note}>{about.statsNote}</p>
        )}
      </div>
    </section>
  );
}
