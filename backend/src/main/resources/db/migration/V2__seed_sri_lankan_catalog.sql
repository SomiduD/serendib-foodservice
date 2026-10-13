-- Phase 1 Seed Data: Authentic Sri Lankan B2B Foodservice Distribution Hubs, Products, and Multi-Batch Inventory

INSERT INTO warehouses (code, name, city, province, address, cold_storage, active) VALUES
('CMB-01', 'Peliyagoda Cold Hub', 'Colombo', 'Western Province', 'No. 42 Negombo Road, Peliyagoda, Colombo', TRUE, TRUE),
('KDY-01', 'Peradeniya Distribution Centre', 'Kandy', 'Central Province', 'No. 18 William Gopallawa Mawatha, Peradeniya, Kandy', TRUE, TRUE),
('GLE-01', 'Karapitiya Coastal Depot', 'Galle', 'Southern Province', 'No. 75 Wakwella Road, Karapitiya, Galle', TRUE, TRUE),
('NEG-01', 'Negombo Seafood & Dry Hub', 'Negombo', 'Western Province', 'No. 112 Chilaw Road, Kochchikade, Negombo', TRUE, TRUE);

INSERT INTO products (sku, name, category, unit, unit_price_lkr, perishable, description, active) VALUES
('SL-RICE-001', 'Polonnaruwa Keeri Samba Rice', 'RICE_GRAINS', '25kg Sack', 7850.00, FALSE, 'Premium aromatic Sri Lankan Keeri Samba rice ideal for biryani and rice & curry service.', TRUE),
('SL-RICE-002', 'Ruhunu Red Kekulu Rice', 'RICE_GRAINS', '25kg Sack', 5900.00, FALSE, 'Traditional unpolished red raw rice sourced from Southern Province mills.', TRUE),
('SL-RICE-003', 'Kurakkan (Finger Millet) Flour', 'RICE_GRAINS', '5kg Bag', 3200.00, FALSE, 'Stone-milled finger millet flour for roti, thalapa, and healthy breakfast menus.', TRUE),
('SL-SPIC-001', 'Ceylon Alba Cinnamon Quills', 'SPICES_CONDIMENTS', '1kg Pack', 11500.00, FALSE, 'True Cinnamomum verum Alba-grade quills from Matara estates.', TRUE),
('SL-SPIC-002', 'Jaffna Roasted Curry Powder', 'SPICES_CONDIMENTS', '2kg Tub', 4600.00, FALSE, 'Dark-roasted Northern Sri Lankan spice blend for seafood and meat curries.', TRUE),
('SL-SPIC-003', 'Ambul Thiyal Goraka Paste', 'SPICES_CONDIMENTS', '1kg Jar', 2450.00, TRUE, 'Ready-to-cook smoked Garcinia cambogia paste for Southern sour fish curry.', TRUE),
('SL-SEAF-001', 'Negombo Lagoon Jumbo Prawns', 'SEAFOOD_MEAT', '2kg Chilled Pack', 9800.00, TRUE, 'Freshly caught Grade-A lagoon prawns, deveined and ice-packed daily.', TRUE),
('SL-SEAF-002', 'Trincomalee Yellowfin Tuna Loins', 'SEAFOOD_MEAT', '5kg Vacuum Pack', 18500.00, TRUE, 'Sashimi-grade yellowfin tuna loins for grill, steak, and ambul thiyal prep.', TRUE),
('SL-DAIR-001', 'Kotmale Unsalted Culinary Butter', 'DAIRY_OILS', '2.5kg Block', 8900.00, TRUE, 'Rich Sri Lankan highland dairy butter for bakery and hotel kitchens.', TRUE),
('SL-DAIR-002', 'Cold-Pressed Ceylon Virgin Coconut Oil', 'DAIRY_OILS', '10L Can', 16200.00, FALSE, 'Pure white virgin coconut oil pressed in Kurunegala Coconut Triangle.', TRUE),
('SL-PROD-001', 'Nuwara Eliya Fresh Carrots', 'PRODUCE', '10kg Crate', 4200.00, TRUE, 'Crisp highland carrots harvested daily from Nuwara Eliya farms.', TRUE),
('SL-BEVR-001', 'Nuwara Eliya BOPF Catering Tea', 'BEVERAGES', '5kg Chest', 12400.00, FALSE, 'High-grown Ceylon Broken Orange Pekoe Fannings for hotel & restaurant service.', TRUE);

-- Seed multiple expiry batches per warehouse/product to demonstrate FEFO (earliest-expiring first)
-- Peliyagoda Cold Hub (CMB-01)
INSERT INTO inventory_batches (warehouse_id, product_id, batch_number, expiry_date, quantity_on_hand) VALUES
((SELECT id FROM warehouses WHERE code = 'CMB-01'), (SELECT id FROM products WHERE sku = 'SL-SEAF-001'), 'CMB-PRWN-2026A', CURRENT_DATE + INTERVAL '2 days', 12),
((SELECT id FROM warehouses WHERE code = 'CMB-01'), (SELECT id FROM products WHERE sku = 'SL-SEAF-001'), 'CMB-PRWN-2026B', CURRENT_DATE + INTERVAL '6 days', 25),
-- Intentionally expired batch to verify expired stock is excluded from available inventory
((SELECT id FROM warehouses WHERE code = 'CMB-01'), (SELECT id FROM products WHERE sku = 'SL-SEAF-001'), 'CMB-PRWN-EXPIRED', CURRENT_DATE - INTERVAL '2 days', 8),

