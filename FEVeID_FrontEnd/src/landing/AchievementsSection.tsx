import {
  landingContent as content,
  landingAchievements,
} from "./landingContent";
import { Reveal } from "./LandingUi";
import styles from "./landing.module.css";

export function AchievementsSection() {
  const section = content.achievements;
  return (
    <section className={styles.section} aria-labelledby="achievements-title">
      <Reveal className={`${styles.container} ${styles.achievementGrid}`}>
        <div>
          <p className={styles.eyebrow}>{section.label}</p>
          <h2 id="achievements-title">{section.title}</h2>
          {landingAchievements.length ? (
            <ul className={styles.achievementList}>
              {landingAchievements.map((item) => (
                <li key={item.title}>
                  <h3>{item.title}</h3>
                  <p>{item.description}</p>
                </li>
              ))}
            </ul>
          ) : (
            <p>{section.pending}</p>
          )}
        </div>
        <img
          className={styles.achievementImage}
          src={section.image}
          alt={section.imageAlt}
          loading="lazy"
          width={800}
          height={600}
        />
      </Reveal>
    </section>
  );
}
