# PawCare – Free Public Launch Guide

This guide puts PawCare on the internet for real users at no cost. The recommended setup is **Render** (app) + **Neon** (database) + **Brevo** (email) + **UptimeRobot** (keeps the app awake). Option B, a free Oracle Cloud VM, is further down and is always on.

> Free-tier limits change often and none of these services gives an uptime guarantee on its free plan. Limits and terms here are as understood in December 2026; check each provider's pricing page before relying on them. Once you have regular users, plan to move to a paid tier: Render Starter, or a small VPS, is enough for this app.

## What users get (launch mode)

Deployments use `SEED_MODE=launch`:
- **No fictional people, clinics, pets or alerts.** The demo login buttons are hidden.
- **The first admin account** is created from `ADMIN_EMAIL` / `ADMIN_PASSWORD`. It also holds the Disease Desk role.
- **Starter content:** 5 communities and 7 general-guidance articles, attributed to "PawCare Editorial Team".
- **Disease awareness from day one:** the automatic "In the news – not verified" feed fills the Health Alerts page within about a minute of start-up.
- **Real providers join themselves.** Their listings go live only after the admin verifies them (see "Onboarding real providers" below).

For a presentation with sample data, run the demo copy locally (`docker compose up`, which uses `SEED_MODE=demo`) rather than mixing fictional data into the public site.

---

## Option A – Render + Neon (about 30 minutes)

You need free accounts on GitHub, Neon, Render and Brevo, plus UptimeRobot or cron-job.org.

### 1. Put the code on GitHub
Create an **empty private repository** on github.com (no README), then:
```bash
cd ~/Downloads/pawcare-platform
git add -A
git commit -m "PawCare launch"
git branch -M main
git remote add origin https://github.com/<your-user>/pawcare-platform.git
git push -u origin main
```
`.gitignore` already excludes `.env`, `node_modules`, build output and backups.

### 2. Database – Neon
1. neon.tech → **New project** → region **AWS Asia Pacific (Singapore)**, the same area as the Render region. Choose Postgres 16 or newer.
2. **Connect** → turn **Connection pooling OFF** → copy the string `postgresql://…neon.tech/neondb?sslmode=require`.

### 3. Email – Brevo (password reset, reminders)
1. brevo.com → free account → **Senders, domains & dedicated IPs → Senders** → add and verify the address you will send from (e.g. `pawcare.support@gmail.com`, or one on your own domain).
2. **SMTP & API → API keys** → create a key.
3. You'll use the key as `BREVO_API_KEY` and the verified address as `MAIL_FROM`.
   PawCare uses Brevo's HTTP API rather than SMTP because free hosts may block outgoing SMTP ports. Brevo's free plan has a daily sending limit; check brevo.com/pricing. Without email, users cannot reset forgotten passwords.

### 4. App – Render
1. render.com → sign in with GitHub → **New → Blueprint** → choose the repo. Render reads `render.yaml`.
2. Fill in the values it asks for:

| Variable | Value |
|---|---|
| `DATABASE_URL` | Neon string from step 2 |
| `ADMIN_EMAIL` | Your own email (becomes the administrator) |
| `ADMIN_PASSWORD` | A strong password, **12+ characters**. You'll change it after first login. |
| `SUPPORT_EMAIL` | Contact address shown on the Terms / Privacy pages |
| `BREVO_API_KEY` / `MAIL_FROM` | From step 3 |

`JWT_SECRET` is generated automatically and `SEED_MODE` is already `launch`.

3. **Apply**. The first build takes 5–10 minutes. When the service shows **Live**, open `https://pawcare-xxxx.onrender.com`.
4. Optional: add your own domain under **Settings → Custom Domains**. Render issues HTTPS automatically.

### 5. First login (admin)
1. Log in with `ADMIN_EMAIL` / `ADMIN_PASSWORD`. Go to **My profile → Change password** and set a new one. You can then delete `ADMIN_PASSWORD` from Render's Environment tab; it's only used to create the account.
2. Check **Admin console → Overview** works.
3. Open **Health Alerts → Alert desk → News feed** and wait for the first automatic fetch, about a minute after start-up. Dismiss anything irrelevant.
4. Test password reset with a second account to confirm email delivery.

### 6. Keep it awake (no lag for users)
Free Render services sleep after about 15 minutes without traffic, and the next visitor then waits 1–2 minutes. In UptimeRobot, add an **HTTP(s) monitor** every **5 minutes** for:
```
https://<your-app>.onrender.com/actuator/health/liveness
```
This also emails you if the site goes down. Render's free plan includes a monthly instance-hour allowance (750 h at the time of writing, about one service running all month), so keep only **one** free service awake.

### 7. Updating
Push to `main`. Render rebuilds and switches over once the new version passes its health check. Data in Neon is untouched, and database changes are applied automatically by Flyway migrations.

---

## Onboarding real providers

Share the site link with vets, clinics and shelters and ask them to **Create account**:

