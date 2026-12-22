-- Starting services and PLACEHOLDER prices (PRD v1.0 section 13). Admin edits these later.
-- Prices include Vidhilok's margin (₹500 small / ₹1,000 large) and exclude the kit.
-- Brahman Bhoj price is per Brahman; its margin is ₹1,000 per booking.

INSERT INTO services (id, kind, name, duration_min, sort_order, updated_at) VALUES
 ('satyanarayan-katha',   'home_puja',    '{"mai":"सत्यनारायण कथा","hi":"सत्यनारायण कथा","en":"Satyanarayan Katha"}', 120, 1, unixepoch()*1000),
 ('griha-pravesh',        'home_puja',    '{"mai":"गृह प्रवेश","hi":"गृह प्रवेश","en":"Griha Pravesh"}', 210, 2, unixepoch()*1000),
 ('rudrabhishek',         'home_puja',    '{"mai":"रुद्राभिषेक","hi":"रुद्राभिषेक","en":"Rudrabhishek"}', 120, 3, unixepoch()*1000),
 ('mundan',               'home_puja',    '{"mai":"मुंडन संस्कार","hi":"मुंडन संस्कार","en":"Mundan Sanskar"}', 210, 4, unixepoch()*1000),
 ('upanayan',             'home_puja',    '{"mai":"उपनयन","hi":"उपनयन (जनेऊ)","en":"Upanayan (Janeu)"}', 480, 5, unixepoch()*1000),
 ('vivah',                'home_puja',    '{"mai":"विवाह","hi":"विवाह","en":"Vivah"}', 600, 6, unixepoch()*1000),
 ('namkaran',             'home_puja',    '{"mai":"नामकरण","hi":"नामकरण","en":"Namkaran"}', 90, 7, unixepoch()*1000),
 ('annaprashan',          'home_puja',    '{"mai":"अन्नप्राशन","hi":"अन्नप्राशन","en":"Annaprashan"}', 90, 8, unixepoch()*1000),
 ('bhoomi-pujan',         'home_puja',    '{"mai":"भूमि पूजन / वास्तु शांति","hi":"भूमि पूजन / वास्तु शांति","en":"Bhoomi Pujan / Vastu Shanti"}', 150, 9, unixepoch()*1000),
 ('durga-saptashati-path','home_puja',    '{"mai":"दुर्गा सप्तशती पाठ","hi":"दुर्गा सप्तशती पाठ","en":"Durga Saptashati Path"}', 240, 10, unixepoch()*1000),
 ('sundarkand-path',      'home_puja',    '{"mai":"सुन्दरकाण्ड पाठ","hi":"सुन्दरकाण्ड पाठ","en":"Sundarkand Path"}', 150, 11, unixepoch()*1000),
 ('navgraha-shanti',      'home_puja',    '{"mai":"नवग्रह शांति","hi":"नवग्रह शांति","en":"Navgraha Shanti"}', 150, 12, unixepoch()*1000),
 ('maha-mrityunjaya-jaap','home_puja',    '{"mai":"महामृत्युंजय जाप","hi":"महामृत्युंजय जाप","en":"Maha Mrityunjaya Jaap"}', 1440, 13, unixepoch()*1000),
 ('lakshmi-ganesh-puja',  'home_puja',    '{"mai":"लक्ष्मी–गणेश पूजा","hi":"लक्ष्मी–गणेश पूजा","en":"Lakshmi–Ganesh Puja"}', 90, 14, unixepoch()*1000),
 ('barsi-shraddh',        'home_puja',    '{"mai":"बरखी / वार्षिक श्राद्ध","hi":"बरसी / वार्षिक श्राद्ध","en":"Barsi / Annual Shraddh"}', 180, 15, unixepoch()*1000),
 ('ekadasha-dvadasha',    'home_puja',    '{"mai":"एकादशाह–द्वादशाह","hi":"एकादशाह–द्वादशाह","en":"Ekadasha–Dvadasha"}', 480, 16, unixepoch()*1000),
 ('kojagara-madhushravani','home_puja',   '{"mai":"कोजागरा / मधुश्रावणी पूजा","hi":"कोजागरा / मधुश्रावणी पूजा","en":"Kojagara / Madhushravani Puja"}', 150, 17, unixepoch()*1000),
 ('brahman-bhoj',         'brahman_bhoj', '{"mai":"ब्राह्मण भोज","hi":"ब्राह्मण भोज","en":"Brahman Bhoj"}', 240, 18, unixepoch()*1000);

