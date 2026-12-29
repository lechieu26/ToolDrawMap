package com.girlkun.tool.main;

import com.girlkun.database.GirlkunDB;
import com.girlkun.result.GirlkunResultSet;
import com.girlkun.tool.entities.EffectTemplate;
import com.girlkun.tool.entities.item.ItemOptionTemplate;
import com.girlkun.tool.entities.item.ItemTemplate;
import com.girlkun.tool.entities.map.BgItemTemplate;
import com.girlkun.tool.entities.map.HeadAvatar;
import com.girlkun.tool.entities.map.MapTemplate;
import com.girlkun.tool.entities.map.MobTemplate;
import com.girlkun.tool.entities.map.NpcTemplate;
import com.girlkun.tool.entities.map.TilesetType;
import com.girlkun.tool.utils.Logger;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;

public class Manager {
   private static Manager I;
   private List<TilesetType> tile_set_type = new ArrayList<>();
   private List<ItemTemplate> itemTemplates;
   private List<ItemOptionTemplate> itemOptionTemplates;
   private List<NpcTemplate> npcTemplates;
   private List<HeadAvatar> headAvatars;
   private List<BgItemTemplate> bgItemTemplates;
   private List<MobTemplate> mobTemplates;
   private volatile List<EffectTemplate> effectTemplates = new ArrayList<>();
   private List<MapTemplate> mapTemplates;

   public interface DataChangeListener {
      void onDataChanged();
   }

   private List<DataChangeListener> listeners = new ArrayList<>();

   public void addDataChangeListener(DataChangeListener listener) {
      this.listeners.add(listener);
   }

   public void removeDataChangeListener(DataChangeListener listener) {
      this.listeners.remove(listener);
   }

   private void notifyDataChanged() {
      for (DataChangeListener listener : this.listeners) {
         listener.onDataChanged();
      }
   }

   public static Manager gI() {
      if (I == null) {
         I = new Manager();
      }

      return I;
   }

   private Manager() {
      new Thread(() -> {
         this.load();
         Logger.warning("Load dữ liệu hoàn tất!\n");
      }).start();
   }

   public void reload() {
      new Thread(() -> {
         Logger.warning("Đang reload toàn bộ dữ liệu từ Database...\n");
         this.load();
         this.notifyDataChanged();
         Logger.success("Reload dữ liệu hoàn tất!\n");
      }).start();
   }

   public void reloadNpcTemplate() {
      new Thread(() -> {
         this.loadNpcTemplate();
         this.notifyDataChanged();
      }).start();
   }

   public void reloadMobTemplate() {
      new Thread(() -> {
         this.loadMobTemplate();
         this.notifyDataChanged();
      }).start();
   }

   public void reloadItemTemplate() {
      new Thread(() -> {
         this.loadItemTemplate();
         this.notifyDataChanged();
      }).start();
   }

   private void load() {
      this.loadMapTemplate();
      // this.loadItemTemplate();
      // this.loadItemOptionTemplate();
      this.loadNpcTemplate();
      this.loadHeadAvatar();
      this.loadBgItemTemplate();
      this.loadMobTemplate();
      this.loadTileType();
      this.loadEffectTemplate();
   }

   private void loadMapTemplate() {
      this.mapTemplates = new ArrayList<>();

      try {
         GirlkunResultSet rs = GirlkunDB.executeQuery("GIRLKUN", "select * from map_template");

         while (rs.next()) {
            this.mapTemplates.add(new MapTemplate(rs.getInt("id"), rs.getString("name")));
         }

         Logger.success("Load dữ liệu map template thành công (" + this.mapTemplates.size() + ")\n");
      } catch (Exception var2) {
         var2.printStackTrace();
      }
   }

