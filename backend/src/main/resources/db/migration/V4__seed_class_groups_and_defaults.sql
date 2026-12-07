INSERT INTO class_groups (code, min_class, max_class, description)
VALUES
    ('STREAM_CHOICE', 8, 10, 'Classes 8-10: Stream exploration suggestions (Science / Commerce / Humanities / Vocational)'),
    ('STREAM_CHOSEN', 11, 12, 'Classes 11-12: Degree, career pathways, and exam-preparation habits for chosen stream')
ON CONFLICT (code) DO NOTHING;

INSERT INTO schools (name, code, city, board, is_custom, max_tests_per_day, tmt_retake_days, active)
VALUES
    ('Kendriya Vidyalaya Sample Campus', 'KV-SAMPLE-01', 'New Delhi', 'CBSE', FALSE, 1, 30, TRUE),
    ('Rajkiya Sarvodaya Bal Vidyalaya (Hindi Medium)', 'RSBV-SAMPLE-02', 'Patna', 'BSEB', FALSE, 1, 30, TRUE),
    ('St. Xavier Model High School', 'SXHS-SAMPLE-03', 'Jaipur', 'ICSE', FALSE, 1, 30, TRUE)
ON CONFLICT (code) DO NOTHING;

INSERT INTO test_definitions (code, module_type, version, name_en, name_hi, description_en, description_hi, estimated_minutes, question_count, active)
VALUES
    (
        'PTI-DRAFT-2',
        'QUESTIONNAIRE',
        '2.0-DRAFT',
        'Personality Preferences Questionnaire',
        'व्यक्तित्व प्राथमिकता प्रश्नावली',
        '120 forced-choice pairs in 4 blocks of 30 items exploring your everyday work and study preferences. No right or wrong answers.',
        '30-30 प्रश्नों के 4 खंडों में 120 प्रश्न जो आपकी रोज़मर्रा की कार्य और अध्ययन प्राथमिकताओं को समझते हैं। कोई सही या ग़लत उत्तर नहीं है।',
        35,
        120,
        TRUE
    ),
    (
        'TMT-V1',
        'TMT',
        '1.0',
        'Trail Making Activity (Focus & Switching)',
        'ट्रेल मेकिंग गतिविधि (एकाग्रता और बदलाव)',
        'Interactive sequence-following (Part A) and number-letter switching (Part B) activity. Requires a tablet or laptop screen (768px+).',
        'संख्या क्रम (भाग A) और संख्या-अक्षर बदलाव (भाग B) की स्क्रीन गतिविधि। इसके लिए कम से कम 768px स्क्रीन वाले टैबलेट या लैपटॉप की आवश्यकता है।',
        10,
        50,
        TRUE
    )
ON CONFLICT (code) DO NOTHING;

