# Screenflow Diagram

This screenflow uses shape conventions to make navigation intent clear:

- Rectangles represent full screens.
- Circles represent dialogs or modals.
- Diamonds represent branch conditions, not screens.

```mermaid
flowchart TD
    Start["Persona Selection Screen"] --> Inbox["Lead Inbox Screen"]
    Inbox --> Filter(("Filter / Search Dialog"))
    Filter --> Inbox
    Inbox --> Detail["Lead Detail Screen"]

    Detail --> Activity(("Log Activity Modal"))
    Activity --> Detail

    Detail --> Status(("Update Status Modal"))
    Status --> Detail

    Detail --> AssignGate{"Manager/Admin action"}
    AssignGate -->|Yes| Assign(("Assign / Reassign Lead Modal"))
    Assign --> Detail
    AssignGate -->|No| Detail

    Website["Dealership Website Lead Form Screen"] -->|valid submission creates lead| Inbox
```

The dealership website lead form is external to the React lead-management UI. After successful creation, the new lead becomes available from the lead inbox and can be opened in the lead detail flow.
