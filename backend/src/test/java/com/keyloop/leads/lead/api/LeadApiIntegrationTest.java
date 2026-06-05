package com.keyloop.leads.lead.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.keyloop.leads.lead.application.LeadNotificationInboxService;
import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadNotificationResponse;
import com.keyloop.leads.lead.application.contract.LeadRealtimeContracts.LeadChangedEvent;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventSubscriber;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventSubscription;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort;
import com.keyloop.leads.lead.domain.UserRole;
import com.keyloop.leads.testsupport.BaseIntegrationTest;
import com.zaxxer.hikari.HikariDataSource;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(OutputCaptureExtension.class)
class LeadApiIntegrationTest extends BaseIntegrationTest {

    private static final String ALICE = "20000000-0000-0000-0000-000000000001";
    private static final String BOB = "20000000-0000-0000-0000-000000000002";
    private static final String MIA_MANAGER = "20000000-0000-0000-0000-000000000003";
    private static final String OUTSIDE_SALES = "20000000-0000-0000-0000-000000000005";
    private static final String WEBSITE = "20000000-0000-0000-0000-000000000006";
    private static final String NORTH_DEALERSHIP = "10000000-0000-0000-0000-000000000001";
    private static final String LEAD_ASSIGNED_TO_ALICE = "70000000-0000-0000-0000-000000000001";
    private static final String LEAD_ASSIGNED_TO_BOB = "70000000-0000-0000-0000-000000000002";
    private static final String LEAD_UNASSIGNED = "70000000-0000-0000-0000-000000000003";
    private static final String CAMPAIGN = "60000000-0000-0000-0000-000000000001";