   public synchronized void loadEffectTemplate() {
      List<EffectTemplate> loaded = new ArrayList<>();
      java.io.File root = new java.io.File(com.girlkun.tool.utils.PathConfig.getDataPath());
      java.util.TreeSet<Integer> ids = new java.util.TreeSet<>();
      for (String directory : new String[]{"effdata/x1", "effdata"}) {
         java.io.File[] files = new java.io.File(root, directory).listFiles();
         if (files == null) continue;
         for (java.io.File file : files) {
            if (!file.isFile()) continue;
            String name = file.getName();
            if (directory.equals("effdata")) {
               if (!name.startsWith("DataEffect_")) continue;
               name = name.substring("DataEffect_".length());
            }
            try {
               ids.add(Integer.parseInt(name));
            } catch (NumberFormatException ignored) {
            }
         }
      }
      for (int id : ids) {
         EffectTemplate effect = this.readEff(id);
         if (effect != null && effect.getSizeFrame() > 0) loaded.add(effect);
      }
      this.effectTemplates = loaded;
      Logger.success("Load dữ liệu effect template thành công (" + loaded.size() + ")\n");
   }

   public EffectTemplate readEff(int id) {
      try {
         java.io.File root = new java.io.File(com.girlkun.tool.utils.PathConfig.getDataPath());
         java.io.File packed = new java.io.File(root, "effdata/x1/" + id);
         byte[] data;
         BufferedImage oriImage;
         if (packed.isFile()) {
            try (DataInputStream dis = new DataInputStream(new FileInputStream(packed))) {
               dis.readShort();
               data = new byte[dis.readInt()];
               dis.readFully(data);
               byte[] dataImage = new byte[dis.readInt()];
               dis.readFully(dataImage);
               oriImage = ImageIO.read(new ByteArrayInputStream(dataImage));
            }
         } else {
            java.io.File animation = new java.io.File(root, "effdata/DataEffect_" + id);
            java.io.File image = new java.io.File(root, "effect/x1/ImgEffect_" + id + ".png");
            if (!animation.isFile() || !image.isFile()) return null;
            data = java.nio.file.Files.readAllBytes(animation.toPath());
            oriImage = ImageIO.read(image);
         }
         if (oriImage == null) return null;
         EffectTemplate eff = new EffectTemplate();
         eff.setId(id);
         eff.setImageOri(oriImage);
         this.readDataEffect(data, 1, oriImage, eff, id);
         return eff;
      } catch (Exception ex) {
         Logger.error("Lỗi parse dữ liệu effect " + id + ": " + ex.getMessage() + "\n");
         return null;
      }
   }

   private void readDataEffect(byte[] data, int zoom, BufferedImage oriImage, EffectTemplate eff, int idEff) {
      try {
         ByteArrayInputStream bis = new ByteArrayInputStream(data);
         DataInputStream dis = new DataInputStream(bis);
         int nImageInfo = dis.readUnsignedByte();
         BufferedImage[] imageInfo = new BufferedImage[nImageInfo];
         eff.setAxisSubImage(new int[nImageInfo][]);

         for (int i = 0; i < nImageInfo; i++) {
            eff.getAxisSubImage()[i] = new int[5];
            int id = dis.readByte();
            int x = dis.readUnsignedByte();
            int y = dis.readUnsignedByte();
            int w = dis.readUnsignedByte();
            int h = dis.readUnsignedByte();

            try {
               if (y + h > oriImage.getHeight()) {
                  h = oriImage.getHeight() - y;
               }

               if (x + w > oriImage.getWidth()) {
                  w = oriImage.getWidth() - x;
               }

               x = Math.abs(x);
               y = Math.abs(y);
               h = Math.abs(h);
               w = Math.abs(w);
               eff.getAxisSubImage()[i][0] = id;
               eff.getAxisSubImage()[i][1] = x;
               eff.getAxisSubImage()[i][2] = y;
               eff.getAxisSubImage()[i][3] = w;
               eff.getAxisSubImage()[i][4] = h;
            } catch (Exception var17) {
               throw new IllegalArgumentException("Invalid effect sprite " + i, var17);
            }
         }

         int nFrame = dis.readShort();
         eff.setAxisFrame(new int[nFrame][][]);

         for (int i = 0; i < nFrame; i++) {
            int nF = dis.readUnsignedByte();
            eff.getAxisFrame()[i] = new int[nF][];

            for (int j = 0; j < nF; j++) {
               eff.getAxisFrame()[i][j] = new int[3];
               int dx = dis.readShort() * zoom;
               int dy = dis.readShort() * zoom;
               int idImage = dis.readUnsignedByte();
               eff.getAxisFrame()[i][j][0] = dx;
               eff.getAxisFrame()[i][j][1] = dy;
               eff.getAxisFrame()[i][j][2] = idImage;
            }
         }

         int arrF = dis.readShort();
         int i = 0;

         while (i < arrF) {
            i++;
         }
      } catch (Exception var18) {
         throw new IllegalArgumentException("Invalid effect data " + idEff, var18);
      }
   }

