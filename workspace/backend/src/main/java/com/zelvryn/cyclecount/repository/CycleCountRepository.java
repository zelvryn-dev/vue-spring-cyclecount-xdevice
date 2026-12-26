package com.zelvryn.cyclecount.repository;

import com.zelvryn.cyclecount.dto.BinCountSummaryDto;
import com.zelvryn.cyclecount.dto.CountListResponse.WarehouseSummaryDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CycleCountRepository {

    private static final String BASE_SELECT = """
            SELECT
                c.id,
                c.bin_id,
                b.bin_code,
                b.zone,
                b.aisle,
                b.rack,
                b.level,
                c.sku_id,
                s.sku_code,
                s.sku_name,
                s.category,
                s.uom,
                c.expected_qty,
                c.counted_qty,
                CASE WHEN c.counted_qty IS NULL THEN NULL ELSE (c.counted_qty - c.expected_qty) END AS variance_qty,
                c.status,
                c.notes,
                c.version,
                (SELECT COUNT(*) FROM damage_photos p WHERE p.count_item_id = c.id) AS photo_count,
                c.updated_by,
                c.updated_at
            FROM cycle_count_items c
            JOIN warehouse_bins b ON b.id = c.bin_id
            JOIN skus s ON s.id = c.sku_id
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public CycleCountRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<BinCountSummaryDto> findAll(String zone, String status, String query, int page, int size) {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        MapSqlParameterSource params = new MapSqlParameterSource();
        appendFilters(sql, params, zone, status, query);
        sql.append(" ORDER BY c.id ASC LIMIT :limit OFFSET :offset");
        params.addValue("limit", size);
        params.addValue("offset", page * size);
        return jdbc.query(sql.toString(), params, BinCountRowMapper.INSTANCE);
    }

    public long countAll(String zone, String status, String query) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*)
                FROM cycle_count_items c
                JOIN warehouse_bins b ON b.id = c.bin_id
                JOIN skus s ON s.id = c.sku_id
                """);
        MapSqlParameterSource params = new MapSqlParameterSource();
        appendFilters(sql, params, zone, status, query);
        Long total = jdbc.queryForObject(sql.toString(), params, Long.class);
        return total == null ? 0L : total;
    }

    public WarehouseSummaryDto fetchSummary() {
        String sql = """
                SELECT
                    (SELECT COUNT(*) FROM warehouse_bins) AS total_bins,
                    (SELECT COUNT(*) FROM skus) AS total_skus,
                    COUNT(*) AS total_items,
                    COUNT(*) FILTER (WHERE status = 'PENDING') AS pending_count,
                    COUNT(*) FILTER (WHERE status = 'COUNTED') AS counted_count,
                    COUNT(*) FILTER (WHERE status = 'APPROVED') AS approved_count
                FROM cycle_count_items
                """;
        return jdbc.queryForObject(sql, new MapSqlParameterSource(), (rs, rowNum) -> new WarehouseSummaryDto(
                rs.getLong("total_bins"),
                rs.getLong("total_skus"),
                rs.getLong("total_items"),
                rs.getLong("pending_count"),
                rs.getLong("counted_count"),
                rs.getLong("approved_count")
        ));
    }

    public Optional<BinCountSummaryDto> findById(long id) {
        String sql = BASE_SELECT + " WHERE c.id = :id";
        List<BinCountSummaryDto> rows = jdbc.query(
                sql, new MapSqlParameterSource("id", id), BinCountRowMapper.INSTANCE);
        return rows.stream().findFirst();
    }

    public int updateCountUnconditional(long id, int countedQty, String notes, String operatorId) {
        String sql = """
                UPDATE cycle_count_items
                SET counted_qty = :countedQty,
                    notes = :notes,
                    status = CASE WHEN status = 'APPROVED' THEN 'APPROVED' ELSE 'COUNTED' END,
                    version = version + 1,
                    updated_by = :operatorId,
                    updated_at = NOW()
                WHERE id = :id
                """;
        return jdbc.update(sql, new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("countedQty", countedQty)
                .addValue("notes", notes)
                .addValue("operatorId", operatorId));
    }

    public int updateCountOptimistic(long id, int countedQty, String notes, String operatorId, int expectedVersion) {
        String sql = """
                UPDATE cycle_count_items
                SET counted_qty = :countedQty,
                    notes = :notes,
                    status = CASE WHEN status = 'APPROVED' THEN 'APPROVED' ELSE 'COUNTED' END,
                    version = version + 1,
                    updated_by = :operatorId,
                    updated_at = NOW()
                WHERE id = :id AND version = :expectedVersion
                """;
        return jdbc.update(sql, new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("countedQty", countedQty)
                .addValue("notes", notes)
                .addValue("operatorId", operatorId)
                .addValue("expectedVersion", expectedVersion));
    }

    public List<Long> approveCountedItems(List<Long> itemIds, String approverId) {
        String sql = """
                UPDATE cycle_count_items
                SET status = 'APPROVED',
                    version = version + 1,
                    updated_by = :approverId,
                    updated_at = NOW()
                WHERE id IN (:itemIds)
                  AND counted_qty IS NOT NULL
                  AND status <> 'APPROVED'
                RETURNING id
                """;
        return jdbc.query(sql, new MapSqlParameterSource()
                .addValue("itemIds", itemIds)
                .addValue("approverId", approverId), (rs, rowNum) -> rs.getLong("id"));
    }

    private void appendFilters(StringBuilder sql, MapSqlParameterSource params, String zone, String status, String query) {
        List<String> clauses = new ArrayList<>();
        if (zone != null && !zone.isBlank()) {
            clauses.add("b.zone = :zone");
            params.addValue("zone", zone.trim().toUpperCase());
        }
        if (status != null && !status.isBlank()) {
            clauses.add("c.status = :status");
            params.addValue("status", status.trim().toUpperCase());
        }
        if (query != null && !query.isBlank()) {
            clauses.add("(LOWER(b.bin_code) LIKE :q OR LOWER(s.sku_code) LIKE :q OR LOWER(s.sku_name) LIKE :q)");
            params.addValue("q", "%" + query.trim().toLowerCase() + "%");
        }
        if (!clauses.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", clauses));
        }
    }
}
