# Package Boundaries

The implementation follows dependency inversion:

- `lead/api` may depend on application interfaces/contracts and domain enum values for HTTP binding.
- `lead/application` may depend on domain and application-owned ports/contracts.
- `lead/application` uses MapStruct through the `LeadResponseMapper` interface; generated mapper code remains behind that contract.
- `lead/application` must not import `lead/api` or `lead/infrastructure`.
- `lead/infrastructure` depends inward on application ports and domain entities to provide adapters.
- `lead/domain` stays free of Spring, API, and persistence adapter concerns.

This boundary is enforced by `PackageBoundaryTest`, which fails when application code imports API or infrastructure packages.
