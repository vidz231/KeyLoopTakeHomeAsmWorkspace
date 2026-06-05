# Screenflow Diagram

This screenflow uses shape conventions to make navigation intent clear:

- Rectangles represent full screens.
- Circles represent dialogs or modals.
- Diamonds represent branch conditions, not screens.

```mermaid
flowchart TD
    Start["Login Screen"] --> Inbox["Lead Inbox Screen"]
    Inbox --> Filter(("Filter / Search Dialog"))
    Filter --> Inbox
    Inbox --> Notifications(("Notification Menu"))
    Notifications --> Inbox
    Inbox --> Detail["Lead Detail Screen"]

    Detail --> WorkGate{"Lead action"}

    WorkGate -->|Any authorized user| Activity(("Log Activity Modal"))
    Activity --> Detail

    WorkGate -->|Assigned salesperson| ClosureRequest(("Request Closure Modal"))
    ClosureRequest --> Detail

    WorkGate -->|Manager/Admin| Status(("Update Status Modal"))
    Status --> Detail

    WorkGate -->|Manager/Admin| Assign(("Assign / Reassign Lead Modal"))
    Assign --> Detail

    WorkGate -->|Manager/Admin pending request| ClosureReview(("Review Closure Request Modal"))
    ClosureReview --> Detail

    Website["Dealership Website Lead Form Screen"] -->|valid submission creates lead| Inbox
```

The dealership website lead form is external to the React lead-management UI. After successful creation, the new lead becomes available from the lead inbox and can be opened in the lead detail flow.
Salespeople work leads through activity, follow-up tasks, and closure requests. Manual status updates, assignment, and closure review are manager/admin actions.
