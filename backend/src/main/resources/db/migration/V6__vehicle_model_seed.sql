-- Common electric cars in Europe as suggestions in the garage.
-- Values are rounded from manufacturer data and public spec sheets: usable (net) battery,
-- WLTP combined consumption, peak DC and AC charging power, kerb weight.
-- WLTP consumption is optimistic; real trips usually use more. Users can edit every value
-- for their own vehicle, and the planner adds temperature and elevation on top.
INSERT INTO vehicle_model (make, model, variant, year_from, usable_battery_kwh, consumption_kwh_100km, max_dc_kw, max_ac_kw, connectors, mass_kg) VALUES
('Tesla',      'Model 3',        'Long Range AWD',  2024, 75.0, 14.5, 250.0, 11.0, '{CCS2,TYPE2}', 1850),
('Tesla',      'Model Y',        'Long Range AWD',  2022, 75.0, 16.2, 250.0, 11.0, '{CCS2,TYPE2}', 1980),
('Volkswagen', 'ID.3',           'Pro S 77 kWh',    2023, 77.0, 15.9, 175.0, 11.0, '{CCS2,TYPE2}', 1950),
('Volkswagen', 'ID.4',           'Pro 77 kWh',      2023, 77.0, 17.0, 135.0, 11.0, '{CCS2,TYPE2}', 2120),
('Skoda',      'Enyaq',          '85',              2023, 77.0, 16.6, 135.0, 11.0, '{CCS2,TYPE2}', 2100),
('Audi',       'Q4 e-tron',      '45 quattro',      2023, 77.0, 17.0, 175.0, 11.0, '{CCS2,TYPE2}', 2200),
('Hyundai',    'Ioniq 5',        '84 kWh RWD',      2024, 80.0, 17.4, 235.0, 11.0, '{CCS2,TYPE2}', 2050),
('Kia',        'EV6',            '84 kWh RWD',      2024, 80.0, 16.5, 235.0, 11.0, '{CCS2,TYPE2}', 2000),
('BMW',        'i4',             'eDrive40',        2022, 81.0, 16.5, 205.0, 11.0, '{CCS2,TYPE2}', 2125),
('Mercedes-Benz', 'EQA',         '250+',            2023, 70.5, 16.0, 100.0, 11.0, '{CCS2,TYPE2}', 2000),
('Renault',    'Megane E-Tech',  'EV60',            2022, 60.0, 15.5, 130.0, 22.0, '{CCS2,TYPE2}', 1636),
('Renault',    '5 E-Tech',       '52 kWh',          2024, 52.0, 14.9, 100.0, 11.0, '{CCS2,TYPE2}', 1450),
('MG',         'MG4',            '64 kWh',          2022, 61.7, 16.0, 140.0, 11.0, '{CCS2,TYPE2}', 1685),
('Peugeot',    'e-208',          '51 kWh',          2023, 48.1, 15.0, 100.0, 11.0, '{CCS2,TYPE2}', 1530),
('Fiat',       '500e',           '42 kWh',          2020, 37.3, 14.3,  85.0, 11.0, '{CCS2,TYPE2}', 1365),
('BYD',        'Atto 3',         '60 kWh',          2022, 60.5, 15.6,  88.0, 11.0, '{CCS2,TYPE2}', 1750),
('Volvo',      'EX30',           'Extended Range',  2024, 64.0, 16.7, 153.0, 11.0, '{CCS2,TYPE2}', 1850),
('Nissan',     'Leaf',           'e+ 62 kWh',       2019, 59.0, 18.0,  70.0,  6.6, '{CHADEMO,TYPE2}', 1730);
