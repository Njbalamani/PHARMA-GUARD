# Medicine Intelligence (domain pointer)

The medicine-intelligence capability is implemented inside the backend drug catalog and related safety workflows.

- API: `backend/src/main/java/com/pharmaguard/api/web/DrugController.java`, `CatalogController.java`
- Data: `backend/src/main/java/com/pharmaguard/api/domain/` (`Drug`, `DrugVersion`, `DrugDocument`, `Manufacturer`, `Ingredient`)
- UI: `frontend/src/pages/Drugs.tsx`
- Docs: [`docs/MEDICINE_INTELLIGENCE.md`](../docs/MEDICINE_INTELLIGENCE.md)

No external medicine database integrations are implemented.