   private void loadItemTemplate() {
      this.itemTemplates = new ArrayList<>();

      try {
         GirlkunResultSet rs = GirlkunDB.executeQuery("GIRLKUN", "select * from item_template");

         while (rs.next()) {
            ItemTemplate itemTemplate = new ItemTemplate(
                  rs.getInt("id"),
                  rs.getInt("type"),
                  rs.getInt("gender"),
                  rs.getString("name"),
                  rs.getString("description"),
                  rs.getInt("icon_id"),
                  rs.getInt("part"),
                  rs.getBoolean("is_up_to_up"),
                  rs.getLong("power_require"),
                  (int) rs.getLong("gold"),
                  (int) rs.getLong("gem"));
            this.itemTemplates.add(itemTemplate);
         }

         Logger.success("Load dữ liệu item template thành công (" + this.itemTemplates.size() + ")\n");
      } catch (Exception var3) {
         var3.printStackTrace();
      }
   }

   private void loadItemOptionTemplate() {
      this.itemOptionTemplates = new ArrayList<>();

      try {
         GirlkunResultSet rs = GirlkunDB.executeQuery("GIRLKUN", "select * from item_option_template");

         while (rs.next()) {
            ItemOptionTemplate itemOptionTemplate = new ItemOptionTemplate(rs.getInt("id"), rs.getString("name"));
            this.itemOptionTemplates.add(itemOptionTemplate);
         }

         Logger.success("Load dữ liệu item option template thành công (" + this.itemOptionTemplates.size() + ")\n");
      } catch (Exception var3) {
         var3.printStackTrace();
      }
   }

   private void loadNpcTemplate() {
      this.npcTemplates = new ArrayList<>();

      try {
         GirlkunResultSet rs = GirlkunDB.executeQuery("GIRLKUN", "select * from npc_template");

         while (rs.next()) {
            NpcTemplate npcTemplate = new NpcTemplate(
                  rs.getInt("id"), rs.getString("name"), rs.getInt("head"), rs.getInt("body"), rs.getInt("leg"),
                  rs.getInt("avatar"));
            this.npcTemplates.add(npcTemplate);
         }

         Logger.success("Load dữ liệu npc template thành công (" + this.npcTemplates.size() + ")\n");
      } catch (Exception var3) {
      }
   }

   private void loadHeadAvatar() {
      this.headAvatars = new ArrayList<>();

      try {
         GirlkunResultSet rs = GirlkunDB.executeQuery("GIRLKUN", "select * from head_avatar");

         while (rs.next()) {
            HeadAvatar headAvatar = new HeadAvatar(rs.getInt("head_id"), rs.getInt("avatar_id"));
            this.headAvatars.add(headAvatar);
         }

         Logger.success("Load dữ liệu head avatar thành công (" + this.headAvatars.size() + ")\n");
      } catch (Exception var3) {
      }
   }

   private void loadBgItemTemplate() {
      this.bgItemTemplates = new ArrayList<>();

      try {
         GirlkunResultSet rs = GirlkunDB.executeQuery("GIRLKUN", "select * from bg_item_template");

         while (rs.next()) {
            BgItemTemplate bgItemTemplate = new BgItemTemplate(rs.getInt("id"), rs.getInt("image_id"),
                  rs.getInt("layer"), rs.getInt("dx"), rs.getInt("dy"));
            this.bgItemTemplates.add(bgItemTemplate);
         }

         Logger.success("Load dữ liệu background item template thành công (" + this.bgItemTemplates.size() + ")\n");
      } catch (Exception var3) {
         var3.printStackTrace();
      }
   }

