import { useDepartments } from "../notifications/notificationQueries";
import { landingContent as content, departmentImages } from "./landingContent";
import { DataMessage, LandingImage, LoadingCards } from "./LandingUi";
import styles from "./landing.module.css";

export function DepartmentsSection() {
  const query = useDepartments(true);
  const section = content.departments;
  return (
    <section
      id="cac-ban"
      className={`${styles.section} ${styles.softSection}`}
      aria-labelledby="departments-title"
    >
      <div className={styles.container}>
        <div className={styles.sectionHeading}>
          <div>
            <p className={styles.eyebrow}>{section.label}</p>
            <h2 id="departments-title">{section.title}</h2>
          </div>
          <p>{section.description}</p>
        </div>
        {query.isPending ? (
          <LoadingCards label={section.loading} />
        ) : query.isError ? (
          <DataMessage
            isError
            retry={() => {
              void query.refetch();
            }}
          >
            {section.error}
          </DataMessage>
        ) : query.data.length === 0 ? (
          <DataMessage>{section.empty}</DataMessage>
        ) : (
          <div className={styles.departmentGrid}>
            {query.data.map((department) => (
              <article className={styles.department} key={department.id}>
                <LandingImage
                  src={
                    departmentImages[department.name] ?? section.defaultImage
                  }
                  fallback={section.defaultImage}
                  alt=""
                />
                <h3>{department.name}</h3>
                <p>{department.description || section.fallbackDescription}</p>
              </article>
            ))}
          </div>
        )}
      </div>
    </section>
  );
}
