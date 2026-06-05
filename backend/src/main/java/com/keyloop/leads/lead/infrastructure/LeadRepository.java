package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadClosureRequestStatus;
import com.keyloop.leads.lead.domain.LeadFollowUpStatus;
import com.keyloop.leads.lead.domain.LeadStatus;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeadRepository extends JpaRepository<Lead, UUID> {

    @Query(
        value = """
            select distinct l
            from Lead l
            left join l.assignments a
            where l.dealership.id = :dealershipId
              and (:assignedOnly = false or (a.endedAt is null and a.assignedTo.id = :userId))
              and (:status is null or l.status = :status)
              and (:sourceCode is null or l.source.code = :sourceCode)
              and (:campaignId is null or l.campaign.id = :campaignId)
              and (:assignedUserId is null or (a.endedAt is null and a.assignedTo.id = :assignedUserId))
              and (
                :followUpDue = false
                or exists (
                  select followUp.id
                  from LeadFollowUp followUp
                  where followUp.lead = l
                    and followUp.status = :openFollowUpStatus
                    and followUp.dueAt <= :now
                )
              )
              and (
                :closurePending = false
                or exists (
                  select closureRequest.id
                  from LeadClosureRequest closureRequest
                  where closureRequest.lead = l
                    and closureRequest.status = :pendingClosureRequestStatus
                )
              )
              and (
                :search is null
                or lower(l.customer.firstName) like lower(concat('%', :search, '%'))
                or lower(l.customer.lastName) like lower(concat('%', :search, '%'))
                or lower(coalesce(l.customer.email, '')) like lower(concat('%', :search, '%'))
                or lower(coalesce(l.vehicle.vin, '')) like lower(concat('%', :search, '%'))
                or lower(l.vehicle.make) like lower(concat('%', :search, '%'))
                or lower(l.vehicle.model) like lower(concat('%', :search, '%'))
              )
            """,
        countQuery = """
            select count(distinct l)
            from Lead l
            left join l.assignments a
            where l.dealership.id = :dealershipId
              and (:assignedOnly = false or (a.endedAt is null and a.assignedTo.id = :userId))
              and (:status is null or l.status = :status)
              and (:sourceCode is null or l.source.code = :sourceCode)
              and (:campaignId is null or l.campaign.id = :campaignId)
              and (:assignedUserId is null or (a.endedAt is null and a.assignedTo.id = :assignedUserId))
              and (
                :followUpDue = false
                or exists (
                  select followUp.id
                  from LeadFollowUp followUp
                  where followUp.lead = l
                    and followUp.status = :openFollowUpStatus
                    and followUp.dueAt <= :now
                )
              )
              and (
                :closurePending = false
                or exists (
                  select closureRequest.id
                  from LeadClosureRequest closureRequest
                  where closureRequest.lead = l
                    and closureRequest.status = :pendingClosureRequestStatus
                )
              )
              and (
                :search is null
                or lower(l.customer.firstName) like lower(concat('%', :search, '%'))
                or lower(l.customer.lastName) like lower(concat('%', :search, '%'))
                or lower(coalesce(l.customer.email, '')) like lower(concat('%', :search, '%'))
                or lower(coalesce(l.vehicle.vin, '')) like lower(concat('%', :search, '%'))
                or lower(l.vehicle.make) like lower(concat('%', :search, '%'))
                or lower(l.vehicle.model) like lower(concat('%', :search, '%'))
              )
            """
    )
    Page<Lead> searchInbox(
        @Param("dealershipId") UUID dealershipId,
        @Param("userId") UUID userId,
        @Param("assignedOnly") boolean assignedOnly,
        @Param("status") LeadStatus status,
        @Param("sourceCode") String sourceCode,
        @Param("campaignId") UUID campaignId,
        @Param("assignedUserId") UUID assignedUserId,
        @Param("followUpDue") boolean followUpDue,
        @Param("openFollowUpStatus") LeadFollowUpStatus openFollowUpStatus,
        @Param("closurePending") boolean closurePending,
        @Param("pendingClosureRequestStatus") LeadClosureRequestStatus pendingClosureRequestStatus,
        @Param("now") Instant now,
        @Param("search") String search,
        Pageable pageable
    );

    @Query("""
        select count(distinct l)
        from Lead l
        left join l.assignments a
        where l.dealership.id = :dealershipId
          and (:assignedOnly = false or (a.endedAt is null and a.assignedTo.id = :userId))
          and (:status is null or l.status = :status)
        """)
    long countScopedInbox(
        @Param("dealershipId") UUID dealershipId,
        @Param("userId") UUID userId,
        @Param("assignedOnly") boolean assignedOnly,
        @Param("status") LeadStatus status
    );

    @Query("""
        select count(distinct l)
        from Lead l
        left join l.assignments a
        where l.dealership.id = :dealershipId
          and (:assignedOnly = false or (a.endedAt is null and a.assignedTo.id = :userId))
          and not exists (
            select active.id
            from LeadAssignment active
            where active.lead = l
              and active.endedAt is null
          )
        """)
    long countScopedUnassigned(
        @Param("dealershipId") UUID dealershipId,
        @Param("userId") UUID userId,
        @Param("assignedOnly") boolean assignedOnly
    );

    @Query("""
        select count(distinct l)
        from Lead l
        left join l.assignments a
        join l.followUps followUp
        where l.dealership.id = :dealershipId
          and (:assignedOnly = false or (a.endedAt is null and a.assignedTo.id = :userId))
          and followUp.status = :openFollowUpStatus
          and followUp.dueAt <= :now
        """)
    long countScopedFollowUpsDue(
        @Param("dealershipId") UUID dealershipId,
        @Param("userId") UUID userId,
        @Param("assignedOnly") boolean assignedOnly,
        @Param("openFollowUpStatus") LeadFollowUpStatus openFollowUpStatus,
        @Param("now") Instant now
    );

    @Query("""
        select count(distinct l)
        from Lead l
        left join l.assignments a
        where l.dealership.id = :dealershipId
          and (:assignedOnly = false or (a.endedAt is null and a.assignedTo.id = :userId))
          and exists (
            select closureRequest.id
            from LeadClosureRequest closureRequest
            where closureRequest.lead = l
              and closureRequest.status = :pendingClosureRequestStatus
          )
        """)
    long countScopedClosureRequestsPending(
        @Param("dealershipId") UUID dealershipId,
        @Param("userId") UUID userId,
        @Param("assignedOnly") boolean assignedOnly,
        @Param("pendingClosureRequestStatus") LeadClosureRequestStatus pendingClosureRequestStatus
    );
}