   private void loadMobTemplate() {
      this.mobTemplates = new ArrayList<>();

      try {
         GirlkunResultSet rs = GirlkunDB.executeQuery("GIRLKUN", "select * from mob_template");

         while (rs.next()) {
            MobTemplate mobTemplate = new MobTemplate(rs.getInt("id"), rs.getInt("type"), rs.getString("name"),
                  rs.getInt("range_move"), rs.getInt("speed"));
            this.mobTemplates.add(mobTemplate);
         }

         Logger.success("Load dữ liệu mob template thành công (" + this.mobTemplates.size() + ")\n");
      } catch (Exception var3) {
      }
   }

   private void loadTileType() {
      this.tile_set_type.clear();
      java.io.File tileSetFile = new java.io.File(com.girlkun.tool.utils.PathConfig.getDataPath(), "map/tile_set_info");
      if (!tileSetFile.isFile()) {
         Logger.error("Không tìm thấy file tile_set_info tại: " + tileSetFile.getPath()
               + " (Vui lòng kiểm tra lại Path Data trong Cấu hình Database & Data Path)\n");
         return;
      }
      try (DataInputStream dis = new DataInputStream(new FileInputStream(tileSetFile))) {
         int nTileset = dis.readUnsignedByte();

         for (int i = 0; i < nTileset; i++) {
            TilesetType t = new TilesetType();
            t.id = i + 1;
            int n = dis.readUnsignedByte();

            for (int j = 0; j < n; j++) {
               int tileType = dis.readInt();
               int nTile = dis.readUnsignedByte();

               for (int k = 0; k < nTile; k++) {
                  int tileIndex = dis.readUnsignedByte();
                  List<Integer> list = t.tileType.get(tileIndex);
                  if (list != null) {
                     list.add(tileType);
                  }
               }
            }

            this.tile_set_type.add(t);
         }

         Logger.success("Load dữ liệu tile set type thành công (" + this.tile_set_type.size() + ")\n");
      } catch (Exception var12) {
         var12.printStackTrace();
      }
   }

   private void ____________________________________________________________() {
   }

   public NpcTemplate getNpcTemplateById(int npcId) throws Exception {
      for (NpcTemplate npc : this.npcTemplates) {
         if (npc.getId() == npcId) {
            return npc;
         }
      }

      throw new Exception("Không tìm thấy npc " + npcId);
   }

   public HeadAvatar getHeadAvatarByHeadId(int headId) throws Exception {
      for (HeadAvatar ha : this.headAvatars) {
         if (ha.getHead() == headId) {
            return ha;
         }
      }

      throw new Exception("Không tìm thấy head avatar " + headId);
   }

   public EffectTemplate getEffectTemplateById(int id) throws Exception {
      for (EffectTemplate eff : this.effectTemplates) {
         if (eff.getId() == id) {
            return eff;
         }
      }

      throw new Exception("Không tìm thấy effect " + id);
   }

   public List<TilesetType> getTile_set_type() {
      return this.tile_set_type;
   }

   public List<ItemTemplate> getItemTemplates() {
      return this.itemTemplates;
   }

   public List<ItemOptionTemplate> getItemOptionTemplates() {
      return this.itemOptionTemplates;
   }

   public List<NpcTemplate> getNpcTemplates() {
      return this.npcTemplates;
   }

   public List<HeadAvatar> getHeadAvatars() {
      return this.headAvatars;
   }

   public List<BgItemTemplate> getBgItemTemplates() {
      return this.bgItemTemplates;
   }

   public List<MobTemplate> getMobTemplates() {
      return this.mobTemplates;
   }

   public MobTemplate getMobTemplateById(int id) {
      for (MobTemplate template : this.mobTemplates) {
         if (template.getId() == id) {
            return template;
         }
      }
      throw new IllegalArgumentException("Unknown mob template ID: " + id);
   }

   public List<EffectTemplate> getEffectTemplates() {
      return this.effectTemplates;
   }

   public List<MapTemplate> getMapTemplates() {
      return this.mapTemplates;
   }
}
