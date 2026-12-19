import LegalPage, { Contact, Section } from './LegalPage';

export default function PrivacyPage() {
  return (
    <LegalPage title="Privacy Policy" updated="19 December 2026">
      <Section title="What we collect">
        <ul>
          <li>Account details: name, email, phone (optional), city and state.</li>
          <li>Pet profiles and health information you or your veterinarian add: records, prescriptions, reminders and lab reports.</li>
          <li>Bookings, orders, adoption applications, listings, posts and reports you submit.</li>
          <li>Security logs: sign-in events, IP address and important actions, kept to protect accounts and investigate misuse.</li>
        </ul>
      </Section>
      <Section title="How we use it">
        To run the service: book appointments, share records with the providers you choose, send reminders and notifications,
        show alerts for your state, verify professionals, moderate content and keep the platform secure. We do not sell your data
        and we do not show third-party advertising.
      </Section>
      <Section title="Who can see your information">
        <ul>
          <li>Your pets' health data: you, veterinarians you have booked, and labs or pharmacies you order from (for that booking or order).</li>
          <li>Platform administrators, only when needed for support or safety. Access to another person's pet data is logged.</li>
          <li>Public: only what you publish yourself, such as community posts, listings and lost-and-found posts.</li>
        </ul>
      </Section>
      <Section title="Cookies and storage">
        PawCare keeps your sign-in session in your browser's local storage. We do not use advertising or tracking cookies.
        Links to news articles open external websites with their own privacy policies.
      </Section>
      <Section title="Where data is stored">
        Data is stored with the cloud hosting and database providers used by the operator of this service, and email is sent
        through an email delivery provider.
      </Section>
      <Section title="Your choices">
        You can edit your profile, change notification preferences and deactivate your account from My profile. To request a copy
        or deletion of your data, contact <Contact />.
      </Section>
    </LegalPage>
  );
}
