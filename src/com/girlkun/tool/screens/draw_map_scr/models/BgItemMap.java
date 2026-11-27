package com.girlkun.tool.screens.draw_map_scr.models;

import com.girlkun.tool.entities.map.BgItemTemplate;
import com.girlkun.tool.screens.draw_map_scr.DrawMapScr;
import com.girlkun.tool.utils.Util;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class BgItemMap {
   private BgItemTemplate temp;
   private int x;
   private int y;

   public BgItemMap(BgItemTemplate temp, int x, int y) {
      this.temp = temp;
      this.x = x;
      this.y = y;
   }

   public void draw(Graphics2D g, DrawMapScr drawMapScr) {
      if (this.temp == null) return;
      BufferedImage image = this.temp.getImage();
      if (image == null) return;
      int drawX = this.x + this.temp.getDx();
      int drawY = this.y + this.temp.getDy();
      if (this.temp.getLayer() == 4 && drawMapScr.is3D) {
         drawX -= drawMapScr.camera.camX / 10;
      }
      g.drawImage(image, drawX, drawY, null);
      if (drawMapScr.isMapDouble && canMirrorImage(this.temp.getImageId())) {
         g.drawImage(Util.flipImageX(image), drawMapScr.mapWidth - drawX - image.getWidth(), drawY, null);
      }
   }

   // Keep aligned with the image exclusions in the client's BgItem.paint().
   public static boolean canMirrorImage(int id) {
      return id > 137 && id != 156 && id != 159 && id != 157 && id != 165
            && id != 167 && id != 168 && id != 169 && id != 170 && id != 238
            && (id < 241 || id >= 266);
   }

   public BgItemTemplate getTemp() {
      return this.temp;
   }

   public int getX() {
      return this.x;
   }

   public int getY() {
      return this.y;
   }

   public void setTemp(BgItemTemplate temp) {
      this.temp = temp;
   }

   public void setX(int x) {
      this.x = x;
   }

   public void setY(int y) {
      this.y = y;
   }

   @Override
   public boolean equals(Object o) {
      if (o == this) {
         return true;
      } else if (!(o instanceof BgItemMap)) {
         return false;
      } else {
         BgItemMap other = (BgItemMap)o;
         if (!other.canEqual(this)) {
            return false;
         } else if (this.getX() != other.getX()) {
            return false;
         } else if (this.getY() != other.getY()) {
            return false;
         } else {
            Object this$temp = this.getTemp();
            Object other$temp = other.getTemp();
            return this$temp == null ? other$temp == null : this$temp.equals(other$temp);
         }
      }
   }

   protected boolean canEqual(Object other) {
      return other instanceof BgItemMap;
   }

   @Override
   public int hashCode() {
      int PRIME = 59;
      int result = 1;
      result = result * 59 + this.getX();
      result = result * 59 + this.getY();
      Object $temp = this.getTemp();
      return result * 59 + ($temp == null ? 43 : $temp.hashCode());
   }

   @Override
   public String toString() {
      return "BgItemMap(temp=" + this.getTemp() + ", x=" + this.getX() + ", y=" + this.getY() + ")";
   }
}
