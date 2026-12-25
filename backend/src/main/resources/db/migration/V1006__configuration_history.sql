-- Keep previous versions of the live routing and priority configuration.
CREATE TABLE configuration_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    entity_type VARCHAR(40) NOT NULL,
    entity_id UUID NOT NULL,
    prior_state JSONB NOT NULL,
    superseded_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_configuration_history_entity ON configuration_history(entity_type,entity_id,superseded_at);
CREATE FUNCTION archive_configuration_change() RETURNS trigger AS $$
BEGIN
    INSERT INTO configuration_history(entity_type,entity_id,prior_state)
    VALUES (TG_TABLE_NAME,OLD.id,to_jsonb(OLD));
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
CREATE TRIGGER trg_priority_policy_history BEFORE UPDATE ON priority_policies
    FOR EACH ROW EXECUTE FUNCTION archive_configuration_change();
CREATE TRIGGER trg_routing_rule_history BEFORE UPDATE ON routing_rules
    FOR EACH ROW EXECUTE FUNCTION archive_configuration_change();
CREATE TRIGGER trg_sla_policy_history BEFORE UPDATE ON sla_policies
    FOR EACH ROW EXECUTE FUNCTION archive_configuration_change();
CREATE TRIGGER trg_sla_calendar_history BEFORE UPDATE ON sla_calendars
    FOR EACH ROW EXECUTE FUNCTION archive_configuration_change();