-- prices: (service, tier, dakshina incl. margin, margin) in paise — one insert per service (D1 limits compound inserts)
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('satyanarayan-katha', 'delhi_ncr', 310000, 50000, unixepoch()*1000),
 ('satyanarayan-katha', 'patna', 210000, 50000, unixepoch()*1000),
 ('satyanarayan-katha', 'bihar_other', 180000, 50000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('griha-pravesh', 'delhi_ncr', 610000, 100000, unixepoch()*1000),
 ('griha-pravesh', 'patna', 450000, 100000, unixepoch()*1000),
 ('griha-pravesh', 'bihar_other', 350000, 100000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('rudrabhishek', 'delhi_ncr', 350000, 50000, unixepoch()*1000),
 ('rudrabhishek', 'patna', 250000, 50000, unixepoch()*1000),
 ('rudrabhishek', 'bihar_other', 210000, 50000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('mundan', 'delhi_ncr', 510000, 100000, unixepoch()*1000),
 ('mundan', 'patna', 380000, 100000, unixepoch()*1000),
 ('mundan', 'bihar_other', 310000, 100000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('upanayan', 'delhi_ncr', 1500000, 100000, unixepoch()*1000),
 ('upanayan', 'patna', 1100000, 100000, unixepoch()*1000),
 ('upanayan', 'bihar_other', 850000, 100000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('vivah', 'delhi_ncr', 2100000, 100000, unixepoch()*1000),
 ('vivah', 'patna', 1500000, 100000, unixepoch()*1000),
 ('vivah', 'bihar_other', 1100000, 100000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('namkaran', 'delhi_ncr', 250000, 50000, unixepoch()*1000),
 ('namkaran', 'patna', 180000, 50000, unixepoch()*1000),
 ('namkaran', 'bihar_other', 150000, 50000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('annaprashan', 'delhi_ncr', 250000, 50000, unixepoch()*1000),
 ('annaprashan', 'patna', 180000, 50000, unixepoch()*1000),
 ('annaprashan', 'bihar_other', 150000, 50000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('bhoomi-pujan', 'delhi_ncr', 410000, 50000, unixepoch()*1000),
 ('bhoomi-pujan', 'patna', 310000, 50000, unixepoch()*1000),
 ('bhoomi-pujan', 'bihar_other', 250000, 50000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('durga-saptashati-path', 'delhi_ncr', 510000, 100000, unixepoch()*1000),
 ('durga-saptashati-path', 'patna', 380000, 100000, unixepoch()*1000),
 ('durga-saptashati-path', 'bihar_other', 310000, 100000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('sundarkand-path', 'delhi_ncr', 280000, 50000, unixepoch()*1000),
 ('sundarkand-path', 'patna', 210000, 50000, unixepoch()*1000),
 ('sundarkand-path', 'bihar_other', 180000, 50000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('navgraha-shanti', 'delhi_ncr', 350000, 50000, unixepoch()*1000),
 ('navgraha-shanti', 'patna', 250000, 50000, unixepoch()*1000),
 ('navgraha-shanti', 'bihar_other', 210000, 50000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('maha-mrityunjaya-jaap', 'delhi_ncr', 2100000, 100000, unixepoch()*1000),
 ('maha-mrityunjaya-jaap', 'patna', 1500000, 100000, unixepoch()*1000),
 ('maha-mrityunjaya-jaap', 'bihar_other', 1100000, 100000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('lakshmi-ganesh-puja', 'delhi_ncr', 210000, 50000, unixepoch()*1000),
 ('lakshmi-ganesh-puja', 'patna', 150000, 50000, unixepoch()*1000),
 ('lakshmi-ganesh-puja', 'bihar_other', 120000, 50000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('barsi-shraddh', 'delhi_ncr', 310000, 50000, unixepoch()*1000),
 ('barsi-shraddh', 'patna', 210000, 50000, unixepoch()*1000),
 ('barsi-shraddh', 'bihar_other', 180000, 50000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('ekadasha-dvadasha', 'delhi_ncr', 1100000, 100000, unixepoch()*1000),
 ('ekadasha-dvadasha', 'patna', 750000, 100000, unixepoch()*1000),
 ('ekadasha-dvadasha', 'bihar_other', 550000, 100000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('kojagara-madhushravani', 'delhi_ncr', 310000, 50000, unixepoch()*1000),
 ('kojagara-madhushravani', 'patna', 210000, 50000, unixepoch()*1000),
 ('kojagara-madhushravani', 'bihar_other', 180000, 50000, unixepoch()*1000);
INSERT INTO prices (service_id, city_tier, dakshina_paise, margin_paise, updated_at) VALUES
 ('brahman-bhoj', 'delhi_ncr', 110000, 100000, unixepoch()*1000),
 ('brahman-bhoj', 'patna', 75100, 100000, unixepoch()*1000),
 ('brahman-bhoj', 'bihar_other', 50100, 100000, unixepoch()*1000);
