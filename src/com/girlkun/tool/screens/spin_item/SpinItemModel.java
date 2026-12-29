package com.girlkun.tool.screens.spin_item;

import java.util.ArrayList;
import java.util.List;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;

/**
 * Model đại diện cho một vật phẩm vòng quay trong bảng `spin_item`.
 */
public class SpinItemModel {

    public int id;
    public String name = "";
    public int itemId;
    public int quantity = 1;
    public String itemOptions = "[]";
    public int ratio = 1;

    // Thông tin phụ lấy từ item_template
    public String templateName = "";
    public int iconId;

    public SpinItemModel() {
    }

    @Override
    public String toString() {
        String displayName = (name != null && !name.isEmpty()) ? name : templateName;
        return String.format("[%d] %s (Item %d x%d, Ratio: %d)",
                id, displayName.isEmpty() ? ("Item " + itemId) : displayName, itemId, quantity, ratio);
    }

    public static class ItemOption {
        public int id;
        public int param;

        public ItemOption(int id, int param) {
            this.id = id;
            this.param = param;
        }
    }

    /**
     * Parse chuỗi item_options (hỗ trợ cả dạng [{"id":0,"param":5000}] và [[0,5000]]).
     */
    public List<ItemOption> parseOptions() {
        return parseOptions(this.itemOptions);
    }

    public static List<ItemOption> parseOptions(String rawJson) {
        List<ItemOption> options = new ArrayList<>();
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return options;
        }
        try {
            Object parsed = JSONValue.parse(rawJson.trim());
            if (!(parsed instanceof JSONArray arr)) {
                return options;
            }
            for (Object entry : arr) {
                if (entry instanceof JSONArray pair && pair.size() == 2) {
                    int id = Integer.parseInt(pair.get(0).toString());
                    int param = Integer.parseInt(pair.get(1).toString());
                    options.add(new ItemOption(id, param));
                } else if (entry instanceof JSONObject obj) {
                    Object idVal = obj.get("id");
                    Object paramVal = obj.get("param");
                    if (idVal != null && paramVal != null) {
                        int id = Integer.parseInt(idVal.toString());
                        int param = Integer.parseInt(paramVal.toString());
                        options.add(new ItemOption(id, param));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error parsing spin_item options JSON: " + rawJson);
        }
        return options;
    }

    /**
     * Xuất danh sách option ra JSON dạng [{"id":0,"param":5000}] tương thích DB & Web & GachaService.
     */
    @SuppressWarnings("unchecked")
    public static String toOptionsJson(List<ItemOption> options) {
        if (options == null || options.isEmpty()) {
            return "[]";
        }
        JSONArray arr = new JSONArray();
        for (ItemOption opt : options) {
            JSONObject obj = new JSONObject();
            obj.put("id", opt.id);
            obj.put("param", opt.param);
            arr.add(obj);
        }
        return arr.toJSONString();
    }

    /**
     * Xuất dạng normalized [[id,param]] để kiểm tra giới hạn 255 ký tự của GachaService.
     */
    @SuppressWarnings("unchecked")
    public static String toNormalizedOptionsJson(List<ItemOption> options) {
        if (options == null || options.isEmpty()) {
            return "[]";
        }
        JSONArray arr = new JSONArray();
        for (ItemOption opt : options) {
            JSONArray pair = new JSONArray();
            pair.add(opt.id);
            pair.add(opt.param);
            arr.add(pair);
        }
        return arr.toJSONString();
    }
}
