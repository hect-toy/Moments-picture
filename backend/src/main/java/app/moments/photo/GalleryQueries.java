package app.moments.photo;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Consultas de lectura de la galería, con paginación por (fecha, id) para que no se repitan fotos. */
@Repository
public class GalleryQueries {

    private final JdbcTemplate jdbc;

    public GalleryQueries(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<GalleryPhoto> page(UUID eventId, String slug, PhotoStatus status, Instant beforeTime, UUID beforeId, int limit) {
        var sql = """
                select p.id, g.display_name, p.album_id, p.challenge_id, p.width, p.height, p.created_at
                from photos p join guests g on g.id = p.guest_id
                where p.event_id = ? and p.status = ?
                """;
        Object[] args;
        if (beforeTime != null && beforeId != null) {
            sql += " and (p.created_at, p.id) < (?, ?)";
            args = new Object[] {eventId, status.name(), Timestamp.from(beforeTime), beforeId, limit};
        } else {
            args = new Object[] {eventId, status.name(), limit};
        }
        sql += " order by p.created_at desc, p.id desc limit ?";
        return jdbc.query(sql, (rs, i) -> map(rs, slug), args);
    }

    public GalleryPhoto one(UUID photoId, String slug) {
        return jdbc.query("""
                select p.id, g.display_name, p.album_id, p.challenge_id, p.width, p.height, p.created_at
                from photos p join guests g on g.id = p.guest_id where p.id = ?
                """, (rs, i) -> map(rs, slug), photoId).stream().findFirst().orElseThrow();
    }

    private static GalleryPhoto map(ResultSet rs, String slug) throws SQLException {
        var id = rs.getObject("id", UUID.class);
        return new GalleryPhoto(
                id,
                rs.getString("display_name"),
                rs.getObject("album_id", UUID.class),
                rs.getObject("challenge_id", UUID.class),
                (Integer) rs.getObject("width"),
                (Integer) rs.getObject("height"),
                rs.getTimestamp("created_at").toInstant(),
                GalleryPhoto.fileUrl(slug, id, "thumb"),
                GalleryPhoto.fileUrl(slug, id, "display"));
    }
}
