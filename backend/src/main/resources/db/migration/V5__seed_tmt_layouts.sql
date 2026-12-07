INSERT INTO tmt_layouts (part_type, version, canvas_width, canvas_height, nodes, active)
VALUES
(
    'PRACTICE_A',
    'v1',
    900,
    600,
    '[
      {"seq": 1, "labelEn": "1", "labelHi": "1", "x": 450, "y": 300},
      {"seq": 2, "labelEn": "2", "labelHi": "2", "x": 620, "y": 210},
      {"seq": 3, "labelEn": "3", "labelHi": "3", "x": 740, "y": 360},
      {"seq": 4, "labelEn": "4", "labelHi": "4", "x": 540, "y": 460},
      {"seq": 5, "labelEn": "5", "labelHi": "5", "x": 310, "y": 450},
      {"seq": 6, "labelEn": "6", "labelHi": "6", "x": 160, "y": 330},
      {"seq": 7, "labelEn": "7", "labelHi": "7", "x": 240, "y": 150},
      {"seq": 8, "labelEn": "8", "labelHi": "8", "x": 460, "y": 115}
    ]'::jsonb,
    TRUE
),
(
    'PRACTICE_B',
    'v1',
    900,
    600,
    '[
      {"seq": 1, "labelEn": "1", "labelHi": "1", "x": 440, "y": 295},
      {"seq": 2, "labelEn": "A", "labelHi": "अ", "x": 635, "y": 230},
      {"seq": 3, "labelEn": "2", "labelHi": "2", "x": 585, "y": 455},
      {"seq": 4, "labelEn": "B", "labelHi": "ब", "x": 305, "y": 445},
      {"seq": 5, "labelEn": "3", "labelHi": "3", "x": 205, "y": 270},
      {"seq": 6, "labelEn": "C", "labelHi": "स", "x": 335, "y": 130},
      {"seq": 7, "labelEn": "4", "labelHi": "4", "x": 680, "y": 120},
      {"seq": 8, "labelEn": "D", "labelHi": "द", "x": 765, "y": 405}
    ]'::jsonb,
    TRUE
),
(
    'TEST_A',
    'v1',
    900,
    600,
    '[
      {"seq": 1, "labelEn": "1", "labelHi": "1", "x": 455, "y": 295},
      {"seq": 2, "labelEn": "2", "labelHi": "2", "x": 605, "y": 190},
      {"seq": 3, "labelEn": "3", "labelHi": "3", "x": 775, "y": 285},
      {"seq": 4, "labelEn": "4", "labelHi": "4", "x": 635, "y": 405},
      {"seq": 5, "labelEn": "5", "labelHi": "5", "x": 465, "y": 515},
      {"seq": 6, "labelEn": "6", "labelHi": "6", "x": 290, "y": 420},
      {"seq": 7, "labelEn": "7", "labelHi": "7", "x": 125, "y": 520},
      {"seq": 8, "labelEn": "8", "labelHi": "8", "x": 100, "y": 310},
      {"seq": 9, "labelEn": "9", "labelHi": "9", "x": 265, "y": 195},
      {"seq": 10, "labelEn": "10", "labelHi": "10", "x": 120, "y": 85},
      {"seq": 11, "labelEn": "11", "labelHi": "11", "x": 295, "y": 75},
      {"seq": 12, "labelEn": "12", "labelHi": "12", "x": 440, "y": 175},
      {"seq": 13, "labelEn": "13", "labelHi": "13", "x": 460, "y": 70},
      {"seq": 14, "labelEn": "14", "labelHi": "14", "x": 635, "y": 80},
      {"seq": 15, "labelEn": "15", "labelHi": "15", "x": 800, "y": 90},
      {"seq": 16, "labelEn": "16", "labelHi": "16", "x": 790, "y": 195},
      {"seq": 17, "labelEn": "17", "labelHi": "17", "x": 795, "y": 410},
      {"seq": 18, "labelEn": "18", "labelHi": "18", "x": 775, "y": 530},
      {"seq": 19, "labelEn": "19", "labelHi": "19", "x": 610, "y": 525},
      {"seq": 20, "labelEn": "20", "labelHi": "20", "x": 430, "y": 410},
      {"seq": 21, "labelEn": "21", "labelHi": "21", "x": 280, "y": 530},
      {"seq": 22, "labelEn": "22", "labelHi": "22", "x": 260, "y": 305},
      {"seq": 23, "labelEn": "23", "labelHi": "23", "x": 110, "y": 425},
      {"seq": 24, "labelEn": "24", "labelHi": "24", "x": 115, "y": 195},
      {"seq": 25, "labelEn": "25", "labelHi": "25", "x": 625, "y": 300}
    ]'::jsonb,
    TRUE
),
(
    'TEST_B',
    'v1',
    900,
    600,
    '[
      {"seq": 1, "labelEn": "1", "labelHi": "1", "x": 445, "y": 300},
      {"seq": 2, "labelEn": "A", "labelHi": "अ", "x": 285, "y": 190},
      {"seq": 3, "labelEn": "2", "labelHi": "2", "x": 620, "y": 195},
      {"seq": 4, "labelEn": "B", "labelHi": "ब", "x": 630, "y": 410},
      {"seq": 5, "labelEn": "3", "labelHi": "3", "x": 270, "y": 420},
      {"seq": 6, "labelEn": "C", "labelHi": "स", "x": 115, "y": 305},
      {"seq": 7, "labelEn": "4", "labelHi": "4", "x": 120, "y": 90},
      {"seq": 8, "labelEn": "D", "labelHi": "द", "x": 455, "y": 75},
      {"seq": 9, "labelEn": "5", "labelHi": "5", "x": 795, "y": 85},
      {"seq": 10, "labelEn": "E", "labelHi": "इ", "x": 790, "y": 300},
      {"seq": 11, "labelEn": "6", "labelHi": "6", "x": 785, "y": 525},
      {"seq": 12, "labelEn": "F", "labelHi": "फ", "x": 450, "y": 520},
      {"seq": 13, "labelEn": "7", "labelHi": "7", "x": 110, "y": 525},
      {"seq": 14, "labelEn": "G", "labelHi": "ग", "x": 115, "y": 195},
      {"seq": 15, "labelEn": "8", "labelHi": "8", "x": 290, "y": 80},
      {"seq": 16, "labelEn": "H", "labelHi": "ह", "x": 445, "y": 180},
      {"seq": 17, "labelEn": "9", "labelHi": "9", "x": 630, "y": 80},
      {"seq": 18, "labelEn": "I", "labelHi": "ई", "x": 795, "y": 195},
      {"seq": 19, "labelEn": "10", "labelHi": "10", "x": 615, "y": 305},
      {"seq": 20, "labelEn": "J", "labelHi": "ज", "x": 790, "y": 415},
      {"seq": 21, "labelEn": "11", "labelHi": "11", "x": 620, "y": 525},
      {"seq": 22, "labelEn": "K", "labelHi": "क", "x": 440, "y": 415},
      {"seq": 23, "labelEn": "12", "labelHi": "12", "x": 280, "y": 525},
      {"seq": 24, "labelEn": "L", "labelHi": "ल", "x": 115, "y": 415},
      {"seq": 25, "labelEn": "13", "labelHi": "13", "x": 270, "y": 300}
    ]'::jsonb,
    TRUE
)
ON CONFLICT (part_type, version) DO NOTHING;

