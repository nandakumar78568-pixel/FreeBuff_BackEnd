INSERT INTO admission_categories (id, code, name, active) VALUES
    (gen_random_uuid(), 'UG',            'Undergraduate admission', TRUE),
    (gen_random_uuid(), 'PG',            'Postgraduate admission',  TRUE),
    (gen_random_uuid(), 'LATERAL_ENTRY', 'Lateral entry',           TRUE),
    (gen_random_uuid(), 'QUOTA',         'Quota admission',         TRUE),
    (gen_random_uuid(), 'SCHOLARSHIP',   'Scholarship',             TRUE);
