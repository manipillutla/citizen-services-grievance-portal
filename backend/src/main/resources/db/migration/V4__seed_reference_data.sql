-- V4: reference data required for the application to work (synthetic demo values)
-- Source: SRS v0.3 FR-04A, Appendix C.1, FD-02, FD-12, FD-13, FD-21, FD-31

INSERT INTO roles (code, name, description) VALUES
 ('CITIZEN',     'Citizen',            'Submits and tracks own complaints'),
 ('OFFICER',     'Officer',            'Processes assigned complaints'),
 ('MANAGER',     'Department Manager', 'Reviews, assigns and monitors department complaints'),
 ('SUPER_ADMIN', 'Super Admin',        'Configures the platform and has audited read access');

INSERT INTO departments (code, name, description, is_triage) VALUES
 ('ROADS',      'Roads and Engineering',        'Synthetic demo department', FALSE),
 ('SANITATION', 'Sanitation and Public Health', 'Synthetic demo department', FALSE),
 ('WATER',      'Water Supply',                 'Synthetic demo department', FALSE),
 ('LIGHTING',   'Electrical / Street Lighting', 'Synthetic demo department', FALSE),
 ('DRAINAGE',   'Drainage and Storm Water',     'Synthetic demo department', FALSE),
 ('FACILITIES', 'Parks and Public Facilities',  'Synthetic demo department', FALSE),
 ('PLANNING',   'Town Planning / Enforcement',  'Synthetic demo department', FALSE),
 ('TRIAGE',     'Central Triage',               'System department for complaints with no matching routing rule', TRUE);

INSERT INTO areas (code, name, sort_order) VALUES
 ('WARD_01', 'Demo Ward 01', 1), ('WARD_02', 'Demo Ward 02', 2),
 ('WARD_03', 'Demo Ward 03', 3), ('WARD_04', 'Demo Ward 04', 4),
 ('WARD_05', 'Demo Ward 05', 5), ('WARD_06', 'Demo Ward 06', 6),
 ('WARD_07', 'Demo Ward 07', 7), ('WARD_08', 'Demo Ward 08', 8);

-- FD-21: Mon-Fri 09:30-17:30 Asia/Kolkata
INSERT INTO sla_calendars (code, name, time_zone, working_days, day_start, day_end) VALUES
 ('DEFAULT', 'Default working calendar (Mon-Fri 09:30-17:30)', 'Asia/Kolkata', ARRAY[1,2,3,4,5]::SMALLINT[], '09:30', '17:30');

-- Synthetic demo holidays (editable by Super Admin)
INSERT INTO sla_calendar_holidays (calendar_id, holiday_date, description)
SELECT c.id, h.d::date, h.n FROM sla_calendars c,
 (VALUES ('2026-12-25', 'Demo holiday: Christmas Day'),
         ('2027-01-01', 'Demo holiday: New Year''s Day'),
         ('2027-01-26', 'Demo holiday: Republic Day'),
         ('2027-08-15', 'Demo holiday: Independence Day'),
         ('2027-10-02', 'Demo holiday: Gandhi Jayanti'),
         ('2027-12-25', 'Demo holiday: Christmas Day')) AS h(d, n)
WHERE c.code = 'DEFAULT';

-- FD-13 / FR-04E demonstration targets in business minutes (1 business day = 480 minutes)
INSERT INTO sla_policies (code, name, priority, calendar_id, first_response_minutes, resolution_minutes)
SELECT p.code, p.name, p.priority, c.id, p.fr, p.res
FROM sla_calendars c,
 (VALUES ('SLA_URGENT', 'Urgent',  'URGENT',  240,  480),
         ('SLA_HIGH',   'High',    'HIGH',    480, 1440),
         ('SLA_NORMAL', 'Normal',  'NORMAL',  960, 3360),
         ('SLA_LOW',    'Low',     'LOW',    1440, 7200)) AS p(code, name, priority, fr, res)
