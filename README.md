# AI Food Price & Meal Planning Assistant (MVP)

CS203 — Human-AI Collaborative Software Development group project.

An AI-assisted system that monitors grocery price and promotion changes, decides whether a
change actually matters to a specific user (signal vs. noise), and generates a personalised,
budget-optimised weekly meal plan — rather than just displaying raw price data.

## What it does

- **Change detection & impact assessment**: when a new price/promotion is recorded for an
  ingredient, the system compares it to the previous known price and computes a per-user
  *impact score* (`% change × quantity the user actually needs × budget sensitivity`). Alerts
  are only raised when the change is both relevant (the ingredient is in that user's current
  plan) and large enough to matter — this is the signal-vs-noise filtering the brief asks about,
  not a fixed threshold on price alone.
- **Personalised meal plan optimisation** (advanced AI capability): given a user's weekly
  budget, dietary preference and household size, the planner prices every candidate meal using
  the cheapest currently-known price (including active promotions) and greedily selects meals
  to maximise how many fit inside the budget, explaining the trade-offs it made in plain English.
- **Pluggable explanations**: a rule-based explanation generator runs by default (fully offline,
  no API key needed). If `OPENAI_API_KEY` is set, an LLM-backed generator swaps in transparently
  for richer natural-language explanations, with automatic fallback if the call fails.
- **CRUD** for the core entities: User, Ingredient, Meal, ShoppingList, PriceRecord,
  DietaryPreference — admins manage reference data (ingredients, meals, prices), users manage
  their own profile and shopping lists.

## Tech stack

- Java 21, Spring Boot 3 (Web, Security, Data JPA) — mandatory per the brief
- H2 file-based database (swap the datasource in `application.yml` for Postgres/MySQL later)
- JWT authentication (register/login), role-based access (`USER` / `ADMIN`)
- springdoc-openapi (Swagger UI) for documented REST endpoints
- Plain HTML/CSS/JS frontend served from `src/main/resources/static` (no build step)

## Running it

```bash
mvn spring-boot:run
```

Then open **http://localhost:8080** for the web UI, or **http://localhost:8080/swagger-ui.html**
for the API docs.

On first boot the app seeds itself with:

- Dietary preferences: `VEGETARIAN`, `VEGAN`, `HIGH_PROTEIN`, `OMNIVORE`
- 8 ingredients with two weeks of simulated price history (including an 18% chicken price
  increase and a 33% salmon promotion, mirroring the scenarios in the project brief)
- 8 meals tagged by dietary preference
- Three demo accounts:
  | username | password | role | budget | diet |
  |---|---|---|---|---|
  | `studentA` | `pass123` | USER | $40/week | Vegetarian |
  | `studentB` | `pass123` | USER | $100/week | High protein |
  | `admin` | `admin123` | ADMIN | — | — |

### Demo script

1. Log in as `studentA`, click **Generate this week's plan** — see a vegetarian plan built from
   current cheapest prices, with an explanation of what was picked and why.
2. Log in as `admin`, go to the admin panel, post a new price for **Salmon** (e.g. `$6.50`,
   check "Promotion") or for **Chicken Breast** (e.g. `$9.50`).
3. Log back in as `studentB` (who is high-protein and likely has salmon/chicken in their plan —
   generate a plan first if they haven't) and refresh **Price alerts**: you'll see a relevance-
   and budget-aware explanation, or nothing at all if the change doesn't affect them — that's
   the noise filter working as intended.

### Optional: enable LLM-generated explanations

```bash
export OPENAI_API_KEY=sk-...
mvn spring-boot:run
```

Without this, the app runs the deterministic rule-based explanation generator — no functionality
is lost, only the phrasing becomes template-based instead of model-generated.

## Project structure

```
src/main/java/com/foodapp/
  model/         JPA entities (User, Ingredient, PriceRecord, Meal, ShoppingList, PriceAlert, ...)
  repository/    Spring Data JPA repositories
  service/       Business logic: auth, price-change analysis, meal plan optimisation
  service/ai/    Pluggable explanation generator (rule-based default + optional OpenAI)
  security/      JWT issuance/validation, Spring Security wiring
  controller/    REST endpoints
  config/        Security, OpenAPI, and startup data seeding
src/main/resources/static/   Minimal vanilla JS/HTML/CSS frontend
```

## Notes for grading / next steps

- This is intentionally an MVP: the optimisation algorithm is a greedy cheapest-first selection
  (not a full ILP solver), and forecasting is not yet implemented — both are natural "beyond
  baseline" extensions if the team wants extra credit later.
- Persistent storage, RESTful API with Swagger docs, user accounts/roles, and CRUD for all core
  entities are implemented per the theme's core requirements.
- Swap H2 for Postgres/MySQL and add a Dockerfile before public cloud deployment.
