package com.girlkun.tool.screens.spin_item;

import com.girlkun.tool.shopmanager.services.ShopManagerDAO;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO truy cập bảng `spin_item` trong database.
 */
public class SpinItemDAO {

    private static SpinItemDAO instance;
    private final ThreadLocal<String> lastError = new ThreadLocal<>();

    public static SpinItemDAO gI() {
        if (instance == null) {
            instance = new SpinItemDAO();
        }
        return instance;
    }

    public String getLastError() {
        return lastError.get();
    }

    private void recordError(Exception error) {
        if (error instanceof SQLException && ((SQLException) error).getErrorCode() == 1146) {
            lastError.set("DB thiếu bảng spin_item hoặc item_template. Tính năng chưa khả dụng.");
        } else {
            lastError.set("Không thể truy cập spin_item: " + error.getMessage());
        }
        System.err.println(lastError.get());
    }

    public List<SpinItemModel> getAll() {
        lastError.remove();
        List<SpinItemModel> list = new ArrayList<>();
        String sql = """
                SELECT s.id, s.name, s.item_id, s.quantity, s.item_options, s.ratio,
                       COALESCE(it.name, '') AS template_name,
                       COALESCE(it.icon_id, 0) AS icon_id
                FROM spin_item s
                LEFT JOIN item_template it ON s.item_id = it.id
                ORDER BY s.id ASC
                """;
        try (Statement stmt = ShopManagerDAO.gI().getConnection().createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (Exception e) {
            recordError(e);
        }
        return list;
    }

    public List<SpinItemModel> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAll();
        }
        lastError.remove();
        List<SpinItemModel> list = new ArrayList<>();
        String kw = keyword.trim();
        String sql = """
                SELECT s.id, s.name, s.item_id, s.quantity, s.item_options, s.ratio,
                       COALESCE(it.name, '') AS template_name,
                       COALESCE(it.icon_id, 0) AS icon_id
                FROM spin_item s
                LEFT JOIN item_template it ON s.item_id = it.id
                WHERE s.name LIKE ? OR it.name LIKE ? OR s.item_id = ? OR s.id = ?
                ORDER BY s.id ASC
                """;
        try (PreparedStatement ps = ShopManagerDAO.gI().getConnection().prepareStatement(sql)) {
            ps.setString(1, "%" + kw + "%");
            ps.setString(2, "%" + kw + "%");
            int numeric = -99999;
            try {
                numeric = Integer.parseInt(kw);
            } catch (NumberFormatException ignored) {
            }
            ps.setInt(3, numeric);
            ps.setInt(4, numeric);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (Exception e) {
            recordError(e);
        }
        return list;
    }

    public boolean add(SpinItemModel m) {
        lastError.remove();
        String sql = """
                INSERT INTO spin_item (name, item_id, quantity, item_options, ratio)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = ShopManagerDAO.gI().getConnection().prepareStatement(sql)) {
            ps.setString(1, m.name == null ? "" : m.name);
            ps.setInt(2, m.itemId);
            ps.setInt(3, m.quantity);
            ps.setString(4, (m.itemOptions == null || m.itemOptions.isEmpty()) ? "[]" : m.itemOptions);
            ps.setFloat(5, m.ratio);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            recordError(e);
            return false;
        }
    }

    public boolean update(SpinItemModel m) {
        lastError.remove();
        String sql = """
                UPDATE spin_item
                SET name = ?, item_id = ?, quantity = ?, item_options = ?, ratio = ?
                WHERE id = ?
                """;
        try (PreparedStatement ps = ShopManagerDAO.gI().getConnection().prepareStatement(sql)) {
            ps.setString(1, m.name == null ? "" : m.name);
            ps.setInt(2, m.itemId);
            ps.setInt(3, m.quantity);
            ps.setString(4, (m.itemOptions == null || m.itemOptions.isEmpty()) ? "[]" : m.itemOptions);
            ps.setFloat(5, m.ratio);
            ps.setInt(6, m.id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            recordError(e);
            return false;
        }
    }

    public boolean delete(int id) {
        lastError.remove();
        String sql = "DELETE FROM spin_item WHERE id = ?";
        try (PreparedStatement ps = ShopManagerDAO.gI().getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            recordError(e);
            return false;
        }
    }

    /**
     * Trả về thông tin item_template (name, icon_id) theo item_id, hoặc null nếu không tồn tại.
     */
    public ItemTemplateInfo getItemTemplateInfo(int itemId) {
        lastError.remove();
        String sql = "SELECT id, name, icon_id FROM item_template WHERE id = ?";
        try (PreparedStatement ps = ShopManagerDAO.gI().getConnection().prepareStatement(sql)) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new ItemTemplateInfo(rs.getInt("id"), rs.getString("name"), rs.getInt("icon_id"));
                }
            }
        } catch (Exception e) {
            recordError(e);
        }
        return null;
    }

    public static class ItemTemplateInfo {
        public final int id;
        public final String name;
        public final int iconId;

        public ItemTemplateInfo(int id, String name, int iconId) {
            this.id = id;
            this.name = name == null ? "" : name;
            this.iconId = iconId;
        }
    }

    private SpinItemModel mapRow(ResultSet rs) throws SQLException {
        SpinItemModel m = new SpinItemModel();
        m.id = rs.getInt("id");
        m.name = rs.getString("name");
        if (m.name == null) {
            m.name = "";
        }
        m.itemId = rs.getInt("item_id");
        m.quantity = rs.getInt("quantity");
        m.itemOptions = rs.getString("item_options");
        if (m.itemOptions == null || m.itemOptions.isEmpty()) {
            m.itemOptions = "[]";
        }
        m.ratio = Math.round(rs.getFloat("ratio"));
        m.templateName = rs.getString("template_name");
        if (m.templateName == null) {
            m.templateName = "";
        }
        m.iconId = rs.getInt("icon_id");
        return m;
    }
}
