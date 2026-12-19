#!/usr/bin/env python3
"""End-to-end API smoke test against a running PawCare backend with demo data.

Usage:  python3 scripts/smoke_test.py [BASE_URL]      (default http://localhost:8080)
Only uses the Python standard library.
"""
import json
import sys
import threading
import urllib.error
import urllib.request
from datetime import date, timedelta

BASE = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080").rstrip("/") + "/api/v1"
PASSWORD = "PawCare@123"
results = []


def call(method, path, token=None, body=None, expect=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            status, raw = r.status, r.read()
    except urllib.error.HTTPError as e:
        status, raw = e.code, e.read()
    payload = json.loads(raw) if raw else None
    if expect is not None and status != expect:
        raise AssertionError(f"{method} {path} -> {status} (expected {expect}): {payload}")
    return status, payload


def check(name, fn):
    try:
        fn()
        results.append((name, True, ""))
        print(f"  PASS  {name}")
    except Exception as e:  # noqa: BLE001
        results.append((name, False, str(e)))
        print(f"  FAIL  {name}: {e}")


def login(email):
    return call("POST", "/auth/login", body={"email": email, "password": PASSWORD}, expect=200)[1]["accessToken"]


def next_slot(doctor_id, ctype, token=None, skip=0):
    d = date.today() + timedelta(days=1)
    for _ in range(14):
        _, slots = call("GET", f"/appointments/available-slots?doctorId={doctor_id}&date={d}&consultationType={ctype}",
                        token, expect=200)
        if len(slots) > skip:
            return slots[skip]
        d += timedelta(days=1)
    raise AssertionError("no slots found")


print(f"PawCare smoke test -> {BASE}")
owner = login("owner@pawcare.demo")
doctor = login("doctor@pawcare.demo")
admin = login("admin@pawcare.demo")
alerts_mgr = login("alerts@pawcare.demo")
pharmacy_mgr = login("pharmacy@pawcare.demo")
rahul = login("rahul@pawcare.demo")
state = {}

check("invalid login is rejected", lambda: call("POST", "/auth/login", body={"email": "owner@pawcare.demo", "password": "nope"}, expect=401))
check("public stats", lambda: call("GET", "/stats/public", expect=200))
check("anonymous cannot list pets", lambda: call("GET", "/pets", expect=401))


def pets():
    _, p = call("GET", "/pets", owner, expect=200)
    assert len(p) >= 2
    state["bruno"] = next(x for x in p if x["name"] == "Bruno")


check("owner lists own pets", pets)
check("other user cannot read Bruno's records",
      lambda: call("GET", f"/pets/{state['bruno']['id']}/medical-records", rahul, expect=404))


def doctor_id():
    _, me = call("GET", "/doctors/me", doctor, expect=200)
    state["doctorId"] = me["doctor"]["id"]


check("doctor profile", doctor_id)


def book():
    slot = next_slot(state["doctorId"], "IN_CLINIC", skip=3)
    state["slot"] = slot
    _, a = call("POST", "/appointments", owner, {"petId": state["bruno"]["id"], "doctorId": state["doctorId"],
                                                 "startTime": slot["start"], "consultationType": "IN_CLINIC",
                                                 "reason": "Smoke test"}, expect=201)
    state["appt"] = a


check("owner books an appointment", book)


def double_book():
    _, rp = call("GET", "/pets", rahul, expect=200)
    status, _ = call("POST", "/appointments", rahul, {"petId": rp[0]["id"], "doctorId": state["doctorId"],
                                                      "startTime": state["slot"]["start"], "consultationType": "IN_CLINIC"})
    assert status == 409, f"expected 409, got {status}"


check("same slot cannot be booked twice", double_book)


def concurrent():
    slot = next_slot(state["doctorId"], "IN_CLINIC", skip=5)
    _, rp = call("GET", "/pets", rahul, expect=200)
    codes = []
    bodies = [(owner, state["bruno"]["id"]), (rahul, rp[0]["id"])] * 3

    def go(tok, pet):
        codes.append(call("POST", "/appointments", tok, {"petId": pet, "doctorId": state["doctorId"],
                                                          "startTime": slot["start"], "consultationType": "IN_CLINIC"})[0])
    threads = [threading.Thread(target=go, args=b) for b in bodies]
    [t.start() for t in threads]
    [t.join() for t in threads]
    assert codes.count(201) == 1, f"expected exactly one success, got {codes}"


check("6 concurrent bookings of one slot -> exactly 1 succeeds", concurrent)
check("doctor confirms", lambda: call("PUT", f"/appointments/{state['appt']['id']}/confirm", doctor, expect=200))


def complete():
    call("PUT", f"/appointments/{state['appt']['id']}/complete", doctor, {
        "notes": "Healthy. Continue diet.", "diagnosis": "Routine check-up",
        "prescriptionItems": [{"medicineName": "Joint Support Chews", "dosage": "1", "frequency": "daily", "duration": "30 days"}],
        "prescriptionValidDays": 30,
        "reminders": [{"title": "Follow-up visit", "reminderType": "FOLLOW_UP", "dueDate": str(date.today() + timedelta(days=30))}]},
         expect=200)
    _, recs = call("GET", f"/pets/{state['bruno']['id']}/medical-records", owner, expect=200)
    assert any(r["title"] == "Routine check-up" for r in recs)


check("doctor completes consultation -> record + prescription + reminder", complete)
check("owner reviews completed appointment",
      lambda: call("POST", f"/appointments/{state['appt']['id']}/review", owner, {"rating": 5, "comment": "Great"}, expect=201))
check("second review is rejected",
      lambda: call("POST", f"/appointments/{state['appt']['id']}/review", owner, {"rating": 4}, expect=409))
check("timeline", lambda: call("GET", f"/pets/{state['bruno']['id']}/timeline", owner, expect=200))


def rx_order():
    _, meds = call("GET", "/medicines?q=meloxicam", owner, expect=200)
    m = meds[0]["medicine"]
    pid = m["pharmacyId"]
    status, _ = call("POST", "/medicine-orders", owner, {"pharmacyId": pid, "items": [{"medicineId": m["id"], "quantity": 1}],
                                                         "deliveryAddress": "Gurugram"})
    assert status == 400, "Rx medicine without prescription must fail"
    _, rxs = call("GET", "/prescriptions/mine", owner, expect=200)
    rx = next(r for r in rxs if any("Meloxicam" in i["medicineName"] for i in r["prescription"]["items"]))
    _, order = call("POST", "/medicine-orders", owner, {"pharmacyId": pid, "items": [{"medicineId": m["id"], "quantity": 1}],
                                                        "prescriptionId": rx["prescription"]["id"],
                                                        "deliveryAddress": "Gurugram"}, expect=201)
    call("PUT", f"/medicine-orders/{order['id']}/status", pharmacy_mgr, {"status": "CONFIRMED"}, expect=200)


check("Rx medicine needs valid prescription; pharmacy confirms order", rx_order)


def disease():
    _, r = call("POST", "/disease-reports", rahul, {"animalType": "DOG", "symptoms": "Coughing", "city": "Bengaluru",
                                                    "state": "Karnataka", "affectedCount": 2,
                                                    "dateObserved": str(date.today())}, expect=201)
    call("PUT", f"/disease-reports/{r['id']}/review", rahul, {"status": "VERIFIED"}, expect=403)
    call("PUT", f"/disease-reports/{r['id']}/review", alerts_mgr, {"status": "SUSPECTED", "notes": "Vet review pending"}, expect=200)
    _, a = call("POST", "/disease-alerts", alerts_mgr, {"title": "Smoke alert", "diseaseName": "Kennel cough", "state": "Karnataka",
                                                        "status": "CONFIRMED", "severity": "LOW", "sources": []}, expect=201)
    call("PUT", f"/disease-alerts/{a['id']}/publish", alerts_mgr, expect=400)  # CONFIRMED needs a source
    call("PUT", f"/disease-alerts/{a['id']}/verify", alerts_mgr, {"status": "SUSPECTED"}, expect=200)
    call("PUT", f"/disease-alerts/{a['id']}/publish", alerts_mgr, expect=200)
    call("PUT", f"/disease-alerts/{a['id']}/unpublish", alerts_mgr, expect=200)


check("disease report review + alert publication rules", disease)


def verification():
    _, v = call("GET", "/admin/verifications", admin, expect=200)
    assert v["doctors"] and v["organizations"]
    call("GET", "/admin/verifications", owner, expect=403)
    pending = v["doctors"][0]
    newdoc = login(pending["email"])
    call("GET", f"/appointments/available-slots?doctorId={pending['id']}&date={date.today()}", None, expect=404)
    call("PUT", f"/admin/doctors/{pending['id']}/verification", admin, {"status": "VERIFIED", "notes": "Docs ok"}, expect=200)
    call("GET", f"/doctors/{pending['id']}", None, expect=200)
    call("PUT", f"/admin/doctors/{pending['id']}/verification", admin, {"status": "PENDING"}, expect=200)
    assert newdoc


check("admin verification gates doctor visibility", verification)


def marketplace():
    seller = login("seller@pawcare.demo")
    base = {"title": "Baby star tortoise", "animalType": "BIRD", "city": "Pune", "healthInfo": "ok"}
    call("POST", "/marketplace/listings", seller, base, expect=400)
    call("POST", "/marketplace/listings", seller, {**base, "title": "Monkey", "animalType": "OTHER"}, expect=400)
    call("POST", "/marketplace/listings", owner, {**base, "title": "Beagle pup", "animalType": "DOG", "ageMonths": 3}, expect=403)
    _, l = call("POST", "/marketplace/listings", seller, {**base, "title": "Beagle pup", "animalType": "DOG", "ageMonths": 3},
                expect=201)
    assert l["status"] == "PENDING_APPROVAL"
    call("GET", f"/marketplace/listings/{l['id']}", owner, expect=404)
    call("PUT", f"/admin/listings/{l['id']}/moderate", admin, {"status": "APPROVED"}, expect=200)
    call("GET", f"/marketplace/listings/{l['id']}", owner, expect=200)


check("marketplace policy + moderation", marketplace)


def refresh():
    _, r = call("POST", "/auth/login", body={"email": "owner@pawcare.demo", "password": PASSWORD}, expect=200)
    _, r2 = call("POST", "/auth/refresh", body={"refreshToken": r["refreshToken"]}, expect=200)
    call("POST", "/auth/refresh", body={"refreshToken": r["refreshToken"]}, expect=401)  # reuse detected
    call("POST", "/auth/refresh", body={"refreshToken": r2["refreshToken"]}, expect=401)  # family revoked


check("refresh token rotation + reuse detection", refresh)

failed = [r for r in results if not r[1]]
print(f"\n{len(results) - len(failed)}/{len(results)} checks passed")
sys.exit(1 if failed else 0)
