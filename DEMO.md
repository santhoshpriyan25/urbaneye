# UrbanEye – Demo Script (about 8 minutes)

**Prep:** DB running, backend on 8080, frontend on 5173. Have 2–3 pothole/garbage photos ready. Use two browsers (or one normal and one incognito window): **A = citizen**, **B = admin**.

1. **Landing page (30 s)** – explain the problem: citizens don't know where to report, can't track progress, and fixes aren't verified.
2. **Register (A)** – show validation (weak password), then create an account → citizen dashboard (empty state).
3. **Report issue (A)** – "Large pothole near bus stop", Road Damage, impact *Neighbourhood*, 2 photos, click "Use my location" or the map, add a landmark → submit. Point out the generated **ID**, **priority HIGH**, and the **rule breakdown** (transparent, not a black box).
4. **Second report (A)** – same category, drop the pin a few metres away → priority rises (nearby-reports factor).
5. **Admin dashboard (B)** – log in as admin@civicpulse.local. Show the stat cards, **map**, category chart and recent list.
6. **Manage complaints (B)** – filter by Road Damage, sort by priority. Open the **Possible duplicates** tab → the two reports are grouped. Mark the second as a duplicate.
7. **Workflow (B)** – open the first complaint: Under Review → assign *Roads & Highways* (auto ASSIGNED) → In Progress. Show that an invalid jump is blocked by the backend.
8. **Resolve (B)** – add remark + resolution photo → RESOLVED.
9. **Verify (A)** – refresh details: timeline, resolution evidence, "Was it fixed?" → **Reopen** with a reason → status REOPENED (accountability).
10. **(B)** In Progress → Resolve again. **(A)** Confirm with ★★★★★.
11. **Analytics (B)** – trend, status, priority, category and department charts.
12. **Under the hood (1 min)** – layered Spring Boot architecture, JWT + role checks on the server (show a 403 in Postman), validation and error JSON, the 7-table schema, unit tests (`mvn test`).
