import {
  landingContent as content,
  landingTestimonials,
} from "./landingContent";
import styles from "./landing.module.css";

export function TestimonialsSection() {
  const section = content.testimonials;
  return (
    <section
      className={`${styles.section} ${styles.testimonials}`}
      aria-labelledby="testimonials-title"
    >
      <div className={styles.container}>
        <p className={styles.eyebrow}>{section.label}</p>
        <h2 id="testimonials-title">{section.title}</h2>
        {landingTestimonials.length ? (
          <div className={styles.quotes}>
            {landingTestimonials.map((item) => (
              <figure key={item.name}>
                <blockquote>
                  <p>{item.quote}</p>
                </blockquote>
                <figcaption>
                  {item.name}
                  <span>{item.role}</span>
                </figcaption>
              </figure>
            ))}
          </div>
        ) : (
          <p>{section.pending}</p>
        )}
      </div>
    </section>
  );
}
