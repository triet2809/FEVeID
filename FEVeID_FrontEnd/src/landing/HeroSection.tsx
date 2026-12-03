import { Link } from "react-router";
import { landingContent as content } from "./landingContent";
import styles from "./landing.module.css";

export function HeroSection() {
  const hero = content.hero;
  return (
    <section className={styles.hero} aria-labelledby="hero-title">
      <div className={styles.heroMain}>
        <div className={styles.heroCopy}>
          <p className={styles.eyebrow}>{content.brandDescription}</p>
          <h1 id="hero-title">
            {hero.title}
            <br />
            <span>{hero.titleAccent}</span>
          </h1>
          <p className={styles.heroDescription}>{hero.description}</p>
          <div className={styles.actions}>
            <Link className={styles.primaryButton} to="/events">
              {hero.primary}
            </Link>
            <Link className={styles.secondaryButton} to="/recruitment">
              {hero.secondary}
            </Link>
          </div>
          <a className={styles.heroScroll} href="#gioi-thieu">
            {hero.scroll}
          </a>
        </div>
        <figure className={styles.heroFigure}>
          <img
            src={hero.image}
            alt={hero.imageAlt}
            width={960}
            height={1000}
            fetchPriority="high"
          />
          <div className={styles.heroImageText} aria-hidden="true">
            <span>{hero.backdrop}</span>
            <strong>{hero.backstage}</strong>
          </div>
          <figcaption>{hero.imageCaption}</figcaption>
        </figure>
      </div>
      <div className={styles.heroStrap}>
        <span>{content.brand}</span>
        <p>{hero.label}</p>
      </div>
    </section>
  );
}
