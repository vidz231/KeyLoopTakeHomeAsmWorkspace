# RBAC Permissions

| Role | Permissions |
|---|---|
| `WEBSITE_INTEGRATION` | `lead:create:web` only |
| `SALES` | Read assigned leads, read assigned lead detail, create activities on assigned leads, update assigned lead status |
| `MANAGER` | Read dealership leads, assign/reassign leads, update dealership lead status, create activities |
| `ADMIN` | All manager permissions plus create `SALES` and `MANAGER` staff accounts for the dealership |
