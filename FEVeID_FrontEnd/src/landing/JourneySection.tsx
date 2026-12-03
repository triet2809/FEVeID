import { landingContent as content } from "./landingContent";
import styles from "./landing.module.css";

export function JourneySection() {
  const journey = content.journey;
  return (
    <section
      className={`${styles.section} ${styles.journey}`}
      aria-labelledby="journey-title"
    >
      <div className={`${styles.container} ${styles.journeyGrid}`}>
        <div>
          <p className={styles.eyebrow}>{journey.label}</p>
          <h2 id="journey-title">{journey.title}</h2>
          <p>{journey.description}</p>
        </div>
        <ol className={styles.steps}>
          {journey.steps.map((step, index) => (
            <li key={step.title}>
              <span className={styles.stepNumber} aria-hidden="true">
                {String(index + 1).padStart(2, "0")}
              </span>
              <div>
                <h3>{step.title}</h3>
                <p>{step.description}</p>
              </div>
            </li>
          ))}
        </ol>
      </div>
    </section>
  );
}
