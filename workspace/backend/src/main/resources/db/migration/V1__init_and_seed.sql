-- Deterministic warehouse cycle-count schema and synthetic seed (seed=202607884)
-- Generates exactly 80 warehouse bins, 120 SKUs, and 120 cycle-count items.

CREATE TABLE skus (
    id BIGSERIAL PRIMARY KEY,
    sku_code VARCHAR(32) NOT NULL UNIQUE,
    sku_name VARCHAR(120) NOT NULL,
    category VARCHAR(40) NOT NULL,
    uom VARCHAR(16) NOT NULL,
    unit_cost_cents INTEGER NOT NULL CHECK (unit_cost_cents > 0),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE warehouse_bins (
    id BIGSERIAL PRIMARY KEY,
    bin_code VARCHAR(32) NOT NULL UNIQUE,
    zone VARCHAR(8) NOT NULL,
    aisle VARCHAR(8) NOT NULL,
    rack VARCHAR(8) NOT NULL,
    level VARCHAR(8) NOT NULL,
    bin_status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE cycle_count_items (
    id BIGSERIAL PRIMARY KEY,
    bin_id BIGINT NOT NULL REFERENCES warehouse_bins(id),
    sku_id BIGINT NOT NULL REFERENCES skus(id),
    expected_qty INTEGER NOT NULL CHECK (expected_qty >= 0),
    counted_qty INTEGER CHECK (counted_qty IS NULL OR counted_qty >= 0),
    status VARCHAR(24) NOT NULL CHECK (status IN ('PENDING', 'COUNTED', 'APPROVED', 'FLAGGED')),
    notes TEXT NOT NULL DEFAULT '',
    version INTEGER NOT NULL DEFAULT 1 CHECK (version >= 1),
    updated_by VARCHAR(64) NOT NULL DEFAULT 'seed-system',
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_cycle_count_bin_sku UNIQUE (bin_id, sku_id)
);

CREATE TABLE damage_photos (
    id BIGSERIAL PRIMARY KEY,
    count_item_id BIGINT NOT NULL REFERENCES cycle_count_items(id) ON DELETE CASCADE,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    size_bytes BIGINT NOT NULL CHECK (size_bytes > 0),
    sha256_hex CHAR(64) NOT NULL,
    storage_path VARCHAR(512) NOT NULL,
    damage_note TEXT NOT NULL DEFAULT '',
    uploaded_by VARCHAR(64) NOT NULL,
    uploaded_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_cycle_count_items_bin_id ON cycle_count_items(bin_id);
CREATE INDEX idx_cycle_count_items_status ON cycle_count_items(status);
CREATE INDEX idx_damage_photos_item_id ON damage_photos(count_item_id);

-- Seed 120 SKUs deterministically from seed=202607884
WITH sku_gen AS (
    SELECT
        s AS idx,
        ((s::BIGINT * 1103515245 + 202607884) % 2147483647) AS h
    FROM generate_series(1, 120) AS s
),
sku_meta AS (
    SELECT
        idx,
        h,
        (ARRAY['FASTENERS', 'BEARINGS', 'VALVES', 'SENSORS', 'CABLES', 'SEALS', 'PUMPS', 'GASKETS'])[((h % 8) + 1)] AS category,
        (ARRAY['EA', 'BOX', 'PACK', 'ROLL'])[(((h / 8) % 4) + 1)] AS uom,
        (ARRAY['Hex Bolt', 'Ball Bearing', 'Check Valve', 'Optical Sensor', 'Shielded Cable', 'Rotary Seal', 'Transfer Pump', 'Flange Gasket'])[((h % 8) + 1)] AS base_name,
        (ARRAY['M6', 'M8', 'M10', 'M12', '24V', 'DN25', 'IP67', 'HD'])[(((h / 32) % 8) + 1)] AS spec_tag
    FROM sku_gen
)
INSERT INTO skus (sku_code, sku_name, category, uom, unit_cost_cents, created_at)
SELECT
    'SKU-' || lpad(idx::TEXT, 4, '0'),
    base_name || ' ' || spec_tag || ' Series-' || lpad(((h % 90) + 10)::TEXT, 2, '0'),
    category,
    uom,
    ((h % 4500) + 250)::INTEGER,
    TIMESTAMPTZ '2026-07-15 08:00:00+00' + (idx || ' minutes')::INTERVAL
FROM sku_meta
ORDER BY idx;

-- Seed 80 Warehouse Bins (4 zones x 5 aisles x 2 racks x 2 levels = 80 bins)
WITH bin_grid AS (
    SELECT
        row_number() OVER (ORDER BY z.zone, a.aisle, r.rack, l.level) AS idx,
        z.zone,
        lpad(a.aisle::TEXT, 2, '0') AS aisle,
        'R' || lpad(r.rack::TEXT, 2, '0') AS rack,
        'L' || l.level::TEXT AS level
    FROM (VALUES ('A'), ('B'), ('C'), ('D')) AS z(zone)
    CROSS JOIN generate_series(1, 5) AS a(aisle)
    CROSS JOIN generate_series(1, 2) AS r(rack)
    CROSS JOIN generate_series(1, 2) AS l(level)
)
INSERT INTO warehouse_bins (bin_code, zone, aisle, rack, level, bin_status, created_at)
SELECT
    zone || aisle || '-' || rack || '-' || level,
    zone,
    aisle,
    rack,
    level,
    'ACTIVE',
    TIMESTAMPTZ '2026-07-15 08:00:00+00' + (idx || ' minutes')::INTERVAL
FROM bin_grid
ORDER BY idx;

-- Seed 120 Cycle-Count Items covering all 80 bins and all 120 SKUs deterministically
WITH item_gen AS (
    SELECT
        s AS idx,
        ((s - 1) % 80) + 1 AS bin_id,
        s AS sku_id,
        ((s::BIGINT * 48271 + 202607884) % 2147483647) AS h
    FROM generate_series(1, 120) AS s
),
item_calc AS (
    SELECT
        idx,
        bin_id,
        sku_id,
        ((h % 180) + 20)::INTEGER AS expected_qty,
        CASE
            WHEN idx % 3 = 0 THEN 'COUNTED'
            WHEN idx % 10 = 1 AND idx > 1 THEN 'APPROVED'
            ELSE 'PENDING'
        END AS status,
        ((h % 7) - 3)::INTEGER AS delta_qty
    FROM item_gen
)
INSERT INTO cycle_count_items (bin_id, sku_id, expected_qty, counted_qty, status, notes, version, updated_by, updated_at)
SELECT
    bin_id,
    sku_id,
    expected_qty,
    CASE
        WHEN status = 'PENDING' THEN NULL
        ELSE GREATEST(0, expected_qty + delta_qty)
    END AS counted_qty,
    status,
    CASE
        WHEN status = 'COUNTED' THEN 'Aisle check completed'
        WHEN status = 'APPROVED' THEN 'Supervisor verified'
        ELSE ''
    END AS notes,
    1 AS version,
    CASE
        WHEN status = 'APPROVED' THEN 'supervisor-01'
        WHEN status = 'COUNTED' THEN 'clerk-02'
        ELSE 'seed-system'
    END AS updated_by,
    TIMESTAMPTZ '2026-07-15 09:00:00+00' + (idx || ' minutes')::INTERVAL
FROM item_calc
ORDER BY idx;
