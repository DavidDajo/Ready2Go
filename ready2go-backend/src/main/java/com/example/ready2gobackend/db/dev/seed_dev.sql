-- DEV ONLY seed data for testing in Postman. Run in pgAdmin on the ready2go database.
-- Fictional companies. Trips are relative to "now", so re-run it when the dates go stale.

INSERT INTO company (name) VALUES ('Demo Bus Skopje'), ('Demo Express Ohrid');

INSERT INTO bus_route (from_city, to_city) VALUES
                                               ('Skopje','Ohrid'), ('Ohrid','Skopje'),
                                               ('Skopje','Bitola'), ('Bitola','Skopje');

-- Skopje -> Ohrid / Ohrid -> Skopje, Demo Bus Skopje (company 1): tomorrow and the day after
INSERT INTO trip (route_id, company_id, departure_time, arrival_time, total_seats, available_seats, price, return_price)
SELECT r.id, c.id, d.dep, d.dep + interval '3 hours', 40, 40, p.price, p.ret
FROM bus_route r
    JOIN company c ON c.name = 'Demo Bus Skopje'
    CROSS JOIN LATERAL (VALUES
    (date_trunc('day', localtimestamp) + interval '1 day 8 hours'),
    (date_trunc('day', localtimestamp) + interval '1 day 15 hours'),
    (date_trunc('day', localtimestamp) + interval '2 days 8 hours'),
    (date_trunc('day', localtimestamp) + interval '2 days 15 hours'),
    (date_trunc('day', localtimestamp) + interval '5 days 8 hours')
    ) AS d(dep)
    CROSS JOIN LATERAL (SELECT 600.00::numeric AS price, 1000.00::numeric AS ret) p
WHERE (r.from_city, r.to_city) IN (('Skopje','Ohrid'), ('Ohrid','Skopje'));

-- Skopje -> Bitola, Demo Express Ohrid (company 2)
INSERT INTO trip (route_id, company_id, departure_time, arrival_time, total_seats, available_seats, price, return_price)
SELECT r.id, c.id, date_trunc('day', localtimestamp) + interval '1 day 10 hours',
    date_trunc('day', localtimestamp) + interval '1 day 12 hours 30 minutes', 40, 40, 500.00, 850.00
FROM bus_route r, company c
WHERE r.from_city = 'Skopje' AND r.to_city = 'Bitola' AND c.name = 'Demo Express Ohrid';

-- Leaves in ~1 hour: valid for the driver QR scan test (boarding opens 2h before)
INSERT INTO trip (route_id, company_id, departure_time, arrival_time, total_seats, available_seats, price, return_price)
SELECT r.id, c.id, localtimestamp + interval '1 hour', localtimestamp + interval '4 hours', 40, 40, 600.00, 1000.00
FROM bus_route r, company c
WHERE r.from_city = 'Skopje' AND r.to_city = 'Ohrid' AND c.name = 'Demo Bus Skopje';

-- Only 2 seats: sold-out test (Skopje -> Bitola, 3 days ahead)
INSERT INTO trip (route_id, company_id, departure_time, arrival_time, total_seats, available_seats, price, return_price)
SELECT r.id, c.id, date_trunc('day', localtimestamp) + interval '3 days 9 hours',
    date_trunc('day', localtimestamp) + interval '3 days 11 hours 30 minutes', 2, 2, 500.00, 850.00
FROM bus_route r, company c
WHERE r.from_city = 'Skopje' AND r.to_city = 'Bitola' AND c.name = 'Demo Express Ohrid';

-- Promote users AFTER registering them through POST /api/auth/register:
-- UPDATE app_user SET role = 'ADMIN'  WHERE email = 'admin@test.com';
-- UPDATE app_user SET role = 'DRIVER' WHERE email = 'driver@test.com';
