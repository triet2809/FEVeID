import { Link } from "react-router";
import {
  landingContent as content,
  landingContact as contact,
} from "./landingContent";
import styles from "./landing.module.css";

export function LandingFooter() {
  const section = content.contact;
  const year = new Intl.DateTimeFormat("vi-VN", {
    year: "numeric",
    timeZone: "Asia/Ho_Chi_Minh",
  }).format(new Date());
  return (
    <footer id="lien-he" className={styles.footer}>
      <div className={styles.container}>
        <div className={styles.contactGrid}>
          <div>
            <p className={styles.eyebrow}>{section.label}</p>
            <h2>{section.title}</h2>
          </div>
          <dl className={styles.contactDetails}>
            <div>
              <dt>{section.emailLabel}</dt>
              <dd>
                {contact.email ? (
                  <a href={`mailto:${contact.email}`}>{contact.email}</a>
                ) : (
                  section.pending
                )}
              </dd>
            </div>
            <div>
              <dt>{section.fanpageLabel}</dt>
              <dd>
                {contact.fanpage ? (
                  <a href={contact.fanpage.href}>{contact.fanpage.label}</a>
                ) : (
                  section.pending
                )}
              </dd>
            </div>
            <div>
              <dt>{section.addressLabel}</dt>
              <dd>{contact.address ?? section.pending}</dd>
            </div>
          </dl>
        </div>
        {contact.socials.length > 0 && (
          <nav className={styles.socials} aria-label={section.socialLabel}>
            {contact.socials.map((social) => (
              <a href={social.href} key={social.href}>
                {social.label}
              </a>
            ))}
          </nav>
        )}
        <div className={styles.footerBottom}>
          <Link className={styles.brand} to="/">
            {content.brand}
          </Link>
          <span>
            © {year} {section.copyright}
          </span>
          <Link to={content.eventsLink.href}>{content.eventsLink.label}</Link>
          <a href="#dau-trang">{section.backToTop}</a>
        </div>
      </div>
    </footer>
  );
}
