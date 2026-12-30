-- Serialize collision resolution state transitions at the database boundary.
create or replace function private.guard_own_statement_collision_resolution_transition()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_latest_type text;
begin
  perform pg_advisory_xact_lock(hashtext(new.collision_group_fingerprint));
  select e.event_type into v_latest_type
  from own_business.collection_statement_collision_resolution_events e
  where e.collision_group_fingerprint=new.collision_group_fingerprint
  order by e.created_at desc,e.id desc
  limit 1;

  if new.event_type='resolve' and v_latest_type='resolve' then
    raise exception 'Collision group already has an active canonical row' using errcode='23505';
  end if;
  if new.event_type='reverse' and coalesce(v_latest_type,'')<>'resolve' then
    raise exception 'Collision group has no active resolution to reverse' using errcode='22023';
  end if;
  return new;
end;
$$;
revoke all on function private.guard_own_statement_collision_resolution_transition() from public,anon,authenticated;

drop trigger if exists own_statement_collision_resolution_transition_guard
  on own_business.collection_statement_collision_resolution_events;
create trigger own_statement_collision_resolution_transition_guard
before insert on own_business.collection_statement_collision_resolution_events
for each row execute function private.guard_own_statement_collision_resolution_transition();
