package com.girlkun.tool.screens.skin_aura;

import com.girlkun.tool.shopmanager.services.ShopManagerDAO;
import org.json.simple.JSONArray;
import org.json.simple.parser.JSONParser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO quản lý cấu hình Aura cho Skin (`item_skin_aura`)
 * và cấu hình hoạt ảnh thân đứng (`array_body_2_frames`).
 */
public class SkinAuraDAO {

    private static SkinAuraDAO instance;

    public static synchronized SkinAuraDAO gI() {
        if (instance == null) {
            instance = new SkinAuraDAO();
        }
        return instance;
    }

    private SkinAuraDAO() {
    }

    public static class Body2FrameRecord {
        public int id;
        public int bodyId;
        public String img;
        public int speed;

        public Body2FrameRecord(int id, int bodyId, String img, int speed) {
            this.id = id;
            this.bodyId = bodyId;
            this.img = img;
            this.speed = speed > 0 ? speed : 4;
        }
    }

    public static class SaveResult {
        public String auraAction;
        public String body2FrameAction;

        public SaveResult(String auraAction, String body2FrameAction) {
            this.auraAction = auraAction;
            this.body2FrameAction = body2FrameAction;
        }
    }

    public Connection getConnection() throws SQLException {
        return ShopManagerDAO.gI().getConnection();
    }

    public void ensureTables() throws SQLException {
        Connection con = getConnection();
        String sqlAura = "CREATE TABLE IF NOT EXISTS `item_skin_aura` ("
                + "`id` INT(11) NOT NULL AUTO_INCREMENT,"
                + "`item_id` INT(11) NOT NULL,"
                + "`aura_id` INT(11) NOT NULL,"
                + "PRIMARY KEY (`id`),"
                + "UNIQUE KEY `uk_item_skin_aura_item_id` (`item_id`)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";
        String sqlBody2 = "CREATE TABLE IF NOT EXISTS `array_body_2_frames` ("
                + "`id` INT NOT NULL,"
                + "`body_id` INT NOT NULL,"
                + "`img` TEXT NOT NULL,"
                + "`speed` INT NOT NULL DEFAULT '4',"
                + "PRIMARY KEY (`id`)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";
        try (Statement st = con.createStatement()) {
            st.executeUpdate(sqlAura);
            st.executeUpdate(sqlBody2);
        }
    }

