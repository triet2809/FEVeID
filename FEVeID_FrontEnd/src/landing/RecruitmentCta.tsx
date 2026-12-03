import { Link } from "react-router";
import { useOpenRound } from "../recruitment/recruitmentQueries";
import { formatDateTime } from "../lib/time";
import { landingContent as content, landingContact } from "./landingContent";
import { DataMessage, LoadingCards } from "./LandingUi";
import styles from "./landing.module.css";

export function RecruitmentCta() {
  const query = useOpenRound();
  const section = content.recruitment;
  const round = query.data;
  return (
    <section
      id="tuyen-ctv"
      className={`${styles.section} ${styles.recruitment}`}
      aria-labelledby="recruitment-title"
    >
      <div className={`${styles.container} ${styles.recruitmentGrid}`}>
        <div>
          <p className={styles.eyebrow}>{section.label}</p>
          <h2 id="recruitment-title">{section.title}</h2>
          <p>{section.description}</p>
        </div>
        <div className={styles.round}>
          {query.isPending ? (
            <LoadingCards label={section.loading} count={1} />
          ) : query.isError ? (
            <DataMessage
              isError
              retry={() => {
                void query.refetch();
              }}
            >
              {section.error}
            </DataMessage>
          ) : round ? (
            <>
              <h3>{round.name}</h3>
              <p>
                {section.opens}{" "}
                <time dateTime={round.opensAt}>
                  {formatDateTime(round.opensAt)}
                </time>{" "}
                {section.closes}{" "}
                <time dateTime={round.closesAt}>
                  {formatDateTime(round.closesAt)}
                </time>
              </p>
              <p className={styles.roundLabel}>{section.departments}</p>
              {round.departments.length ? (
                <ul className={styles.roundDepartments}>
                  {round.departments.map((department) => (
                    <li key={department.id}>{department.name}</li>
                  ))}
                </ul>
              ) : (
                <p>{section.noDepartments}</p>
              )}
              {!round.accepting && <p>{section.notAccepting}</p>}
              <Link className={styles.primaryButton} to="/recruitment">
                {round.accepting ? section.apply : section.view}
              </Link>
            </>
          ) : (
            <>
              <p className={styles.roundEmpty}>{section.empty}</p>
              {landingContact.fanpage && (
                <a
                  className={styles.primaryButton}
                  href={landingContact.fanpage.href}
                >
                  {landingContact.fanpage.label}
                </a>
              )}
            </>
          )}
        </div>
      </div>
    </section>
  );
}
