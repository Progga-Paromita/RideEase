INSERT INTO roles (name) VALUES
('ROLE_PASSENGER'),
('ROLE_DRIVER'),
('ROLE_ADMIN');

INSERT INTO pricing_settings (base_fare, bike_per_km, car_per_km, commission_percent)
VALUES (30.00, 12.00, 25.00, 15.00);

INSERT INTO places (name, area, latitude, longitude, active) VALUES
('KUET Main Gate', 'Fulbarigate', 22.9005, 89.5024, TRUE),
('Fulbarigate Bus Stand', 'Fulbarigate', 22.8982, 89.5089, TRUE),
('Daulatpur Mohsin More', 'Daulatpur', 22.8756, 89.5231, TRUE),
('Khalishpur New Market', 'Khalishpur', 22.8512, 89.5380, TRUE),
('Boyra College More', 'Boyra', 22.8375, 89.5342, TRUE),
('Shibbari More', 'Sonadanga', 22.8203, 89.5533, TRUE),
('Sonadanga Bus Terminal', 'Sonadanga', 22.8169, 89.5440, TRUE),
('Khulna Railway Station', 'Station Road', 22.8152, 89.5647, TRUE),
('Dakbangla More', 'Downtown Khulna', 22.8124, 89.5628, TRUE),
('Moylapota More', 'Moylapota', 22.8110, 89.5539, TRUE),
('Gallamari Bridge', 'Gallamari', 22.7995, 89.5398, TRUE),
('Rupsha Ghat', 'Rupsha', 22.8032, 89.5761, TRUE);
