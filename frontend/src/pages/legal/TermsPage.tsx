import LegalPage, { Contact, Section } from './LegalPage';

export default function TermsPage() {
  return (
    <LegalPage title="Terms of Use" updated="19 December 2026">
      <Section title="1. About PawCare">
        PawCare is an online platform that helps pet owners find veterinarians, clinics, laboratories, pharmacies, adoption
        organisations and pet-care services, and keep their pets' health records. PawCare does not itself provide veterinary
        care. Care is provided by independent professionals and organisations listed on the platform.
      </Section>
      <Section title="2. Not a substitute for veterinary advice">
        Articles, community posts, disease alerts and news items are general information only. Always consult a qualified
        veterinarian about your animal. In an emergency, contact the nearest 24x7 veterinary hospital directly.
      </Section>
      <Section title="3. Your account">
        Keep your password secret and give accurate information. You are responsible for activity under your account. We may
        suspend accounts that break these terms or put animals or people at risk.
      </Section>
      <Section title="4. Professionals and organisations">
        Doctors and organisations must provide genuine registration or licence details. Verification by PawCare is a basic check
        and is not a guarantee of quality. Listed providers are responsible for the services they offer, their fees and their
        compliance with the law.
      </Section>
      <Section title="5. Marketplace, adoption and community rules">
        <ul>
          <li>Only permitted domestic animals may be listed. Wild, protected or exotic species are not allowed.</li>
          <li>Listings are moderated and may be rejected or removed. Sellers must follow all laws that apply to them.</li>
          <li>No abusive, misleading, illegal or spam content. Report anything that breaks these rules.</li>
        </ul>
      </Section>
      <Section title="6. Disease alerts and news">
        Reviewed alerts show their verification status and sources. Items marked "In the news - not verified" are collected
        automatically from public news sources and have not been checked by PawCare. Follow official advisories.
      </Section>
      <Section title="7. Availability and liability">
        The service is provided "as is" and may change or be unavailable at times. To the extent permitted by law, PawCare is not
        liable for the acts of independent providers or for decisions made using information on the platform.
      </Section>
      <Section title="8. Contact">Questions about these terms: <Contact />.</Section>
    </LegalPage>
  );
}
