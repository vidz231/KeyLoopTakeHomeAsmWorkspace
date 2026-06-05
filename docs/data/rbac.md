# RBAC Permissions

| Role | Permissions |
|---|---|
| `WEBSITE_INTEGRATION` | `lead:create:web` only |
| `SALES` | Read assigned leads, read assigned lead detail, create activities on assigned leads, schedule/complete follow-ups, request `CLOSED_WON` or `CLOSED_LOST` closure with a reason; customer-contact activity can automatically advance a `NEW` lead to `CONTACTED`; cannot manually patch lead status |
| `MANAGER` | Read dealership leads, assign/reassign leads, manually update dealership lead status, create activities, review closure requests, see pending closure dashboard queue |
| `ADMIN` | All manager permissions plus create `SALES` and `MANAGER` staff accounts for the dealership |
