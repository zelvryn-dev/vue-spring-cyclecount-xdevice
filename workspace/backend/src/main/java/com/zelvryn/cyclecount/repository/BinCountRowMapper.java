package com.zelvryn.cyclecount.repository;

import com.zelvryn.cyclecount.dto.BinCountSummaryDto;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import org.springframework.jdbc.core.RowMapper;

final class BinCountRowMapper implements RowMapper<BinCountSummaryDto> {

    static final BinCountRowMapper INSTANCE = new BinCountRowMapper();

    private BinCountRowMapper() {
    }

    @Override
    public BinCountSummaryDto mapRow(ResultSet rs, int rowNum) throws SQLException {
        Integer countedQty = rs.getObject("counted_qty", Integer.class);
        Integer varianceQty = rs.getObject("variance_qty", Integer.class);
        return new BinCountSummaryDto(
                rs.getLong("id"),
                rs.getLong("bin_id"),
                rs.getString("bin_code"),
                rs.getString("zone"),
                rs.getString("aisle"),
                rs.getString("rack"),
                rs.getString("level"),
                rs.getLong("sku_id"),
                rs.getString("sku_code"),
                rs.getString("sku_name"),
                rs.getString("category"),
                rs.getString("uom"),
                rs.getInt("expected_qty"),
                countedQty,
                varianceQty,
                rs.getString("status"),
                rs.getString("notes"),
                rs.getInt("version"),
                rs.getInt("photo_count"),
                rs.getString("updated_by"),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
    }
}
