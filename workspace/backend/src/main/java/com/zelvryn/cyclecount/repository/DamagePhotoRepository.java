package com.zelvryn.cyclecount.repository;

import com.zelvryn.cyclecount.dto.DamagePhotoResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DamagePhotoRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public DamagePhotoRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public DamagePhotoResponse insert(
            long countItemId,
            String fileName,
            String contentType,
            long sizeBytes,
            String sha256Hex,
            String storagePath,
            String damageNote,
            String uploadedBy
    ) {
        String sql = """
                INSERT INTO damage_photos (
                    count_item_id, file_name, content_type, size_bytes,
                    sha256_hex, storage_path, damage_note, uploaded_by, uploaded_at
                )
                VALUES (
                    :countItemId, :fileName, :contentType, :sizeBytes,
                    :sha256Hex, :storagePath, :damageNote, :uploadedBy, NOW()
                )
                RETURNING id, count_item_id, file_name, content_type, size_bytes,
                          sha256_hex, damage_note, uploaded_by, uploaded_at
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("countItemId", countItemId)
                .addValue("fileName", fileName)
                .addValue("contentType", contentType)
                .addValue("sizeBytes", sizeBytes)
                .addValue("sha256Hex", sha256Hex)
                .addValue("storagePath", storagePath)
                .addValue("damageNote", damageNote)
                .addValue("uploadedBy", uploadedBy);
        return jdbc.queryForObject(sql, params, this::mapRow);
    }

    public List<DamagePhotoResponse> findByCountItemId(long countItemId) {
        String sql = """
                SELECT id, count_item_id, file_name, content_type, size_bytes,
                       sha256_hex, damage_note, uploaded_by, uploaded_at
                FROM damage_photos
                WHERE count_item_id = :countItemId
                ORDER BY id DESC
                """;
        return jdbc.query(sql, new MapSqlParameterSource("countItemId", countItemId), this::mapRow);
    }

    private DamagePhotoResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new DamagePhotoResponse(
                rs.getLong("id"),
                rs.getLong("count_item_id"),
                rs.getString("file_name"),
                rs.getString("content_type"),
                rs.getLong("size_bytes"),
                rs.getString("sha256_hex"),
                rs.getString("damage_note"),
                rs.getString("uploaded_by"),
                rs.getObject("uploaded_at", OffsetDateTime.class)
        );
    }
}