| Who | Picks "I am joining as" | Then | You (admin) |
|---|---|---|---|
| Veterinarian | Veterinarian | Fills **Doctor profile**: qualification, registration number, fees, weekly availability | **Admin → Verification queue** → check the registration number with the relevant veterinary council → Verify |
| Hospital / clinic, lab, pharmacy, shelter, groomer | Organisation | **My organisation → Register organisation** with licence details | Verify in the same queue |
| Pet seller | Seller | Creates listings | **Admin → Moderation** approves each listing |
| Pet owner | Pet owner | Adds pets, books vets, orders medicines, adopts | Nothing needed |

To add disease-desk reviewers, use **Admin → Users & roles** and give a trusted person the *Disease Manager* role.

---

## Option B – Oracle Cloud Always Free VM (always on, no cold starts)

### 1. Create the VM
1. Sign up at oracle.com/cloud/free. Choose a home region near your users (e.g. Mumbai or Hyderabad); it cannot be changed later.
2. Go to **Compute → Instances → Create**. Image: **Ubuntu 24.04**. Shape: **Ampere VM.Standard.A1.Flex**, 2 OCPU / 12 GB (free up to 4 OCPU / 24 GB total). Upload your SSH key.
   If you get "out of capacity", retry later or try another availability domain. This is common on the free tier.
3. **Networking → VCN → Security List**: add ingress rules for TCP **80** and **443** from `0.0.0.0/0`.

### 2. Free domain + server setup
1. Get a free subdomain at duckdns.org (e.g. `pawcare-demo.duckdns.org`) and point it to the VM's public IP.
2. SSH in and run:
```bash
sudo apt update && sudo apt install -y docker.io docker-compose-v2 git
sudo usermod -aG docker $USER && newgrp docker
# Ubuntu images on OCI ship iptables rules that block 80/443:
sudo iptables -I INPUT 6 -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT 6 -p tcp --dport 443 -j ACCEPT
sudo netfilter-persistent save
git clone https://github.com/<you>/pawcare-platform.git && cd pawcare-platform
cp .env.example .env
nano .env        # DOMAIN, JWT_SECRET (openssl rand -base64 48), POSTGRES_PASSWORD, ADMIN_EMAIL, ADMIN_PASSWORD, BREVO_API_KEY
docker compose -f docker-compose.prod.yml up -d --build
```
3. Open `https://<your-domain>`. Caddy issues the HTTPS certificate on the first request, which takes a few seconds.

### 3. Backups and updates
```bash
# nightly backup (keeps 14)
crontab -e   # add: 0 2 * * * cd ~/pawcare-platform && sh deploy/backup.sh >> backups/backup.log 2>&1
# update
git pull && docker compose -f docker-compose.prod.yml up -d --build
```
Copy `backups/` off the VM regularly, e.g. to OCI Object Storage (free tier includes some) or your laptop.

---

## Go-live checklist

- [ ] `SEED_MODE=launch` and a **fresh** database. A database seeded in demo mode still holds the fictional accounts, so create a new Neon project.
- [ ] Admin password changed after first login.
- [ ] Email works: test a password reset.
- [ ] UptimeRobot monitor running, alerts going to your email.
- [ ] At least one real vet or clinic verified before you promote the site, so search results aren't empty.
- [ ] Someone checks **Alert desk → News feed** and the verification queue daily.
- [ ] **Terms of Use and Privacy Policy** (`/terms`, `/privacy`) are starter drafts. Have them reviewed by a qualified professional and adjust them to your organisation. That includes obligations under India's Digital Personal Data Protection Act, 2023, and any rules on pet sales or veterinary services where you operate. They are not legal advice.
- [ ] Check the terms of use of the news sources (Google News RSS, optional GDELT) for public display, or set `NEWS_FEED_ENABLED=false`.
- [ ] Backups: Option B runs `deploy/backup.sh` nightly. On Neon's free plan, check how far back point-in-time restore goes, and export the database occasionally with `pg_dump`.

## Troubleshooting

| Symptom | Fix |
|---|---|
| Cannot log in as admin | `ADMIN_PASSWORD` must be 12+ characters, and the email must not have registered before. Check Render logs for "Administrator account created". Fix the values and restart. |
| Password reset email never arrives | Check `BREVO_API_KEY`, and that `MAIL_FROM` is a verified sender in Brevo. Render logs show "Brevo email ... failed" with the reason. |
| Render build OOM / very slow | Normal on first build; re-run deploy. Builds use Render's builders, not the 512 MB instance. |
| App restarts on Render with exit 3 | Out of memory. Keep `DB_POOL_SIZE` at 3 and avoid adding heavy libraries. Render Starter (paid) gives more RAM. |
| `FATAL: password authentication failed` | Re-copy the Neon string; special characters must stay URL-encoded. |
| 409 "slot was just booked" | Expected: double-booking protection works. Pick another slot. |
| News feed shows "PKIX path building failed" in the Alert desk / logs | The network intercepts HTTPS (common on office networks) and the container doesn't trust that proxy's certificate. It does not happen on Render or Oracle. Locally, use a normal network, or set `NEWS_FEED_ENABLED=false`. |
| News feed "HTTP 429" from GDELT | GDELT allows about one request per 5 s and limits busy shared IPs. Keep `NEWS_GDELT_ENABLED=false`; Google News is the main source. |
| Caddy cannot get a certificate | Ports 80/443 must be open in both the OCI security list and the VM's iptables, and DNS must point to the VM. |