((SELECT id FROM warehouses WHERE code = 'CMB-01'), (SELECT id FROM products WHERE sku = 'SL-SEAF-002'), 'CMB-TUNA-2026A', CURRENT_DATE + INTERVAL '3 days', 10),
((SELECT id FROM warehouses WHERE code = 'CMB-01'), (SELECT id FROM products WHERE sku = 'SL-SEAF-002'), 'CMB-TUNA-2026B', CURRENT_DATE + INTERVAL '8 days', 18),

((SELECT id FROM warehouses WHERE code = 'CMB-01'), (SELECT id FROM products WHERE sku = 'SL-RICE-001'), 'CMB-KEERI-2026A', CURRENT_DATE + INTERVAL '90 days', 60),
((SELECT id FROM warehouses WHERE code = 'CMB-01'), (SELECT id FROM products WHERE sku = 'SL-RICE-001'), 'CMB-KEERI-2026B', CURRENT_DATE + INTERVAL '180 days', 100),

((SELECT id FROM warehouses WHERE code = 'CMB-01'), (SELECT id FROM products WHERE sku = 'SL-DAIR-001'), 'CMB-BUTR-2026A', CURRENT_DATE + INTERVAL '14 days', 20),
((SELECT id FROM warehouses WHERE code = 'CMB-01'), (SELECT id FROM products WHERE sku = 'SL-DAIR-001'), 'CMB-BUTR-2026B', CURRENT_DATE + INTERVAL '45 days', 35),

((SELECT id FROM warehouses WHERE code = 'CMB-01'), (SELECT id FROM products WHERE sku = 'SL-SPIC-001'), 'CMB-CINN-2026A', CURRENT_DATE + INTERVAL '240 days', 40),
((SELECT id FROM warehouses WHERE code = 'CMB-01'), (SELECT id FROM products WHERE sku = 'SL-SPIC-002'), 'CMB-JAFN-2026A', CURRENT_DATE + INTERVAL '150 days', 50),
((SELECT id FROM warehouses WHERE code = 'CMB-01'), (SELECT id FROM products WHERE sku = 'SL-BEVR-001'), 'CMB-TEA-2026A', CURRENT_DATE + INTERVAL '300 days', 30);

-- Peradeniya Distribution Centre (KDY-01)
INSERT INTO inventory_batches (warehouse_id, product_id, batch_number, expiry_date, quantity_on_hand) VALUES
((SELECT id FROM warehouses WHERE code = 'KDY-01'), (SELECT id FROM products WHERE sku = 'SL-PROD-001'), 'KDY-CARR-2026A', CURRENT_DATE + INTERVAL '4 days', 30),
((SELECT id FROM warehouses WHERE code = 'KDY-01'), (SELECT id FROM products WHERE sku = 'SL-PROD-001'), 'KDY-CARR-2026B', CURRENT_DATE + INTERVAL '9 days', 45),
((SELECT id FROM warehouses WHERE code = 'KDY-01'), (SELECT id FROM products WHERE sku = 'SL-DAIR-001'), 'KDY-BUTR-2026A', CURRENT_DATE + INTERVAL '21 days', 28),
((SELECT id FROM warehouses WHERE code = 'KDY-01'), (SELECT id FROM products WHERE sku = 'SL-RICE-001'), 'KDY-KEERI-2026A', CURRENT_DATE + INTERVAL '120 days', 80),
((SELECT id FROM warehouses WHERE code = 'KDY-01'), (SELECT id FROM products WHERE sku = 'SL-BEVR-001'), 'KDY-TEA-2026A', CURRENT_DATE + INTERVAL '270 days', 50);

-- Karapitiya Coastal Depot (GLE-01)
INSERT INTO inventory_batches (warehouse_id, product_id, batch_number, expiry_date, quantity_on_hand) VALUES
((SELECT id FROM warehouses WHERE code = 'GLE-01'), (SELECT id FROM products WHERE sku = 'SL-SEAF-002'), 'GLE-TUNA-2026A', CURRENT_DATE + INTERVAL '2 days', 15),
((SELECT id FROM warehouses WHERE code = 'GLE-01'), (SELECT id FROM products WHERE sku = 'SL-SPIC-003'), 'GLE-GORK-2026A', CURRENT_DATE + INTERVAL '40 days', 35),
((SELECT id FROM warehouses WHERE code = 'GLE-01'), (SELECT id FROM products WHERE sku = 'SL-RICE-002'), 'GLE-REDK-2026A', CURRENT_DATE + INTERVAL '110 days', 70),
((SELECT id FROM warehouses WHERE code = 'GLE-01'), (SELECT id FROM products WHERE sku = 'SL-SPIC-001'), 'GLE-CINN-2026A', CURRENT_DATE + INTERVAL '220 days', 45);

-- Negombo Seafood & Dry Hub (NEG-01)
INSERT INTO inventory_batches (warehouse_id, product_id, batch_number, expiry_date, quantity_on_hand) VALUES
((SELECT id FROM warehouses WHERE code = 'NEG-01'), (SELECT id FROM products WHERE sku = 'SL-SEAF-001'), 'NEG-PRWN-2026A', CURRENT_DATE + INTERVAL '1 day', 18),
((SELECT id FROM warehouses WHERE code = 'NEG-01'), (SELECT id FROM products WHERE sku = 'SL-SEAF-001'), 'NEG-PRWN-2026B', CURRENT_DATE + INTERVAL '5 days', 40),
((SELECT id FROM warehouses WHERE code = 'NEG-01'), (SELECT id FROM products WHERE sku = 'SL-DAIR-002'), 'NEG-COCO-2026A', CURRENT_DATE + INTERVAL '200 days', 55),
((SELECT id FROM warehouses WHERE code = 'NEG-01'), (SELECT id FROM products WHERE sku = 'SL-RICE-003'), 'NEG-KURA-2026A', CURRENT_DATE + INTERVAL '130 days', 40);
