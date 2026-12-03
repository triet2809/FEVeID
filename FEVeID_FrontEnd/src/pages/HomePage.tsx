import { LandingFrame } from "../landing/LandingFrame";
import { LandingHeader } from "../landing/LandingHeader";
import { HeroSection } from "../landing/HeroSection";
import { AboutSection } from "../landing/AboutSection";
import { JourneySection } from "../landing/JourneySection";
import { DepartmentsSection } from "../landing/DepartmentsSection";
import { AchievementsSection } from "../landing/AchievementsSection";
import { EventsSection } from "../landing/EventsSection";
import { TestimonialsSection } from "../landing/TestimonialsSection";
import { RecruitmentCta } from "../landing/RecruitmentCta";
import { LandingFooter } from "../landing/LandingFooter";

export function HomePage() {
  return (
    <LandingFrame>
      <LandingHeader />
      <main id="noi-dung" tabIndex={-1}>
        <HeroSection />
        <AboutSection />
        <JourneySection />
        <DepartmentsSection />
        <AchievementsSection />
        <EventsSection />
        <TestimonialsSection />
        <RecruitmentCta />
      </main>
      <LandingFooter />
    </LandingFrame>
  );
}
