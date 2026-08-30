# FreshPlan — AI Food Price & Meal Planning Assistant

CS203 — Human-AI Collaborative Software Development group project.

**Status: static vision mockup.** This is a click-through prototype of the product idea —
all data on the page is hardcoded sample data and there is no backend yet. It exists to pitch
the concept (to teammates, the instructor, or ourselves) before building the real, graded MVP.

## What it demonstrates

- **Change detection & signal-vs-noise filtering**: the Price Alerts tab shows that not every
  price move gets surfaced — only changes that are both relevant to the user's current plan
  *and* large enough in dollar terms generate an alert. The "Simulate" button shows a new
  price update flowing into a fresh alert live.
- **Personalisation**: pick "Student A" (tight budget, vegetarian) or "Student B" (bigger
  budget, high protein) at login — the entire dashboard, meal plan, alerts and shopping list
  change to match, showing the same price change can matter to one user and not another.
- **Explainable recommendations**: the AI Advisor tab shows suggestions with visible reasoning
  and Accept / Modify / Reject controls — nothing changes automatically.
- Overview dashboard, weekly meal planner, shopping list by store, and a simulated store
  promotions feed round out the core screens described in the project brief.

## Running it

It's a single self-contained HTML file — no build step, no server required.

```bash
open index.html
```

or just double-click `index.html`. To publish it as a live link, enable **GitHub Pages**
for this repo (Settings → Pages → Deploy from branch → `main` / root).

## What's next

This mockup does not satisfy the brief's graded requirements (Java/Spring Boot backend,
persistent storage, RESTful API, real CRUD, deployment) — it's a design artifact for the
project vision stage. The real backend is being built separately; see the team's sprint
board / Jira for progress toward the midterm demo.