WHERE c.code = 'DEFAULT';

-- FD-31: base priority by policy; uplifts are applied from intake answers
INSERT INTO priority_policies (code, name, default_priority) VALUES
 ('PRIORITY_LOW',    'Low base priority',    'LOW'),
 ('PRIORITY_NORMAL', 'Normal base priority', 'NORMAL'),
 ('PRIORITY_HIGH',   'High base priority',   'HIGH');

INSERT INTO categories (code, name, sort_order) VALUES
 ('ROAD',     'Roads and transportation',                  1),
 ('WASTE',    'Sanitation and waste management',           2),
 ('WATER',    'Water supply (public infrastructure)',      3),
 ('LIGHT',    'Public street lighting',                    4),
 ('DRAIN',    'Drainage and flooding',                     5),
 ('FACILITY', 'Public facilities and open spaces',         6),
 ('PLAN',     'Town planning and public-space obstruction',7);

-- (category, code, name, base policy, emergency guidance, safety q, multiple-locations q, facility-outage q)
INSERT INTO subcategories (category_id, code, name, sort_order, priority_policy_id,
                           emergency_guidance_required, ask_safety_risk, ask_multiple_locations, ask_facility_outage)
SELECT c.id, v.code, v.name, v.ord, p.id, v.emerg, v.safety, v.multi, v.outage
FROM (VALUES
 ('ROAD','ROAD_POTHOLE',        'Pothole / damaged road surface',                         1,'PRIORITY_NORMAL',FALSE,TRUE, FALSE,FALSE),
 ('ROAD','ROAD_FOOTPATH',       'Damaged footpath',                                       2,'PRIORITY_NORMAL',FALSE,TRUE, FALSE,FALSE),
 ('ROAD','ROAD_BLOCKED',        'Blocked public road',                                    3,'PRIORITY_HIGH',  FALSE,TRUE, TRUE, FALSE),
 ('ROAD','ROAD_SIGN_SIGNAL',    'Damaged road sign or public traffic signal',             4,'PRIORITY_NORMAL',FALSE,TRUE, FALSE,FALSE),
 ('ROAD','ROAD_OBSTRUCTION',    'Temporary obstruction (fallen tree, debris) on road or roadside',5,'PRIORITY_NORMAL',FALSE,TRUE,FALSE,FALSE),
 ('WASTE','WASTE_MISSED',       'Missed garbage collection',                              1,'PRIORITY_NORMAL',FALSE,FALSE,TRUE, FALSE),
 ('WASTE','WASTE_BIN_OVERFLOW', 'Overflowing public bin',                                 2,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,FALSE),
 ('WASTE','WASTE_DUMPING',      'Illegal dumping on public land',                         3,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,FALSE),
 ('WASTE','WASTE_CLEANLINESS',  'Public-area cleanliness',                                4,'PRIORITY_LOW',   FALSE,FALSE,FALSE,FALSE),
 ('WASTE','WASTE_TOILET_CLEAN', 'Public toilet cleaning',                                 5,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,TRUE),
 ('WASTE','WASTE_MOSQUITO',     'Mosquito-breeding waste or stagnant refuse',             6,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,FALSE),
 ('WATER','WATER_LEAK',         'Public water-pipe leakage',                              1,'PRIORITY_NORMAL',FALSE,FALSE,TRUE, FALSE),
 ('WATER','WATER_TAP_DAMAGED',  'Damaged public tap',                                     2,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,FALSE),
 ('WATER','WATER_LOW_PRESSURE', 'Low pressure at a public supply point',                  3,'PRIORITY_NORMAL',FALSE,FALSE,TRUE, FALSE),
 ('WATER','WATER_INTERRUPTION', 'Interruption at a public or community supply point',     4,'PRIORITY_HIGH',  FALSE,FALSE,TRUE, TRUE),
 ('WATER','WATER_CONTAMINATION','Suspected contamination in a public supply source',      5,'PRIORITY_HIGH',  TRUE, TRUE, TRUE, FALSE),
 ('LIGHT','LIGHT_NOT_WORKING',  'Streetlight not working',                                1,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,FALSE),
 ('LIGHT','LIGHT_MULTIPLE_OUT', 'Multiple lights out on a road',                          2,'PRIORITY_NORMAL',FALSE,FALSE,TRUE, FALSE),
 ('LIGHT','LIGHT_POLE_DAMAGED', 'Damaged public lighting pole',                           3,'PRIORITY_NORMAL',FALSE,TRUE, FALSE,FALSE),
 ('LIGHT','LIGHT_EXPOSED_WIRING','Exposed or damaged wiring on public lighting infrastructure',4,'PRIORITY_HIGH',TRUE,TRUE,FALSE,FALSE),
 ('DRAIN','DRAIN_BLOCKED',      'Blocked storm-water drain',                              1,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,FALSE),
 ('DRAIN','DRAIN_OVERFLOW',     'Overflowing public drain',                               2,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,FALSE),
 ('DRAIN','DRAIN_SEWAGE',       'Sewage overflow in a public area',                       3,'PRIORITY_HIGH',  FALSE,TRUE, FALSE,FALSE),
 ('DRAIN','DRAIN_STAGNATION',   'Rainwater stagnation',                                   4,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,FALSE),
 ('DRAIN','DRAIN_COVER',        'Damaged or missing drain cover',                         5,'PRIORITY_HIGH',  TRUE, TRUE, FALSE,FALSE),
 ('DRAIN','DRAIN_ROAD_FLOOD',   'Localised public-road flooding',                         6,'PRIORITY_HIGH',  FALSE,TRUE, TRUE, FALSE),
 ('FACILITY','FAC_PARK',        'Park maintenance',                                       1,'PRIORITY_LOW',   FALSE,FALSE,FALSE,FALSE),
 ('FACILITY','FAC_PLAYGROUND',  'Damaged playground equipment',                           2,'PRIORITY_NORMAL',FALSE,TRUE, FALSE,FALSE),
 ('FACILITY','FAC_TOILET_DAMAGE','Public toilet structural damage',                       3,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,TRUE),
 ('FACILITY','FAC_COMMUNITY_HALL','Community hall maintenance',                           4,'PRIORITY_LOW',   FALSE,FALSE,FALSE,FALSE),
 ('FACILITY','FAC_SEATING',     'Damaged public seating or fixtures',                     5,'PRIORITY_LOW',   FALSE,FALSE,FALSE,FALSE),
 ('PLAN','PLAN_DEBRIS',         'Construction debris on public land',                     1,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,FALSE),
 ('PLAN','PLAN_ENCROACHMENT',   'Encroachment or structure obstructing a public footpath or road',2,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,FALSE),
 ('PLAN','PLAN_UNAUTHORISED',   'Suspected unauthorised work affecting public space',     3,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,FALSE),
 ('PLAN','PLAN_CIVIC_ASSET',    'Damage to a public boundary or civic asset',             4,'PRIORITY_NORMAL',FALSE,FALSE,FALSE,FALSE)
) AS v(cat, code, name, ord, pol, emerg, safety, multi, outage)
JOIN categories c ON c.code = v.cat
JOIN priority_policies p ON p.code = v.pol;

-- Category-level routing rules (FR-04C). Unmatched complaints go to the TRIAGE department in application logic.
INSERT INTO routing_rules (category_id, department_id, rule_order)
SELECT c.id, d.id, 100
FROM (VALUES ('ROAD','ROADS'), ('WASTE','SANITATION'), ('WATER','WATER'), ('LIGHT','LIGHTING'),
             ('DRAIN','DRAINAGE'), ('FACILITY','FACILITIES'), ('PLAN','PLANNING')) AS m(cat, dep)
JOIN categories c ON c.code = m.cat
JOIN departments d ON d.code = m.dep;