    @Autowired MockMvc mockMvc;
    @Autowired OnlineLeadNotificationPort onlineLeadNotificationPort;
    @Autowired LeadNotificationInboxService leadNotificationInboxService;
    @Autowired OnlineLeadEventPort onlineLeadEventPort;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired HikariDataSource dataSource;
    @Autowired StringRedisTemplate redisTemplate;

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
    void givenLeadActivitiesWhenInboxLoadedThenLastActivityAndNextFollowUpAreReturned() throws Exception {
        MvcResult createResult = mockMvc.perform(post("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(WEBSITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "customer": {
                        "firstName": "Scan",
                        "lastName": "Metadata",
                        "email": "scan.metadata@example.com",
                        "phone": "+447700900099"
                      },
                      "vehicle": {
                        "vin": "SCAN000000000001",
                        "make": "BMW",
                        "model": "iX",
                        "modelYear": 2026,
                        "registrationNumber": "KL26 SCN"
                      },
                      "sourceCode": "WEB",
                      "campaignId": "%s",
                      "receivedAt": "2026-06-01T08:00:00Z"
                    }
                    """.formatted(CAMPAIGN)))
            .andExpect(status().isOk())
            .andReturn();
        String leadId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.data.id");

        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "EMAIL",
                      "summary": "Sent first scan follow-up",
                      "occurredAt": "2026-06-01T08:10:00Z",
                      "nextFollowUpAt": "2026-06-02T09:00:00Z"
                    }
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "CALL",
                      "summary": "Called scan lead",
                      "occurredAt": "2026-06-01T08:20:00Z",
                      "nextFollowUpAt": "2026-06-02T10:00:00Z"
                    }
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .param("q", "scan.metadata@example.com"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalItems").value(1))
            .andExpect(jsonPath("$.data.items[0].id").value(leadId))
            .andExpect(jsonPath("$.data.items[0].lastActivity.summary").value("Status changed from NEW to CONTACTED"))
            .andExpect(jsonPath("$.data.items[0].lastActivity.previousStatus").value("NEW"))
            .andExpect(jsonPath("$.data.items[0].lastActivity.newStatus").value("CONTACTED"))
            .andExpect(jsonPath("$.data.items[0].lastActivity.nextFollowUpAt").doesNotExist())
            .andExpect(jsonPath("$.data.items[0].nextFollowUpAt").value("2026-06-02T09:00:00Z"));
    }

    @Test
    void givenLeadWithoutActivitiesWhenInboxLoadedThenActivityFieldsAreEmpty() throws Exception {
        mockMvc.perform(get("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .param("q", "casey.morgan@example.com"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalItems").value(1))
            .andExpect(jsonPath("$.data.items[0].id").value(LEAD_UNASSIGNED))
            .andExpect(jsonPath("$.data.items[0].lastActivity").doesNotExist())
            .andExpect(jsonPath("$.data.items[0].nextFollowUpAt").doesNotExist());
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
    void givenActivityWithNextFollowUpWhenPostedThenOpenFollowUpIsReturnedInLeadDetail() throws Exception {
        String dueAt = Instant.now().plus(Duration.ofDays(1)).toString();
        MvcResult createResult = mockMvc.perform(post("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(WEBSITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "customer": {
                        "firstName": "Follow",
                        "lastName": "Detail",
                        "email": "follow.detail@example.com"
                      },
                      "vehicle": {
                        "vin": "FUP00000000000001",
                        "make": "BMW",
                        "model": "i5"
                      },
                      "sourceCode": "WEB"
                    }
                    """))
            .andExpect(status().isOk())
            .andReturn();
        String leadId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.data.id");

        MvcResult activityResult = mockMvc.perform(post("/api/v1/leads/{leadId}/activities", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "EMAIL",
                      "summary": "Scheduled detail follow-up",
                      "occurredAt": "2026-05-29T09:30:00Z",
                      "nextFollowUpAt": "%s"
                    }
                    """.formatted(dueAt)))
            .andExpect(status().isOk())
            .andReturn();
        String activityId = JsonPath.read(activityResult.getResponse().getContentAsString(), "$.data.id");

        mockMvc.perform(get("/api/v1/leads/{leadId}", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.followUps[0].status").value("OPEN"))
            .andExpect(jsonPath("$.data.followUps[0].dueAt").value(dueAt))
            .andExpect(jsonPath("$.data.followUps[0].createdFromActivityId").value(activityId))
            .andExpect(jsonPath("$.data.nextOpenFollowUp.dueAt").value(dueAt))
            .andExpect(jsonPath("$.data.nextFollowUpAt").value(dueAt));
    }

    @Test
    void givenOpenFollowUpDueWhenInboxFilteredThenLeadIsReturnedAndSummaryCountMatches() throws Exception {
        String dueAt = Instant.now().minus(Duration.ofHours(1)).toString();
        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_ASSIGNED_TO_BOB)
                .header(HttpHeaders.AUTHORIZATION, bearer(BOB))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "CALL",
                      "summary": "Scheduled due queue follow-up",
                      "occurredAt": "2026-05-29T09:30:00Z",
                      "nextFollowUpAt": "%s"
                    }
                    """.formatted(dueAt)))
            .andExpect(status().isOk());

        MvcResult dueInboxResult = mockMvc.perform(get("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .param("followUpDue", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items[*].id", hasItem(LEAD_ASSIGNED_TO_BOB)))
            .andExpect(jsonPath("$.data.items[*].nextOpenFollowUp.status", hasItem("OPEN")))
            .andReturn();
        int dueInboxTotal = JsonPath.read(dueInboxResult.getResponse().getContentAsString(), "$.data.totalItems");

        mockMvc.perform(get("/api/v1/leads/dashboard-summary")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.followUpsDue").value(dueInboxTotal));
    }

    @Test
    void givenOpenFollowUpWhenCompletedByLoggedActivityThenTaskIsCompletedAndTimelineContainsActivity() throws Exception {
        String dueAt = Instant.now().minus(Duration.ofHours(1)).toString();
        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_UNASSIGNED)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "EMAIL",
                      "summary": "Scheduled completion follow-up",
                      "occurredAt": "2026-05-29T09:30:00Z",
                      "nextFollowUpAt": "%s"
                    }
                    """.formatted(dueAt)))
            .andExpect(status().isOk());
        MvcResult detailBeforeCompletion = mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_UNASSIGNED)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andReturn();
        String followUpId = JsonPath.read(detailBeforeCompletion.getResponse().getContentAsString(), "$.data.nextOpenFollowUp.id");

        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_UNASSIGNED)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "CALL",
                      "summary": "Completed due follow-up call",
                      "notes": "Customer confirmed appointment.",
                      "occurredAt": "2026-05-30T09:00:00Z",
                      "completedFollowUpId": "%s"
                    }
                    """.formatted(followUpId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.summary").value("Completed due follow-up call"));

        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_UNASSIGNED)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.followUps[*].status", hasItem("COMPLETED")))
            .andExpect(jsonPath("$.data.followUps[*].completedByUserId", hasItem(MIA_MANAGER)))
            .andExpect(jsonPath("$.data.activities[*].summary", hasItem("Completed due follow-up call")));
    }

    @Test
    void givenOpenFollowUpWhenCompletedWithNextFollowUpThenOldTaskIsCompletedAndNewTaskIsOpen() throws Exception {
        String dueAt = Instant.now().minus(Duration.ofHours(1)).toString();
        String nextDueAt = Instant.now().plus(Duration.ofDays(2)).toString();
        MvcResult createResult = mockMvc.perform(post("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(WEBSITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "customer": {
                        "firstName": "Chained",
                        "lastName": "Followup",
                        "email": "chained.followup@example.com"
                      },
                      "vehicle": {
                        "vin": "FUP00000000000002",
                        "make": "Audi",
                        "model": "Q4 e-tron"
                      },
                      "sourceCode": "WEB"
                    }
                    """))
            .andExpect(status().isOk())
            .andReturn();
        String leadId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.data.id");
        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "EMAIL",
                      "summary": "Scheduled chained follow-up",
                      "occurredAt": "2026-05-29T09:30:00Z",
                      "nextFollowUpAt": "%s"
                    }
                    """.formatted(dueAt)))
            .andExpect(status().isOk());
        MvcResult detailBeforeCompletion = mockMvc.perform(get("/api/v1/leads/{leadId}", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andReturn();
        String followUpId = JsonPath.read(detailBeforeCompletion.getResponse().getContentAsString(), "$.data.nextOpenFollowUp.id");

        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "CALL",
                      "summary": "Completed chained follow-up call",
                      "occurredAt": "2026-05-30T09:00:00Z",
                      "completedFollowUpId": "%s",
                      "nextFollowUpAt": "%s"
                    }
                    """.formatted(followUpId, nextDueAt)))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/leads/{leadId}", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.followUps[0].status").value("OPEN"))
            .andExpect(jsonPath("$.data.followUps[0].dueAt").value(nextDueAt))
            .andExpect(jsonPath("$.data.followUps[1].status").value("COMPLETED"))
            .andExpect(jsonPath("$.data.followUps[1].completedAt").value("2026-05-30T09:00:00Z"))
            .andExpect(jsonPath("$.data.nextOpenFollowUp.dueAt").value(nextDueAt))
            .andExpect(jsonPath("$.data.activities[*].summary", hasItem("Completed chained follow-up call")));
    }

    @Test
    void givenSalespersonRequestsDueFollowUpsWhenLeadIsNotAssignedThenLeadIsNotReturned() throws Exception {
        String dueAt = Instant.now().minus(Duration.ofHours(1)).toString();
        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "NOTE",
                      "summary": "Alice-only due follow-up",
                      "occurredAt": "2026-05-29T09:30:00Z",
                      "nextFollowUpAt": "%s"
                    }
                    """.formatted(dueAt)))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(BOB))
                .param("followUpDue", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items[*].id", not(hasItem(LEAD_ASSIGNED_TO_ALICE))));
    }

    @Test
    void givenNewAssignedLeadWhenSalespersonLogsCallThenStatusAutomaticallyBecomesContacted() throws Exception {
        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "CALL",
                      "summary": "Reached customer by phone",
                      "occurredAt": "2026-05-29T09:00:00Z"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.summary").value("Reached customer by phone"));

        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CONTACTED"))
            .andExpect(jsonPath("$.data.activities[*].type", hasItem("STATUS_CHANGE")))
            .andExpect(jsonPath("$.data.activities[*].previousStatus", hasItem("NEW")))
            .andExpect(jsonPath("$.data.activities[*].newStatus", hasItem("CONTACTED")))
            .andExpect(jsonPath("$.data.activities[*].notes", hasItem("Automatic status update after CALL activity.")));
    }

    @Test
    void givenNewAssignedLeadWhenSalespersonLogsNoteThenStatusRemainsNew() throws Exception {
        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "NOTE",
                      "summary": "Reviewed website inquiry",
                      "occurredAt": "2026-05-29T09:00:00Z"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.summary").value("Reviewed website inquiry"));

        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("NEW"))
            .andExpect(jsonPath("$.data.activities[*].summary", hasItem("Reviewed website inquiry")))
            .andExpect(jsonPath("$.data.activities[*].type", not(hasItem("STATUS_CHANGE"))));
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
    void givenDealershipLeadWhenManagerPatchesStatusThenStatusIsUpdated() throws Exception {
        mockMvc.perform(patch("/api/v1/leads/{leadId}/status", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "status": "CONTACTED",
                      "reason": "Customer confirmed email follow-up."
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CONTACTED"))
            .andExpect(jsonPath("$.data.activities[*].type", hasItem("STATUS_CHANGE")))
            .andExpect(jsonPath("$.data.activities[*].summary", hasItem("Status changed from NEW to CONTACTED")))
            .andExpect(jsonPath("$.data.activities[*].notes", hasItem("Customer confirmed email follow-up.")))
            .andExpect(jsonPath("$.data.activities[*].previousStatus", hasItem("NEW")))
            .andExpect(jsonPath("$.data.activities[*].newStatus", hasItem("CONTACTED")))
            .andExpect(jsonPath("$.data.lastActivity.type").value("STATUS_CHANGE"))
            .andExpect(jsonPath("$.data.lastActivity.previousStatus").value("NEW"))
            .andExpect(jsonPath("$.data.lastActivity.newStatus").value("CONTACTED"));
    }

    @Test
    void givenAuthorizedStatusUpdateWhenLeadDetailFetchedThenStatusActivityAppearsInTimeline() throws Exception {
        String leadId = createAssignedLead("status.timeline@example.com", ALICE);

        mockMvc.perform(patch("/api/v1/leads/{leadId}/status", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "status": "CONTACTED"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CONTACTED"));

        mockMvc.perform(get("/api/v1/leads/{leadId}", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CONTACTED"))
            .andExpect(jsonPath("$.data.activities[*].type", hasItem("STATUS_CHANGE")))
            .andExpect(jsonPath("$.data.activities[*].summary", hasItem("Status changed from NEW to CONTACTED")))
            .andExpect(jsonPath("$.data.activities[*].previousStatus", hasItem("NEW")))
            .andExpect(jsonPath("$.data.activities[*].newStatus", hasItem("CONTACTED")));
    }

    @Test
    void givenClosedStatusUpdateWhenLeadDetailFetchedThenClosureActivityAppearsInTimeline() throws Exception {
        String leadId = createAssignedLead("status.closure.timeline@example.com", ALICE);
        String requestId = requestClosure(leadId, ALICE, "CLOSED_LOST", "Customer bought from another dealer.");

        mockMvc.perform(patch("/api/v1/leads/{leadId}/closure-requests/{requestId}", leadId, requestId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "decision": "APPROVE",
                      "reviewerNote": "Closure reason accepted."
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CLOSED_LOST"));

        mockMvc.perform(get("/api/v1/leads/{leadId}", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CLOSED_LOST"))
            .andExpect(jsonPath("$.data.activities[*].type", hasItem("STATUS_CHANGE")))
            .andExpect(jsonPath("$.data.activities[*].summary", hasItem("Status changed from NEW to CLOSED_LOST")))
            .andExpect(jsonPath("$.data.activities[*].previousStatus", hasItem("NEW")))
            .andExpect(jsonPath("$.data.activities[*].newStatus", hasItem("CLOSED_LOST")));
    }

    @Test
    void givenInvalidStatusUpdateWhenValidationFailsThenNoStatusActivityIsCreated() throws Exception {
        String leadId = createAssignedLead("status.invalid.timeline@example.com", ALICE);

        mockMvc.perform(patch("/api/v1/leads/{leadId}/status", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "status": "ARCHIVED"
                    }
                    """))
            .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/leads/{leadId}", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("NEW"))
            .andExpect(jsonPath("$.data.activities[*].type", not(hasItem("STATUS_CHANGE"))));
    }

    @Test
    void givenAssignedLeadWhenSalespersonPatchesStatusThenForbiddenReturned() throws Exception {
        updateLeadStatus(LEAD_ASSIGNED_TO_ALICE, ALICE, "CONTACTED")
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("NEW"));
    }

    @Test
    void givenManagerReopensClosedLeadWhenStatusPatchedThenStatusIsUpdated() throws Exception {
        updateLeadStatus(LEAD_ASSIGNED_TO_ALICE, MIA_MANAGER, "CLOSED_WON").andExpect(status().isOk());

        updateLeadStatus(LEAD_ASSIGNED_TO_ALICE, MIA_MANAGER, "CONTACTED")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CONTACTED"))
            .andExpect(jsonPath("$.data.activities[*].summary", hasItem("Status changed from CLOSED_WON to CONTACTED")));

        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CONTACTED"));
    }

    @Test
    void givenClosedLeadWhenFollowUpActivityPostedThenStatusIsNotReopened() throws Exception {
        updateLeadStatus(LEAD_ASSIGNED_TO_ALICE, MIA_MANAGER, "CLOSED_WON").andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "CALL",
                      "summary": "Followed up after close",
                      "occurredAt": "2026-05-29T09:00:00Z"
                    }
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CLOSED_WON"))
            .andExpect(jsonPath("$.data.activities[*].summary", hasItem("Followed up after close")))
            .andExpect(jsonPath("$.data.activities[*].newStatus", not(hasItem("CONTACTED"))));
    }

    @Test
    void givenActiveLeadWhenStatusChangesToClosedLostThenLeadIsClosedLost() throws Exception {
        updateLeadStatus(LEAD_ASSIGNED_TO_ALICE, MIA_MANAGER, "CLOSED_LOST")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CLOSED_LOST"));

        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CLOSED_LOST"));
    }

    @Test
    void givenAssignedLeadWhenSalespersonRequestsClosureThenPendingRequestIsVisibleToManager() throws Exception {
        String leadId = createAssignedLead("closure.visible@example.com", ALICE);

        mockMvc.perform(post("/api/v1/leads/{leadId}/closure-requests", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "requestedStatus": "CLOSED_LOST",
                      "reason": "Customer bought elsewhere."
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.leadId").value(leadId))
            .andExpect(jsonPath("$.data.requestedStatus").value("CLOSED_LOST"))
            .andExpect(jsonPath("$.data.reason").value("Customer bought elsewhere."))
            .andExpect(jsonPath("$.data.status").value("PENDING"))
            .andExpect(jsonPath("$.data.requestedByUserId").value(ALICE));

        mockMvc.perform(get("/api/v1/leads/{leadId}", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("NEW"))
            .andExpect(jsonPath("$.data.pendingClosureRequest.requestedStatus").value("CLOSED_LOST"))
            .andExpect(jsonPath("$.data.pendingClosureRequest.reason").value("Customer bought elsewhere."))
            .andExpect(jsonPath("$.data.pendingClosureRequest.requestedByDisplayName").value("Alice Sales"))
            .andExpect(jsonPath("$.data.pendingClosureRequest.status").value("PENDING"))
            .andExpect(jsonPath("$.data.pendingClosureRequest.createdAt").exists());
    }

    @Test
    void givenPendingClosureRequestWhenManagerApprovesThenLeadStatusIsClosed() throws Exception {
        String leadId = createAssignedLead("closure.approve@example.com", ALICE);
        String requestId = requestClosure(leadId, ALICE, "CLOSED_WON", "Customer signed purchase agreement.");

        mockMvc.perform(patch("/api/v1/leads/{leadId}/closure-requests/{requestId}", leadId, requestId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "decision": "APPROVE",
                      "reviewerNote": "Signed order verified."
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CLOSED_WON"))
            .andExpect(jsonPath("$.data.pendingClosureRequest").doesNotExist())
            .andExpect(jsonPath("$.data.activities[*].type", hasItem("STATUS_CHANGE")))
            .andExpect(jsonPath("$.data.activities[*].summary", hasItem("Status changed from NEW to CLOSED_WON")))
            .andExpect(jsonPath("$.data.activities[*].previousStatus", hasItem("NEW")))
            .andExpect(jsonPath("$.data.activities[*].newStatus", hasItem("CLOSED_WON")));
    }

    @Test
    void givenPendingClosureRequestWhenManagerRejectsThenLeadStatusIsUnchanged() throws Exception {
        String leadId = createAssignedLead("closure.reject@example.com", ALICE);
        String requestId = requestClosure(leadId, ALICE, "CLOSED_LOST", "Customer has gone quiet.");

        mockMvc.perform(patch("/api/v1/leads/{leadId}/closure-requests/{requestId}", leadId, requestId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "decision": "REJECT",
                      "reviewerNote": "Try one more call before closing."
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("NEW"))
            .andExpect(jsonPath("$.data.pendingClosureRequest").doesNotExist())
            .andExpect(jsonPath("$.data.activities[*].type", not(hasItem("STATUS_CHANGE"))));
    }

    @Test
    void givenPendingClosureRequestWhenDashboardFilteredThenLeadIsReturned() throws Exception {
        String leadId = createAssignedLead("closure.filter@example.com", ALICE);
        requestClosure(leadId, ALICE, "CLOSED_LOST", "Customer bought elsewhere.");

        mockMvc.perform(get("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .param("closurePending", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalItems").value(1))
            .andExpect(jsonPath("$.data.items[*].id", contains(leadId)))
            .andExpect(jsonPath("$.data.items[0].pendingClosureRequest.status").value("PENDING"));

        mockMvc.perform(get("/api/v1/leads/dashboard-summary")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.closureRequestsPending").value(1));
    }

    @Test
    void givenSalespersonRequestsClosureForClosedLeadThenConflictReturned() throws Exception {
        String leadId = createAssignedLead("closure.closed@example.com", ALICE);
        updateLeadStatus(leadId, MIA_MANAGER, "CLOSED_WON").andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/leads/{leadId}/closure-requests", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "requestedStatus": "CLOSED_LOST",
                      "reason": "Customer later said no."
                    }
                    """))
            .andExpect(status().isConflict());
    }

    @Test
    void givenDuplicateClosureRequestWhenSubmittedThenConflictReturned() throws Exception {
        String leadId = createAssignedLead("closure.duplicate@example.com", ALICE);
        requestClosure(leadId, ALICE, "CLOSED_LOST", "Customer bought elsewhere.");

        mockMvc.perform(post("/api/v1/leads/{leadId}/closure-requests", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "requestedStatus": "CLOSED_WON",
                      "reason": "Duplicate request should not be accepted."
                    }
                    """))
            .andExpect(status().isConflict());
    }

    @Test
    void givenSameStatusWhenStatusUpdateRunsThenNoDuplicateStatusActivityIsCreated() throws Exception {
        MvcResult result = mockMvc.perform(patch("/api/v1/leads/{leadId}/status", LEAD_ASSIGNED_TO_BOB)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "status": "CONTACTED",
                      "reason": "Already contacted."
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CONTACTED"))
            .andReturn();

        List<String> statusActivities = JsonPath.read(
            result.getResponse().getContentAsString(),
            "$.data.activities[?(@.type == 'STATUS_CHANGE')].id"
        );
        assertThat(statusActivities).isEmpty();
    }

    @Test
    void givenUnauthorizedUserWhenStatusUpdateRunsThenForbiddenReturnedAndTimelineUnchanged() throws Exception {
        mockMvc.perform(patch("/api/v1/leads/{leadId}/status", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(OUTSIDE_SALES))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "status": "CONTACTED",
                      "reason": "Should not be saved."
                    }
                    """))
            .andExpect(status().isForbidden());

        MvcResult result = mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("NEW"))
            .andReturn();

        List<String> statusActivities = JsonPath.read(
            result.getResponse().getContentAsString(),
            "$.data.activities[?(@.type == 'STATUS_CHANGE')].id"
        );
        assertThat(statusActivities).isEmpty();
    }

    @Test
    void givenStatusChangeActivityWhenDetailFetchedThenPreviousAndNewStatusAreReturned() throws Exception {
        mockMvc.perform(patch("/api/v1/leads/{leadId}/status", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "status": "CONTACTED",
                      "reason": "Customer asked for appointment slots."
                    }
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/leads/{leadId}", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.activities[*].type", hasItem("STATUS_CHANGE")))
            .andExpect(jsonPath("$.data.activities[*].previousStatus", hasItem("NEW")))
            .andExpect(jsonPath("$.data.activities[*].newStatus", hasItem("CONTACTED")))
            .andExpect(jsonPath("$.data.activities[*].notes", hasItem("Customer asked for appointment slots.")));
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
    void givenDatadogTraceHeadersWhenCallingApiThenRequestIdIsStillEchoed() throws Exception {
        mockMvc.perform(get("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .header("X-Request-Id", "datadog-trace-request")
                .header("x-datadog-origin", "rum")
                .header("x-datadog-trace-id", "123456789")
                .header("x-datadog-parent-id", "987654321")
                .header("x-datadog-sampling-priority", "1")
                .header("traceparent", "00-000000000000000000000000075bcd15-000000003ade68b1-01"))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Request-Id", "datadog-trace-request"))
            .andExpect(jsonPath("$.data.totalItems", greaterThanOrEqualTo(1)));
    }

    @Test
    void givenManagerWhenReferenceDataRequestedThenDealershipOptionsAreReturned() throws Exception {
        mockMvc.perform(get("/api/v1/reference-data")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.currentUser.displayName").value("Mia Manager"))
            .andExpect(jsonPath("$.data.currentUser.dealership.code").value("NORTH"))
            .andExpect(jsonPath("$.data.salesUsers[*].displayName", hasItem("Alice Sales")))
            .andExpect(jsonPath("$.data.sources[*].code", hasItem("WEB")))
            .andExpect(jsonPath("$.data.campaigns[*].name", hasItem("Spring EV Test Drives")))
            .andExpect(jsonPath("$.data.statuses[*].value", hasItem("NEW")));
    }

    @Test
    void givenManagerWhenDashboardSummaryRequestedThenScopedCountsAreReturned() throws Exception {
        mockMvc.perform(get("/api/v1/leads/dashboard-summary")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalLeads").value(3))
            .andExpect(jsonPath("$.data.newLeads").value(2))
            .andExpect(jsonPath("$.data.contactedLeads").value(1))
            .andExpect(jsonPath("$.data.unassignedLeads").value(1))
            .andExpect(jsonPath("$.data.followUpsDue", greaterThanOrEqualTo(0)));
    }

    @Test
    void givenRedisContainerWhenApplicationContextStartsThenRedisPingSucceeds() {
        assertThat(redisTemplate.getConnectionFactory()).isNotNull();
        try (RedisConnection connection = redisTemplate.getConnectionFactory().getConnection()) {
            assertThat(connection.ping()).isEqualTo("PONG");
        }
    }

    @Test
    void givenAuthenticatedManagerWhenLeadEventStreamRequestedThenTextEventStreamStarts() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/leads/events")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(request().asyncStarted())
            .andExpect(header().string(HttpHeaders.CONTENT_TYPE, startsWith(MediaType.TEXT_EVENT_STREAM_VALUE)))
            .andReturn();

        result.getRequest().getAsyncContext().complete();
    }

    @Test
    void givenAuthenticatedUserWhenNotificationStreamRequestedThenTextEventStreamStarts() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/notifications/stream")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(request().asyncStarted())
            .andExpect(header().string(HttpHeaders.CONTENT_TYPE, startsWith(MediaType.TEXT_EVENT_STREAM_VALUE)))
            .andReturn();

        result.getRequest().getAsyncContext().complete();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void givenOpenRealtimeStreamsWhenDashboardSummaryRequestedThenConnectionPoolRemainsAvailable() throws Exception {
        List<MvcResult> streams = new ArrayList<>();

        try {
            streams.add(openSseStream("/api/v1/leads/events"));
            streams.add(openSseStream("/api/v1/notifications/stream"));
            streams.add(openSseStream("/api/v1/leads/events"));
            streams.add(openSseStream("/api/v1/notifications/stream"));

            assertThat(dataSource.getHikariPoolMXBean().getActiveConnections())
                .isLessThan(dataSource.getMaximumPoolSize());

            mockMvc.perform(get("/api/v1/leads/dashboard-summary")
                    .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalLeads").value(3))
                .andExpect(jsonPath("$.data.newLeads").value(2))
                .andExpect(jsonPath("$.data.contactedLeads").value(1))
                .andExpect(jsonPath("$.data.unassignedLeads").value(1))
                .andExpect(jsonPath("$.data.followUpsDue", greaterThanOrEqualTo(0)));
        } finally {
            streams.forEach(this::completeAsyncRequest);
        }
    }

    @Test
    void givenUnauthenticatedUserWhenLeadEventStreamRequestedThenUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/leads/events"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void givenSubscribedManagerWhenLeadStatusChangesThenSseEventIsDelivered() throws Exception {
        resetSeedLeadStatus(LEAD_ASSIGNED_TO_ALICE, "NEW");

        List<LeadChangedEvent> received = new CopyOnWriteArrayList<>();
        LeadEventSubscription subscription = onlineLeadEventPort.subscribe(new LeadEventSubscriber(
            UUID.randomUUID(),
            UUID.fromString(MIA_MANAGER),
            UUID.fromString(NORTH_DEALERSHIP),
            UserRole.MANAGER,
            received::add
        ));

        try {
            mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_ASSIGNED_TO_ALICE)
                    .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {
                          "type": "CALL",
                          "summary": "Reached customer by phone"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary").value("Reached customer by phone"));

            assertEventually(() -> assertThat(received).hasSize(2));
            assertThat(received).hasSize(2);
            assertThat(received).anySatisfy(event -> {
                assertThat(event.leadId()).isEqualTo(UUID.fromString(LEAD_ASSIGNED_TO_ALICE));
                assertThat(event.changeType().name()).isEqualTo("STATUS_CHANGED");
                assertThat(event.status().name()).isEqualTo("CONTACTED");
            });
            assertThat(received).anySatisfy(event -> {
                assertThat(event.leadId()).isEqualTo(UUID.fromString(LEAD_ASSIGNED_TO_ALICE));
                assertThat(event.changeType().name()).isEqualTo("ACTIVITY_LOGGED");
                assertThat(event.status()).isNull();
            });
        } finally {
            subscription.close();
            resetSeedLeadStatus(LEAD_ASSIGNED_TO_ALICE, "NEW");
        }
    }

    @Test
    void givenFrontendOriginWhenCorsPreflightRunsThenCorsHeadersAreReturned() throws Exception {
        mockMvc.perform(options("/api/v1/leads")
                .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,x-request-id"))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
    }

    @Test
    void givenDatadogTraceHeadersWhenCorsPreflightRunsThenHeadersAreAllowed() throws Exception {
        mockMvc.perform(options("/api/v1/leads")
                .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .header(
                    HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                    "authorization,x-request-id,x-datadog-origin,x-datadog-trace-id,"
                        + "x-datadog-parent-id,x-datadog-sampling-priority,traceparent,tracestate,baggage"
                ))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"))
            .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, containsString("x-datadog-trace-id")))
            .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, containsString("traceparent")));
    }

    @Test
    void givenDatadogEnvMissingWhenBackendStartsThenApplicationStillServesHealth() throws Exception {
        mockMvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void shouldRedactSensitiveValuesWhenJsonRequestLogsAreWritten(CapturedOutput output) throws Exception {
        mockMvc.perform(get(
                    "/api/v1/leads?email=sam%40example.com&notes=Customer%20asked%20about%20availability&q=golf"
                )
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .header("X-Request-Id", "json-log-test"))
            .andExpect(status().isOk());

        assertThat(output.getOut())
            .contains("\"message\":\"wide_event\"")
            .contains("\"request_id\":\"json-log-test\"")
            .contains("email=[REDACTED]")
            .contains("notes=[REDACTED]")
            .doesNotContain("sam@example.com")
            .doesNotContain("Customer asked about availability");
    }

    @Test
    void givenValidCredentialsWhenLoginThenSessionCanAccessCurrentUser() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "mia.manager@example.com",
                      "password": "KeyloopDemo!2026"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.displayName").value("Mia Manager"))
            .andExpect(jsonPath("$.data.email").value("mia.manager@example.com"))
            .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(get("/api/v1/me").session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.displayName").value("Mia Manager"));
    }

    @Test
    void givenInvalidCredentialsWhenLoginThenUnauthorizedReturned() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "mia.manager@example.com",
                      "password": "WrongPassword!2026"
                    }
                    """))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void givenAdminSessionWhenCreatingSalesUserThenUserCanLogin() throws Exception {
        MockHttpSession adminSession = loginSession("andy.admin@example.com");

        mockMvc.perform(post("/api/v1/users")
                .session(adminSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "created.sales@example.com",
                      "displayName": "Created Sales",
                      "role": "SALES",
                      "password": "CreatedDemo!2026",
                      "passwordConfirmation": "CreatedDemo!2026"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.email").value("created.sales@example.com"))
            .andExpect(jsonPath("$.data.displayName").value("Created Sales"))
            .andExpect(jsonPath("$.data.role").value("SALES"));

        mockMvc.perform(post("/api/v1/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "created.sales@example.com",
                      "password": "CreatedDemo!2026"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.displayName").value("Created Sales"));
    }

    @Test
    void givenSalesSessionWhenCreatingUserThenForbiddenReturned() throws Exception {
        MockHttpSession salesSession = loginSession("alice.sales@example.com");

        mockMvc.perform(post("/api/v1/users")
                .session(salesSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "sales-created@example.com",
                      "displayName": "Sales Created",
                      "role": "SALES",
                      "password": "CreatedDemo!2026",
                      "passwordConfirmation": "CreatedDemo!2026"
                    }
                    """))
            .andExpect(status().isForbidden());
    }

    @Test
    void givenSessionCookieWhenMutatingLeadWithoutCsrfThenForbiddenReturned() throws Exception {
        MockHttpSession session = loginSession("alice.sales@example.com");

        mockMvc.perform(patch("/api/v1/leads/{leadId}/status", LEAD_ASSIGNED_TO_ALICE)
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "status": "CONTACTED"
                    }
                    """))
            .andExpect(status().isForbidden());
    }

    @Test
    void givenSessionCookieAndCsrfWhenMutatingLeadThenRequestSucceeds() throws Exception {
        MockHttpSession session = loginSession("mia.manager@example.com");

        mockMvc.perform(patch("/api/v1/leads/{leadId}/status", LEAD_ASSIGNED_TO_ALICE)
                .session(session)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "status": "CONTACTED"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CONTACTED"));
    }

    @Test
    void givenOnlineManagerWhenSalespersonLogsContactActivityThenNotificationIsDelivered() throws Exception {
        List<LeadNotificationResponse> received = new CopyOnWriteArrayList<>();

        try (var ignored = onlineLeadNotificationPort.subscribe(UUID.fromString(MIA_MANAGER), received::add)) {
            mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_ASSIGNED_TO_ALICE)
                    .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {
                          "type": "CALL",
                          "summary": "Reached customer by phone"
                        }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary").value("Reached customer by phone"));

            assertEventually(() -> assertThat(received).hasSize(1));
        }

        assertThat(received).singleElement().satisfies(notification -> {
            assertThat(notification.type()).isEqualTo("LEAD_STATUS_CHANGED");
            assertThat(notification.leadId()).isEqualTo(UUID.fromString(LEAD_ASSIGNED_TO_ALICE));
            assertThat(notification.actorUserId()).isEqualTo(UUID.fromString(ALICE));
            assertThat(notification.readAt()).isNull();
            assertThat(notification.expiresAt()).isNull();
            assertThat(notification.payload())
                .containsEntry("customerDisplayName", "Sam Taylor")
                .containsEntry("previousStatus", "NEW")
                .containsEntry("newStatus", "CONTACTED")
                .containsEntry("actorDisplayName", "Alice Sales");
        });
    }

    @Test
    void givenEligibleOfflineUserWhenStatusChangesThenUnreadNotificationIsPersisted() throws Exception {
        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "CALL",
                      "summary": "Reached customer by phone"
                    }
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalItems").value(1))
            .andExpect(jsonPath("$.data.unreadCount").value(1))
            .andExpect(jsonPath("$.data.items[0].type").value("LEAD_STATUS_CHANGED"))
            .andExpect(jsonPath("$.data.items[0].leadId").value(LEAD_ASSIGNED_TO_ALICE))
            .andExpect(jsonPath("$.data.items[0].readAt").doesNotExist())
            .andExpect(jsonPath("$.data.items[0].expiresAt").doesNotExist())
            .andExpect(jsonPath("$.data.items[0].payload.customerDisplayName").value("Sam Taylor"))
            .andExpect(jsonPath("$.data.items[0].payload.previousStatus").value("NEW"))
            .andExpect(jsonPath("$.data.items[0].payload.newStatus").value("CONTACTED"));
    }

    @Test
    void givenNotificationOwnerWhenMarkReadThenReadAtAndExpiresAtAreReturned() throws Exception {
        String notificationId = createManagerNotification();

        mockMvc.perform(patch("/api/v1/notifications/{notificationId}/read", notificationId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.notificationId").value(notificationId))
            .andExpect(jsonPath("$.data.readAt").exists())
            .andExpect(jsonPath("$.data.expiresAt").exists());

        mockMvc.perform(get("/api/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .param("unreadOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalItems").value(0))
            .andExpect(jsonPath("$.data.unreadCount").value(0));
    }

    @Test
    void givenDifferentUserWhenMarkReadThenNotificationIsNotModified() throws Exception {
        String notificationId = createManagerNotification();

        mockMvc.perform(patch("/api/v1/notifications/{notificationId}/read", notificationId)
                .header(HttpHeaders.AUTHORIZATION, bearer(BOB)))
            .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items[0].notificationId").value(notificationId))
            .andExpect(jsonPath("$.data.items[0].readAt").doesNotExist())
            .andExpect(jsonPath("$.data.unreadCount").value(1));
    }

    @Test
    void givenUnreadNotificationsWhenMarkAllReadThenUnreadCountIsZero() throws Exception {
        createManagerNotification();

        mockMvc.perform(patch("/api/v1/notifications/read-all")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.markedRead").value(1))
            .andExpect(jsonPath("$.data.unreadCount").value(0));

        mockMvc.perform(get("/api/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .param("unreadOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalItems").value(0))
            .andExpect(jsonPath("$.data.unreadCount").value(0));
    }

    @Test
    void givenReadNotificationOlderThanThirtyDaysWhenCleanupRunsThenNotificationIsDeleted() throws Exception {
        String notificationId = createManagerNotification();

        mockMvc.perform(patch("/api/v1/notifications/{notificationId}/read", notificationId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk());

        long deleted = leadNotificationInboxService.deleteExpiredReadNotifications(Instant.now().plus(Duration.ofDays(31)));
        assertThat(deleted).isEqualTo(1);

        mockMvc.perform(get("/api/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalItems").value(0))
            .andExpect(jsonPath("$.data.unreadCount").value(0));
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

    @Test
    void givenBusinessLeadLifecycleWhenWebsiteLeadIsCreatedAssignedWorkedAndStatusUpdatedThenResponsesMatchTechnicalDocs()
        throws Exception {
        MvcResult createResult = mockMvc.perform(post("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(WEBSITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "customer": {
                        "firstName": "Business",
                        "lastName": "Lifecycle",
                        "email": "business.lifecycle@example.com",
                        "phone": "+447700900001"
                      },
                      "vehicle": {
                        "vin": "BUS00000000000001",
                        "make": "BMW",
                        "model": "i5",
                        "modelYear": 2026,
                        "registrationNumber": "KL26 BUS"
                      },
                      "sourceCode": "WEB",
                      "campaignId": "%s",
                      "inquiryMessage": "Interested in a business acceptance test drive."
                    }
                    """.formatted(CAMPAIGN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("NEW"))
            .andExpect(jsonPath("$.data.priority").value("NORMAL"))
            .andExpect(jsonPath("$.data.customer.email").value("business.lifecycle@example.com"))
            .andExpect(jsonPath("$.data.vehicle.vin").value("BUS00000000000001"))
            .andExpect(jsonPath("$.data.source.code").value("WEB"))
            .andExpect(jsonPath("$.data.campaign.id").value(CAMPAIGN))
            .andReturn();
        String leadId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.data.id");

        mockMvc.perform(patch("/api/v1/leads/{leadId}/assignment", leadId)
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

        mockMvc.perform(get("/api/v1/leads/{leadId}", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(BOB)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.activeAssignment.assignedToUserId").value(BOB));

        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(BOB))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "EMAIL",
                      "summary": "Sent business acceptance follow-up",
                      "notes": "Customer confirmed preferred contact time.",
                      "occurredAt": "2026-05-29T10:00:00Z",
                      "nextFollowUpAt": "2026-05-30T10:00:00Z"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.actorUserId").value(BOB))
            .andExpect(jsonPath("$.data.summary").value("Sent business acceptance follow-up"));

        mockMvc.perform(get("/api/v1/leads/{leadId}", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(BOB)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CONTACTED"))
            .andExpect(jsonPath("$.data.activities[*].type", hasItem("STATUS_CHANGE")))
            .andExpect(jsonPath("$.data.activities[*].previousStatus", hasItem("NEW")))
            .andExpect(jsonPath("$.data.activities[*].newStatus", hasItem("CONTACTED")))
            .andExpect(jsonPath("$.data.activities[*].summary", hasItem("Status changed from NEW to CONTACTED")))
            .andExpect(jsonPath("$.data.activities[*].summary", hasItem("Sent business acceptance follow-up")));
    }

    @Test
    void givenInboxFiltersWhenAppliedThenPagedResponseMatchesRestContract() throws Exception {
        mockMvc.perform(get("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .param("status", "NEW")
                .param("sourceCode", "web")
                .param("campaignId", CAMPAIGN)
                .param("assignedUserId", ALICE)
                .param("q", "sam")
                .param("page", "0")
                .param("limit", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.page").value(0))
            .andExpect(jsonPath("$.data.limit").value(10))
            .andExpect(jsonPath("$.data.totalItems").value(1))
            .andExpect(jsonPath("$.data.hasMore").value(false))
            .andExpect(jsonPath("$.data.items[*].id", contains(LEAD_ASSIGNED_TO_ALICE)))
            .andExpect(jsonPath("$.data.items[0].source.code").value("WEB"))
            .andExpect(jsonPath("$.data.items[0].activeAssignment.assignedToUserId").value(ALICE));
    }

    @Test
    void givenInvalidRequestsWhenValidationRunsThenBadRequestContainsRequestId() throws Exception {
        mockMvc.perform(patch("/api/v1/leads/{leadId}/status", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .header("X-Request-Id", "missing-status-test")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.requestId").value("missing-status-test"));

        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .header("X-Request-Id", "invalid-activity-type-test")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "FAX",
                      "summary": "Unsupported activity type"
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.requestId").value("invalid-activity-type-test"));

        mockMvc.perform(get("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .header("X-Request-Id", "invalid-query-status-test")
                .param("status", "ARCHIVED"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.requestId").value("invalid-query-status-test"));
    }

    @Test
    void givenRequestWithoutRequestIdWhenCallingApiThenGeneratedRequestIdIsEchoed() throws Exception {
        mockMvc.perform(get("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Request-Id", matchesPattern("[0-9a-fA-F-]{36}")));
    }

    @Test
    void givenInvalidAssignmentTargetWhenManagerAssignsLeadThenBadRequestReturnedWithRequestId() throws Exception {
        mockMvc.perform(patch("/api/v1/leads/{leadId}/assignment", LEAD_UNASSIGNED)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .header("X-Request-Id", "invalid-assignment-target-test")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "assignedToUserId": "%s"
                    }
                    """.formatted(MIA_MANAGER)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.requestId").value("invalid-assignment-target-test"));
    }

    private String bearer(String userId) {
        return "Bearer user:" + userId;
    }

    private MvcResult openSseStream(String path) throws Exception {
        return mockMvc.perform(get(path)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(request().asyncStarted())
            .andExpect(header().string(HttpHeaders.CONTENT_TYPE, startsWith(MediaType.TEXT_EVENT_STREAM_VALUE)))
            .andReturn();
    }

    private void completeAsyncRequest(MvcResult result) {
        result.getRequest().getAsyncContext().complete();
    }

    private void assertEventually(Runnable assertion) throws InterruptedException {
        AssertionError lastFailure = null;
        for (int attempt = 0; attempt < 30; attempt++) {
            try {
                assertion.run();
                return;
            } catch (AssertionError failure) {
                lastFailure = failure;
                Thread.sleep(100);
            }
        }
        if (lastFailure != null) {
            throw lastFailure;
        }
        throw new AssertionError("Condition was not asserted");
    }

    private String createManagerNotification() throws Exception {
        mockMvc.perform(post("/api/v1/leads/{leadId}/activities", LEAD_ASSIGNED_TO_ALICE)
                .header(HttpHeaders.AUTHORIZATION, bearer(ALICE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "CALL",
                      "summary": "Reached customer by phone"
                    }
                    """))
            .andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get("/api/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalItems").value(1))
            .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.items[0].notificationId");
    }

    private ResultActions updateLeadStatus(String leadId, String userId, String requestedStatus) throws Exception {
        return mockMvc.perform(patch("/api/v1/leads/{leadId}/status", leadId)
            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "status": "%s"
                }
                """.formatted(requestedStatus)));
    }

    private String createAssignedLead(String email, String assignedToUserId) throws Exception {
        MvcResult createResult = mockMvc.perform(post("/api/v1/leads")
                .header(HttpHeaders.AUTHORIZATION, bearer(WEBSITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "customer": {
                        "firstName": "Closure",
                        "lastName": "Candidate",
                        "email": "%s",
                        "phone": "+447700900123"
                      },
                      "vehicle": {
                        "make": "BMW",
                        "model": "i4",
                        "modelYear": 2026
                      },
                      "sourceCode": "WEB"
                    }
                    """.formatted(email)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("NEW"))
            .andReturn();
        String leadId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.data.id");

        mockMvc.perform(patch("/api/v1/leads/{leadId}/assignment", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(MIA_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "assignedToUserId": "%s"
                    }
                    """.formatted(assignedToUserId)))
            .andExpect(status().isOk());
        return leadId;
    }

    private String requestClosure(String leadId, String userId, String requestedStatus, String reason) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/leads/{leadId}/closure-requests", leadId)
                .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "requestedStatus": "%s",
                      "reason": "%s"
                    }
                    """.formatted(requestedStatus, reason)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("PENDING"))
            .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
    }

    private void resetSeedLeadStatus(String leadId, String status) {
        UUID id = UUID.fromString(leadId);
        jdbcTemplate.update("delete from notifications where lead_id = ?", id);
        jdbcTemplate.update("delete from lead_activities where lead_id = ? and type = 'STATUS_CHANGE'", id);
        jdbcTemplate.update("update leads set status = ?, updated_at = created_at where id = ?", status, id);
    }

    private MockHttpSession loginSession(String email) throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "%s",
                      "password": "KeyloopDemo!2026"
                    }
                    """.formatted(email)))
            .andExpect(status().isOk())
            .andReturn();
        return (MockHttpSession) loginResult.getRequest().getSession(false);
    }
}
