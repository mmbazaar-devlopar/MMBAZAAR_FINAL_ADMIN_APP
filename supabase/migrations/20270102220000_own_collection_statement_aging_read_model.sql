-- Source-backed ageing summary for one imported Own bank/MFS/courier statement.
-- Candidate rows remain pending Finance confirmation; this is informational, not a settlement decision.

create or replace function private.admin_get_own_collection_statement_aging(p_import_id uuid)
returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_import_id is null or not exists(select 1 from own_business.collection_statement_imports i where i.id=p_import_id) then
    raise exception 'Statement import not found' using errcode='P0002';
  end if;
  with rows as (
    select
      case
        when exists(select 1 from own_business.collection_statement_reference_collisions c where c.statement_row_id=r.id)
         and not exists(
           select 1 from own_business.collection_statement_reference_collisions c
           join lateral (
             select e.event_type,e.canonical_statement_row_id
             from own_business.collection_statement_collision_resolution_events e
             where e.collision_group_fingerprint=c.collision_group_fingerprint
             order by e.created_at desc,e.id desc limit 1
           ) latest on true
           where c.statement_row_id=r.id and latest.event_type='resolve' and latest.canonical_statement_row_id=r.id
         ) then 'duplicate_reference_collision'
        else r.match_status
      end as effective_match_status,
      r.statement_amount,
      greatest(0,floor(extract(epoch from (statement_timestamp()-coalesce(r.posted_at,i.imported_at)))/86400))::integer as age_days
    from own_business.collection_statement_rows r
    join own_business.collection_statement_imports i on i.id=r.import_id
    where r.import_id=p_import_id
  ), pending as (
    select * from rows
    where effective_match_status in ('matched_candidate','unmatched','ambiguous','amount_variance','duplicate_reference_collision')
  )
  select jsonb_build_object(
    'pending_count',(select count(*) from pending),
    'pending_amount',coalesce((select sum(statement_amount) from pending),0),
    'candidate_count',(select count(*) from pending where effective_match_status='matched_candidate'),
    'unmatched_count',(select count(*) from pending where effective_match_status='unmatched'),
    'ambiguous_count',(select count(*) from pending where effective_match_status='ambiguous'),
    'amount_variance_count',(select count(*) from pending where effective_match_status='amount_variance'),
    'duplicate_collision_count',(select count(*) from pending where effective_match_status='duplicate_reference_collision'),
    'age_0_1_days_count',(select count(*) from pending where age_days between 0 and 1),
    'age_2_7_days_count',(select count(*) from pending where age_days between 2 and 7),
    'age_8_30_days_count',(select count(*) from pending where age_days between 8 and 30),
    'age_31_plus_days_count',(select count(*) from pending where age_days>=31),
    'oldest_pending_age_days',coalesce((select max(age_days) from pending),0),
    'as_of',statement_timestamp()
  ) into v_result;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_collection_statement_aging(uuid) from public,anon,authenticated;
grant execute on function private.admin_get_own_collection_statement_aging(uuid) to authenticated;

create or replace function public.admin_get_own_collection_statement_aging(p_import_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_collection_statement_aging($1) $$;

revoke all on function public.admin_get_own_collection_statement_aging(uuid) from public,anon;
grant execute on function public.admin_get_own_collection_statement_aging(uuid) to authenticated;

comment on function private.admin_get_own_collection_statement_aging(uuid) is
'Finance-authorized read-only statement reconciliation ageing summary. Age is elapsed whole days from statement posted_at, falling back to import timestamp. Candidate rows are explicitly still pending confirmation; no settlement or match is inferred.';
