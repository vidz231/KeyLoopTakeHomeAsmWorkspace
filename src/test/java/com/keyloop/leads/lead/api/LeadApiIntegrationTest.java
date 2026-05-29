package com.keyloop.leads.lead.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.keyloop.leads.testsupport.BaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class LeadApiIntegrationTest extends BaseIntegrationTest {

    private static final String ALICE = "20000000-0000-0000-0000-000000000001";
    private static final String BOB = "20000000-0000-0000-0000-000000000002";
    private static final String MIA_MANAGER = "20000000-0000-0000-0000-000000000003";
    private static final String OUTSIDE_SALES = "20000000-0000-0000-0000-000000000005";
    private static final String WEBSITE = "20000000-0000-0000-0000-000000000006";
    private static final String LEAD_ASSIGNED_TO_ALICE = "70000000-0000-0000-0000-000000000001";
    private static final String LEAD_ASSIGNED_TO_BOB = "70000000-0000-0000-0000-000000000002";
    private static final String LEAD_UNASSIGNED = "70000000-0000-0000-0000-000000000003";
    private static final String CAMPAIGN = "60000000-0000-0000-0000-000000000001";

    @Autowired MockMvc mockMvc;

    @Test
    void givenAssignedLeadWhenSalespersonRequestsInboxThenLeadIsReturned() throws Exception {
        mockMvc.perform(get("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items[*].id", contains(LEAD_ASSIGNED_TO_ALICE)))
            .andExpect(jsonPath("$.data.items[*].id", not(hasItem(LEAD_ASSIGNED_TO_BOB))));
    }

    @Test
    void givenDealershipLeadWhenManagerRequestsInboxThenAllDealershipLeadsAreReturned() throws Exception {
        mockMvc.perform(get("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalItems").value(3))
            .andExpect(jsonPath("$.data.items[*].id", hasItem(LEAD_ASSIGNED_TO_ALICE)))
            .andExpect(jsonPath("$.data.items[*].id", hasItem(LEAD_ASSIGNED_TO_BOB)))
            .andExpect(jsonPath("$.data.items[*].id", hasItem(LEAD_UNASSIGNED)));
    }

    @Test
    void givenLeadWithActivitiesWhenDetailsRequestedThenActivitiesAreChronological() throws Exception {
        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.activities[*].id", contains(
                "90000000-0000-0000-0000-000000000001",
                "90000000-0000-0000-0000-000000000002"
            )));
    }

    @Test
    void givenValidActivityWhenPostedThenActivityIsPersistedAndVisibleInDetails() throws Exception {
        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "CALL",
                      "summary": "Called customer",
                      "notes": "Customer asked about availability.",
                      "occurredAt": "2026-05-29T09:00:00Z",
                      "nextFollowUpAt": "2026-05-30T09:00:00Z"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.summary").value("Called customer"));

        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.activities[*].summary", hasItem("Called customer")));
    }

    @Test
    void givenUnauthorizedUserWhenAccessingOtherDealershipLeadThenForbiddenReturnedWithRequestId() throws Exception {
        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(OUTSIDE_SALES))
                .header("X-Request-Id", "outside-access-test"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.requestId").value("outside-access-test"));
    }

    @Test
    void givenIncomingWebsiteLeadWhenCreatedThenCustomerVehicleCampaignSourceAreLinked() throws Exception {
        mockMvc.perform(post("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(WEBSITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "customer": {
                        "firstName": "Morgan",
                        "lastName": "Chen",
                        "email": "morgan.chen@example.com",
                        "phone": "+445555555555"
                      },
                      "vehicle": {
                        "vin": "MER00000000000005",
                        "make": "Mercedes-Benz",
                        "model": "EQA",
                        "modelYear": 2025,
                        "registrationNumber": "KL25 MOR"
                      },
                      "sourceCode": "WEB",
                      "campaignId": "%s",
                      "priority": "HIGH",
                      "inquiryMessage": "Interested in an EV test drive.",
                      "receivedAt": "2026-05-29T09:30:00Z"
                    }
                    """.formatted(CAMPAIGN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.customer.email").value("morgan.chen@example.com"))
            .andExpect(jsonPath("$.data.vehicle.vin").value("MER00000000000005"))
            .andExpect(jsonPath("$.data.source.code").value("WEB"))
            .andExpect(jsonPath("$.data.campaign.id").value(CAMPAIGN));
    }

    @Test
    void givenManagerAssignsLeadWhenLeadAlreadyAssignedThenPreviousAssignmentIsClosedAndNewAssignmentIsActive() throws Exception {
        mockMvc.perform(patch("/api/v1/leads/{leadId}/assignment", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "assignedToUserId": "%s"
                    }
                    """.formatted(BOB)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.assignedToUserId").value(BOB))
            .andExpect(jsonPath("$.data.endedAt").doesNotExist());

        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(BOB)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.activeAssignment.assignedToUserId").value(BOB));

        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE)))
            .andExpect(status().isForbidden());
    }

    @Test
    void givenRequestIdHeaderWhenCallingApiThenResponseEchoesRequestId() throws Exception {
        mockMvc.perform(get("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .header("X-Request-Id", "request-id-test"))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Request-Id", "request-id-test"))
            .andExpect(jsonPath("$.data.totalItems", greaterThanOrEqualTo(1)));
    }

    @Test
    void givenSalespersonAttemptsAssignmentWhenAuthorizationRunsThenForbiddenReturned() throws Exception {
        mockMvc.perform(patch("/api/v1/leads/{leadId}/assignment", LEAD_UNASSIGNED)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "assignedToUserId": "%s"
                    }
                    """.formatted(BOB)))
            .andExpect(status().isForbidden());
    }

    @Test
    void givenInvalidActivityWhenPostedThenBadRequestReturnedWithRequestId() throws Exception {
        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .header("X-Request-Id", "invalid-activity-test")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "CALL",
                      "summary": "",
                      "notes": "This should fail validation."
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.requestId").value("invalid-activity-test"));
    }

    private String bearer(String userId) {
        return "Bearer user:" + userId;
    }
}
