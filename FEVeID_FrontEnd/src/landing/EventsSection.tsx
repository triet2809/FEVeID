import { Link } from "react-router";
import { usePublicEvents } from "../registrations/registrationQueries";
import { bannerThumb, STATUS_TAGS } from "../events/eventLabels";
import { formatDateTime } from "../lib/time";
import { formatPrice } from "../lib/money";
import { landingContent as content } from "./landingContent";
import { DataMessage, LandingImage, LoadingCards } from "./LandingUi";
import styles from "./landing.module.css";

export function EventsSection() {
  const upcoming = usePublicEvents({ status: "UPCOMING" });
  const ongoing = usePublicEvents({ status: "ONGOING" });
  const completed = usePublicEvents({ status: "COMPLETED" });
  const queries = [upcoming, ongoing, completed];
  const section = content.events;
  // Member thấy cả sự kiện nội bộ từ API; landing chỉ giới thiệu sự kiện công khai.
  const publicOnly = (events: typeof upcoming.data) =>
    (events ?? []).filter((event) => event.visibility === "PUBLIC");
  const current = [
    ...publicOnly(ongoing.data),
    ...publicOnly(upcoming.data),
  ].sort((a, b) => a.startsAt.localeCompare(b.startsAt));
  const past = publicOnly(completed.data).sort((a, b) =>
    b.startsAt.localeCompare(a.startsAt),
  );
  const events = [
    ...new Map(
      [...current, ...past].map((event) => [event.id, event]),
    ).values(),
  ].slice(0, 6);
  const pending = queries.some((query) => query.isPending);
  const failed = queries.some((query) => query.isError);
  const retry = () => {
    queries.forEach((query) => {
      void query.refetch();
    });
  };
  return (
    <section
      id="su-kien"
      className={`${styles.section} ${styles.softSection}`}
      aria-labelledby="events-title"
    >
      <div className={styles.container}>
        <div className={styles.sectionHeading}>
          <div>
            <p className={styles.eyebrow}>{section.label}</p>
            <h2 id="events-title">{section.title}</h2>
            <p>{section.description}</p>
          </div>
          <Link className={styles.inlineLink} to="/events">
            {section.all}
          </Link>
        </div>
        {pending ? (
          <LoadingCards label={section.loading} />
        ) : (
          <>
            {failed && (
              <DataMessage isError retry={retry}>
                {events.length ? section.partialError : section.error}
              </DataMessage>
            )}
            {!failed && events.length === 0 && (
              <DataMessage>{section.empty}</DataMessage>
            )}
            <div className={styles.eventGrid}>
              {events.map((event) => (
                <article key={event.id} className={styles.event}>
                  <Link
                    to={`/events/${event.id}`}
                    className={styles.eventImageLink}
                    aria-label={event.name}
                    tabIndex={-1}
                  >
                    <LandingImage
                      src={
                        event.bannerUrl
                          ? bannerThumb(event.bannerUrl, 800)
                          : section.fallbackImage
                      }
                      fallback={section.fallbackImage}
                      alt=""
                      width={800}
                      height={500}
                    />
                  </Link>
                  <div className={styles.eventMeta}>
                    <span>{STATUS_TAGS[event.status].label}</span>
                    <span>{formatPrice(event.price)}</span>
                  </div>
                  <h3>
                    <Link to={`/events/${event.id}`}>{event.name}</Link>
                  </h3>
                  <p>
                    <time dateTime={event.startsAt}>
                      {formatDateTime(event.startsAt)}
                    </time>
                  </p>
                  <p>{event.location || section.locationFallback}</p>
                  <p className={styles.registrationState}>
                    {event.registrationOpen
                      ? section.registrationOpen
                      : section.registrationClosed}
                  </p>
                  <Link
                    className={styles.inlineLink}
                    to={`/events/${event.id}`}
                    aria-label={`${section.detail}: ${event.name}`}
                  >
                    {section.detail}
                  </Link>
                </article>
              ))}
            </div>
          </>
        )}
      </div>
    </section>
  );
}
