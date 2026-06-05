# RBAC Permissions

| Role | Permissions |
|---|---|
| `WEBSITE_INTEGRATION` | `lead:create:web` only |
| `SALES` | Read assigned leads, read assigned lead detail, create activities on assigned leads; customer-contact activity can automatically advance a `NEW` lead to `CONTACTED` |
| `MANAGER` | Read dealership leads, assign/reassign leads, manually update dealership lead status, create activities |
| `ADMIN` | All manager permissions plus create `SALES` and `MANAGER` staff accounts for the dealership |
