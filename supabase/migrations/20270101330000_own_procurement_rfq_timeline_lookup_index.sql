-- Target the RFQ-created audit branch used by Own requisition timeline keyset pages.
-- Requisition and PO branches already have entity_type/entity_id/created_at coverage
-- through own_procurement_audit_entity_idx from the procurement lifecycle migration.
-- RFQ provenance is stored in details.requisition_id, so it needs an expression index.
create index if not exists own_procurement_audit_rfq_requisition_timeline_idx
  on own_business.procurement_audit (
    (details->>'requisition_id'),
    created_at desc,
    ('rfq-audit:' || id::text) desc
  )
  include (entity_id, actor_id)
  where entity_type='rfq' and action='created';

comment on index own_business.own_procurement_audit_rfq_requisition_timeline_idx is
'Supports Own requisition timeline RFQ-created audit lookup by persisted requisition reference and deterministic occurred_at/event_id cursor order.';