    /**
     * Load toàn bộ mapping item_id -> aura_id từ bảng item_skin_aura.
     */
    public Map<Integer, Integer> getAllItemSkinAuras() throws SQLException {
        ensureTables();
        Map<Integer, Integer> map = new HashMap<>();
        Connection con = getConnection();
        try (PreparedStatement ps = con.prepareStatement("SELECT `item_id`, `aura_id` FROM `item_skin_aura`");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getInt("item_id"), rs.getInt("aura_id"));
            }
        }
        return map;
    }

    /**
     * Load toàn bộ mapping body_id -> Body2FrameRecord từ bảng array_body_2_frames.
     * Nếu có nhiều dòng cùng body_id, giữ dòng đầu tiên (theo id ASC) giống server/client.
     */
    public Map<Integer, Body2FrameRecord> getAllBody2Frames() throws SQLException {
        ensureTables();
        Map<Integer, Body2FrameRecord> map = new HashMap<>();
        Connection con = getConnection();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT `id`, `body_id`, `img`, `speed` FROM `array_body_2_frames` ORDER BY `id` ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int bodyId = rs.getInt("body_id");
                map.putIfAbsent(bodyId, new Body2FrameRecord(
                        rs.getInt("id"),
                        bodyId,
                        rs.getString("img"),
                        rs.getInt("speed")
                ));
            }
        }
        return map;
    }

    public Integer getAuraByItemId(int itemId) throws SQLException {
        ensureTables();
        Connection con = getConnection();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT `aura_id` FROM `item_skin_aura` WHERE `item_id` = ? LIMIT 1")) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("aura_id");
                }
            }
        }
        return null;
    }

    public Body2FrameRecord getBody2FrameByBodyId(int bodyId) throws SQLException {
        if (bodyId < 0) {
            return null;
        }
        ensureTables();
        Connection con = getConnection();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT `id`, `body_id`, `img`, `speed` FROM `array_body_2_frames` WHERE `body_id` = ? ORDER BY `id` ASC LIMIT 1")) {
            ps.setInt(1, bodyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Body2FrameRecord(
                            rs.getInt("id"),
                            rs.getInt("body_id"),
                            rs.getString("img"),
                            rs.getInt("speed")
                    );
                }
            }
        }
        return null;
    }

    /**
     * Parse chuỗi Body_2_frame người dùng nhập (VD: "[30000,40000]" hoặc "30000, 40000")
     * thành danh sách image ID hợp lệ.
     */
    public static List<Integer> parseBody2FrameImgs(String raw) {
        List<Integer> imgs = new ArrayList<>();
        if (raw == null) {
            return imgs;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return imgs;
        }
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            try {
                Object parsed = new JSONParser().parse(trimmed);
                if (parsed instanceof JSONArray) {
                    JSONArray arr = (JSONArray) parsed;
                    for (Object elem : arr) {
                        if (elem == null) {
                            throw new IllegalArgumentException("Body_2_frame chứa phần tử rỗng!");
                        }
                        int val = Integer.parseInt(elem.toString().trim());
                        if (val < 0) {
                            throw new IllegalArgumentException("Image ID trong Body_2_frame phải >= 0!");
                        }
                        imgs.add(val);
                    }
                    return imgs;
                }
            } catch (IllegalArgumentException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalArgumentException("Định dạng JSON của Body_2_frame không hợp lệ (VD: [30000,40000]).");
            }
        }

        // Hỗ trợ nhập danh sách số phân tách bởi dấu phẩy hoặc khoảng trắng
        String stripped = trimmed;
        if (stripped.startsWith("[")) {
            stripped = stripped.substring(1);
        }
        if (stripped.endsWith("]")) {
            stripped = stripped.substring(0, stripped.length() - 1);
        }
        String[] tokens = stripped.split("[,;\\s]+");
        for (String token : tokens) {
            String t = token.trim();
            if (t.isEmpty()) {
                continue;
            }
            try {
                int val = Integer.parseInt(t);
                if (val < 0) {
                    throw new IllegalArgumentException("Image ID trong Body_2_frame phải >= 0!");
                }
                imgs.add(val);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Giá trị '" + t + "' trong Body_2_frame không phải số nguyên hợp lệ!");
            }
        }
        return imgs;
    }

    /**
     * Chuẩn hóa danh sách image ID về chuỗi JSON gọn gàng, VD: "[30000,40000]".
     */
    public static String formatBody2FrameImgs(List<Integer> imgs) {
        if (imgs == null || imgs.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < imgs.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(imgs.get(i));
        }
        sb.append("]");
        return sb.toString();
    }

    /**
     * Kiểm tra tồn tại và lưu mới / cập nhật (hoặc xóa nếu được yêu cầu) trên cả 2 bảng:
     * - `item_skin_aura` (theo `item_id`)
     * - `array_body_2_frames` (theo `body_id`)
     */
    public SaveResult saveConfig(int itemId, Integer auraId, boolean deleteAuraIfNull,
                                 int bodyId, String normalizedImgJson, int speed,
                                 boolean deleteBody2FrameIfEmpty) throws SQLException {
        ensureTables();
        Connection con = getConnection();
        boolean prevAutoCommit = con.getAutoCommit();
        con.setAutoCommit(false);
        try {
            String auraAction;
            boolean auraExists = hasItemSkinAura(con, itemId);
            if (auraId != null && auraId >= 0) {
                if (auraExists) {
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE `item_skin_aura` SET `aura_id` = ? WHERE `item_id` = ?")) {
                        ps.setInt(1, auraId);
                        ps.setInt(2, itemId);
                        ps.executeUpdate();
                    }
                    auraAction = "Cập nhật item_skin_aura (item_id=" + itemId + ", aura_id=" + auraId + ")";
                } else {
                    try (PreparedStatement ps = con.prepareStatement(
                            "INSERT INTO `item_skin_aura` (`item_id`, `aura_id`) VALUES (?, ?)")) {
                        ps.setInt(1, itemId);
                        ps.setInt(2, auraId);
                        ps.executeUpdate();
                    }
                    auraAction = "Thêm mới item_skin_aura (item_id=" + itemId + ", aura_id=" + auraId + ")";
                }
            } else if (auraExists && deleteAuraIfNull) {
                try (PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM `item_skin_aura` WHERE `item_id` = ?")) {
                    ps.setInt(1, itemId);
                    ps.executeUpdate();
                }
                auraAction = "Đã xóa khỏi item_skin_aura (item_id=" + itemId + ")";
            } else {
                auraAction = "Không thay đổi item_skin_aura";
            }

            String body2Action;
            boolean hasImg = normalizedImgJson != null && !normalizedImgJson.trim().isEmpty();
            if (bodyId < 0) {
                if (hasImg) {
                    throw new SQLException("Skin không có Body ID hợp lệ (body = " + bodyId + "), không thể lưu array_body_2_frames.");
                }
                body2Action = "Không thay đổi array_body_2_frames (skin không có body_id)";
            } else {
                Integer existingId = findBody2FrameId(con, bodyId);
                int safeSpeed = speed > 0 ? speed : 4;
                if (hasImg) {
                    if (existingId != null) {
                        try (PreparedStatement ps = con.prepareStatement(
                                "UPDATE `array_body_2_frames` SET `img` = ?, `speed` = ? WHERE `body_id` = ?")) {
                            ps.setString(1, normalizedImgJson);
                            ps.setInt(2, safeSpeed);
                            ps.setInt(3, bodyId);
                            ps.executeUpdate();
                        }
                        body2Action = "Cập nhật array_body_2_frames (body_id=" + bodyId + ", img=" + normalizedImgJson + ", speed=" + safeSpeed + ")";
                    } else {
                        int nextId = getNextBody2FrameId(con);
                        try (PreparedStatement ps = con.prepareStatement(
                                "INSERT INTO `array_body_2_frames` (`id`, `body_id`, `img`, `speed`) VALUES (?, ?, ?, ?)")) {
                            ps.setInt(1, nextId);
                            ps.setInt(2, bodyId);
                            ps.setString(3, normalizedImgJson);
                            ps.setInt(4, safeSpeed);
                            ps.executeUpdate();
                        }
                        body2Action = "Thêm mới array_body_2_frames (id=" + nextId + ", body_id=" + bodyId + ", img=" + normalizedImgJson + ", speed=" + safeSpeed + ")";
                    }
                } else if (existingId != null && deleteBody2FrameIfEmpty) {
                    try (PreparedStatement ps = con.prepareStatement(
                            "DELETE FROM `array_body_2_frames` WHERE `body_id` = ?")) {
                        ps.setInt(1, bodyId);
                        ps.executeUpdate();
                    }
                    body2Action = "Đã xóa khỏi array_body_2_frames (body_id=" + bodyId + ")";
                } else {
                    body2Action = "Không thay đổi array_body_2_frames";
                }
            }

            con.commit();
            return new SaveResult(auraAction, body2Action);
        } catch (Exception e) {
            try {
                con.rollback();
            } catch (Exception rollbackEx) {
                e.addSuppressed(rollbackEx);
            }
            if (e instanceof SQLException) {
                throw (SQLException) e;
            }
            throw new SQLException(e.getMessage(), e);
        } finally {
            try {
                con.setAutoCommit(prevAutoCommit);
            } catch (Exception ignored) {
            }
        }
    }

    private boolean hasItemSkinAura(Connection con, int itemId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT 1 FROM `item_skin_aura` WHERE `item_id` = ? LIMIT 1")) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Integer findBody2FrameId(Connection con, int bodyId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT `id` FROM `array_body_2_frames` WHERE `body_id` = ? ORDER BY `id` ASC LIMIT 1")) {
            ps.setInt(1, bodyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }
        }
        return null;
    }

    private int getNextBody2FrameId(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COALESCE(MAX(`id`), 0) + 1 FROM `array_body_2_frames`");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 1;
    }
}
