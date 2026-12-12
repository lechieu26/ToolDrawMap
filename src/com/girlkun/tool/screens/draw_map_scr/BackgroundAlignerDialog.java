package com.girlkun.tool.screens.draw_map_scr;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.event.ChangeListener;

/** Preview and tune the vertical yb[] positions used by GameCanvas.getYBackground. */
public class BackgroundAlignerDialog extends JInternalFrame {
    private final BufferedImage[] images = new BufferedImage[4];
    private final int[] y = new int[4];
    private final JButton[] choose = new JButton[4];
    private final JCheckBox[] layerVisible = new JCheckBox[4];
    private final JSpinner[] values = new JSpinner[4];
    private final JComboBox<Integer> selected = new JComboBox<>(new Integer[]{0, 1, 2, 3});
    private final JSpinner type = new JSpinner(new SpinnerNumberModel(0, 0, 127, 1));
    private final JSpinner screenWidth = new JSpinner(new SpinnerNumberModel(1600, 320, 5000, 100));
    private final JSpinner screenHeight = new JSpinner(new SpinnerNumberModel(480, 100, 2000, 1));
    private final JSpinner cameraY = new JSpinner(new SpinnerNumberModel(1000, 0, 4000, 10));
    private final JSpinner step = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));
    private final JTextArea output = new JTextArea(7, 28);
    private final Preview preview = new Preview();
    private final CameraControl cameraControl = new CameraControl();
    private Point dragPoint;

    public BackgroundAlignerDialog() {
        super("Căn chỉnh Background (yb)", true, true, true, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        JPanel controls = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(3, 5, 3, 5); c.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < 4; i++) {
            final int layer = i; c.gridy = i; c.gridx = 0; controls.add(new JLabel("Layer " + i), c);
            c.gridx = 1; choose[i] = new JButton("Chọn ảnh..."); choose[i].addActionListener(e -> loadImage(layer)); controls.add(choose[i], c);
            c.gridx = 2; values[i] = new JSpinner(new SpinnerNumberModel(0, -10000, 10000, 1));
            values[i].addChangeListener(e -> { y[layer] = (Integer) values[layer].getValue(); refresh(); }); controls.add(values[i], c);
            c.gridx = 3; layerVisible[i] = new JCheckBox("Hiện", true); layerVisible[i].setOpaque(false);
            layerVisible[i].addActionListener(e -> preview.repaint()); controls.add(layerVisible[i], c);
        }
        c.gridy = 4; c.gridx = 0; controls.add(new JLabel("typeBg / chiều cao màn hình"), c);
        JPanel opts = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0)); opts.add(type); opts.add(new JLabel("Rộng")); opts.add(screenWidth); opts.add(new JLabel("Cao")); opts.add(screenHeight); opts.add(new JLabel("Camera Y")); opts.add(cameraY); opts.add(new JLabel("Bước px")); opts.add(step);
        c.gridx = 1; c.gridwidth = 2; controls.add(opts, c); c.gridwidth = 1;
        JButton defaults = new JButton("Tính vị trí mặc định"); defaults.addActionListener(e -> applyDefaults());
        JButton up = new JButton("▲"); JButton down = new JButton("▼");
        up.addActionListener(e -> nudge(-1)); down.addActionListener(e -> nudge(1));
        JButton isolate = new JButton("Chỉ xem layer");
        isolate.addActionListener(e -> { for (int i=0;i<4;i++) layerVisible[i].setSelected(i==selected.getSelectedIndex()); preview.repaint(); });
        JButton showAll = new JButton("Hiện tất cả");
        showAll.addActionListener(e -> { for (JCheckBox check : layerVisible) check.setSelected(true); preview.repaint(); });
        JButton bringIntoView = new JButton("Đưa layer vào khung");
        bringIntoView.addActionListener(e -> bringSelectedLayerIntoView());
        JButton clearAll = new JButton("Xóa hết");
        clearAll.addActionListener(e -> resetPanel());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT)); actions.add(defaults); actions.add(new JLabel("Layer đang chọn:")); actions.add(selected); actions.add(up); actions.add(down); actions.add(bringIntoView); actions.add(isolate); actions.add(showAll); actions.add(clearAll);
        c.gridy = 5; c.gridx = 0; c.gridwidth = 3; controls.add(actions, c);
        JPanel right = new JPanel(new BorderLayout(4, 4)); right.add(controls, BorderLayout.NORTH);
        right.setPreferredSize(new Dimension(820, 500));
        right.setMinimumSize(new Dimension(700, 400));
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12)); output.setText(exportText());
        right.add(new JScrollPane(output), BorderLayout.CENTER);
        JButton copy = new JButton("Copy code"); copy.addActionListener(e -> { output.setText(exportText()); output.selectAll(); output.copy(); });
        right.add(copy, BorderLayout.SOUTH);
        JScrollPane previewScroll = new JScrollPane(preview);
        previewScroll.getViewport().setBackground(new Color(12, 14, 20));
        previewScroll.setPreferredSize(new Dimension(650, 500));
        previewScroll.setMinimumSize(new Dimension(350, 350));
        JPanel previewArea = new JPanel(new BorderLayout());
        previewArea.add(previewScroll, BorderLayout.CENTER);
        JPanel cameraRail = new JPanel(new BorderLayout());
        cameraRail.setOpaque(false);
        cameraRail.add(cameraControl, BorderLayout.NORTH);
        previewArea.add(cameraRail, BorderLayout.EAST);
        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, previewArea, right);
        mainSplit.setResizeWeight(0.46);
        mainSplit.setDividerLocation(650);
        mainSplit.setContinuousLayout(true);
        add(mainSplit, BorderLayout.CENTER);
        MouseAdapter mouse = new MouseAdapter() {
            public void mousePressed(MouseEvent e) { dragPoint = e.getPoint(); int hit = preview.layerAt(e.getPoint()); if (hit >= 0) selected.setSelectedIndex(hit); }
            public void mouseDragged(MouseEvent e) { if (dragPoint != null) { int dy=e.getY()-dragPoint.y; nudgePixels(dy); dragPoint=e.getPoint(); } }
            public void mouseReleased(MouseEvent e) { dragPoint=null; }
        };
        preview.addMouseListener(mouse); preview.addMouseMotionListener(mouse);
        preview.setFocusable(true);
        preview.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("UP"), "up");
        preview.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("DOWN"), "down");
        preview.getActionMap().put("up", new AbstractAction(){public void actionPerformed(ActionEvent e){nudge(-1);}});
        preview.getActionMap().put("down", new AbstractAction(){public void actionPerformed(ActionEvent e){nudge(1);}});
        type.addChangeListener(e -> applyDefaults()); screenHeight.addChangeListener(e -> { applyDefaults(); cameraControl.revalidate(); cameraControl.repaint(); });
        screenWidth.addChangeListener(e -> preview.revalidate());
        cameraY.addChangeListener(e -> { preview.repaint(); cameraControl.repaint(); });
        applyDefaults(); setSize(1500, 680); setMinimumSize(new Dimension(1250, 560));
    }

    private void loadImage(int layer) {
        FileDialog chooser = new FileDialog(com.girlkun.tool.main.Main.I, "Chọn ảnh layer " + layer, FileDialog.LOAD);
        chooser.setFilenameFilter((dir, name) -> {
            String lower = name.toLowerCase(java.util.Locale.ROOT);
            return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".bmp");
        });
        chooser.setVisible(true);
        if (chooser.getFile() != null) try {
            File selectedFile = new File(chooser.getDirectory(), chooser.getFile());
            images[layer] = ImageIO.read(selectedFile);
            if (images[layer] != null) {
                choose[layer].setText(selectedFile.getName());
                // Recalculate with the new image dimensions, but commit only this layer's y value.
                int[] previousY = y.clone();
                applyDefaults();
                int newLayerY = y[layer];
                for (int i = 0; i < y.length; i++) if (i != layer) set(i, previousY[i]);
                set(layer, newLayerY);
                selected.setSelectedIndex(layer);
                refresh();
            }
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Không đọc được ảnh: " + ex.getMessage()); }
    }
    // Selected backgrounds are x4 source assets; Client coordinates use their quarter-size dimensions.
    private int h(int i) {
        if (images[i] != null) return Math.max(1, images[i].getHeight() / 4);
        // When only some layers are loaded, estimate missing heights from a loaded layer
        // so a high-index layer (especially layer 3) is still positioned inside the preview.
        for (int distance = 1; distance < images.length; distance++) {
            int before = i - distance, after = i + distance;
            if (before >= 0 && images[before] != null) return Math.max(1, images[before].getHeight() / 4);
            if (after < images.length && images[after] != null) return Math.max(1, images[after].getHeight() / 4);
        }
        return 0;
    }
    private void set(int i, int v) { y[i]=v; values[i].setValue(v); }
    private void applyDefaults() {
        int t=(Integer)type.getValue(), gh=(Integer)screenHeight.getValue();
        int[] a=new int[4];
        switch(t) {
            case 0: a[0]=gh-h(0)+70; a[1]=a[0]-h(1)+20; a[2]=a[1]-h(2)+30; a[3]=a[2]-h(3)+50; break;
            case 1: a[0]=gh-h(0)+120; a[1]=a[0]-h(1)+40; a[2]=a[1]-90; a[3]=a[2]-25; break;
            case 2: case 19: a[0]=gh-h(0)+150; a[1]=a[0]-h(1)-60; a[2]=a[1]-h(2)-40; a[3]=a[2]-h(3)-10; break;
            case 3: a[0]=gh-h(0)+10; a[1]=a[0]+80; a[2]=a[1]-h(2)-10; break;
            case 4: a[0]=gh-h(0)+130; a[1]=a[0]-h(1); a[2]=a[1]-h(2)-20; a[3]=a[1]-h(2)-80; break;
            case 5: a[0]=gh-h(0)+40; a[1]=a[0]-h(1)+10; a[2]=a[1]-h(2)+15; a[3]=a[2]-h(3)+50; break;
            case 6: a[0]=gh-h(0)+100; a[1]=a[0]-h(1)-30; a[2]=a[1]-h(2)+10; a[3]=a[2]-h(3)+15; break;
            case 7: a[0]=gh-h(0)+20; a[1]=a[0]-h(1)+15; a[2]=a[1]-h(2)+20; a[3]=a[1]-h(2)-10; break;
            case 8: case 17: case 44: case 45: case 57: case 59: case 60:
                a[0]=gh-103+150; a[1]=a[0]-h(1)+30; a[2]=a[1]-h(2)+40; a[3]=a[2]-h(3)+25;
                if(t==57||t==60){a[3]=a[2]-h(3)-40;a[0]+=10;} break;
            case 9: a[0]=gh-h(0)+100;a[1]=a[0]-h(1)+22;a[2]=a[1]-h(2)+50;a[3]=a[2]-h(3);break;
            case 10: a[0]=gh-h(0)-45;a[1]=a[0]-h(1)-10;break;
            case 11: a[0]=gh-h(0)+60;a[1]=a[0]-h(1)+5;a[2]=a[1]-h(2)-15;break;
            case 12:a[0]=gh+40;a[1]=a[0]-40;a[2]=a[1]-40;break;
            case 13:a[0]=gh-80;a[1]=a[0];break;
            case 15:a[0]=gh-20;a[1]=a[0]-80;break;
            case 16:a[0]=gh-h(0)+75;a[1]=a[0]-h(1)+50;a[2]=a[1]-h(2)+50;a[3]=a[2]-h(3)+90;break;
            case 28:case 35:a[0]=gh-h(0)+260;a[1]=a[0]-h(1)+50;a[2]=a[1]-h(2)+50;a[3]=a[2]-h(3)+90;break;
            case 30:case 48:a[0]=gh-h(0)+160;a[1]=a[0]-h(1)+50;a[2]=a[1]-h(2)+50;a[3]=a[2]-h(3)+90;break;
            case 41:case 42:a[0]=gh-h(0)+250;a[1]=a[0]-h(1)+180;a[2]=a[1]-h(2)+140;a[3]=a[2]-h(3)+90;break;
            default:a[0]=gh-h(0)+75;a[1]=a[0]-h(1)+50;a[2]=a[1]-h(2)+50;a[3]=a[2]-h(3)+90;
        }
        if(t==33||t==58){a[0]+=55;a[1]+=t==33?45:30;a[2]+=50;}
        if(t==40){a[0]+=45;a[1]+=20;a[2]-=10;} if(t==24){a[0]+=80;a[1]+=40;a[2]+=20;a[3]-=46;}
        if(t==17){a[0]+=90;a[1]+=55;a[2]+=50;} if(t==66){a[0]+=120;a[1]+=80;a[2]+=45;}
        for(int i=0;i<4;i++) set(i,a[i]); refresh();
    }
    private void nudge(int direction) { nudgePixels(direction*(Integer)step.getValue()); }
    private void nudgePixels(int delta) { int i=selected.getSelectedIndex(); set(i,y[i]+delta); refresh(); }
    private void bringSelectedLayerIntoView() {
        int i = selected.getSelectedIndex();
        int layerHeight = h(i);
        int canvasHeight = (Integer) screenHeight.getValue();
        int nextY = y[i];
        if (nextY < 0) nextY = 0;
        if (nextY + layerHeight > canvasHeight) nextY = Math.max(0, canvasHeight - layerHeight);
        set(i, nextY);
        layerVisible[i].setSelected(true);
        refresh();
    }
    private void resetPanel() {
        for (int i = 0; i < images.length; i++) {
            images[i] = null;
            choose[i].setText("Chọn ảnh...");
            layerVisible[i].setSelected(true);
            set(i, 0);
        }
        selected.setSelectedIndex(0);
        type.setValue(0);
        screenWidth.setValue(1600);
        screenHeight.setValue(480);
        cameraY.setValue(1000);
        step.setValue(1);
        applyDefaults();
        preview.revalidate();
        refresh();
    }
    private String exportText() {
        StringBuilder b = new StringBuilder("case ").append(type.getValue()).append(":\n{\n");
        for (int i = 0; i < 4; i++) {
            int offset = i == 0
                    ? y[0] - ((Integer) screenHeight.getValue() - h(0))
                    : y[i] - (y[i - 1] - h(i));
            b.append("    yb[").append(i).append("] = ")
                    .append(i == 0 ? "gH - bgH[0]" : "yb[" + (i - 1) + "] - bgH[" + i + "]");
            if (offset > 0) b.append(" + ").append(offset);
            else if (offset < 0) b.append(" - ").append(-offset);
            b.append(";\n");
        }
        return b.append("    break;\n}").toString();
    }
    private int cameraShift(int layer) {
        int t = (Integer) type.getValue();
        int[] speeds;
        switch (t) {
            case 0: speeds = new int[]{2, 3, 4, 6}; break;
            case 1: speeds = new int[]{1, 2, 3, 6}; break;
            case 2: case 19: speeds = new int[]{1, 2, 5, 8}; break;
            case 3: speeds = new int[]{0, 0, 2, 0}; break;
            case 4: speeds = new int[]{1, 2, 3, 7}; break;
            case 5: speeds = new int[]{4, 6, 10, 15}; break;
            case 6: speeds = new int[]{2, 3, 4, 7}; break;
            case 7: speeds = new int[]{3, 4, 5, 6}; break;
            case 8: speeds = new int[]{1, 2, 4, 8}; break;
            case 44: case 45: case 57: case 59: speeds = new int[]{2, 2, 2, 8}; break;
            case 9: speeds = new int[]{2, 3, 5, 8}; break;
            case 10: speeds = new int[]{0, 2, 0, 0}; break;
            case 11: speeds = new int[]{2, 3, 6, 0}; break;
            case 12: speeds = new int[]{2, 3, 4, 0}; break;
            case 13: speeds = new int[]{5, 0, 0, 0}; break;
            case 15: speeds = new int[]{2, 3, 0, 0}; break;
            case 16: speeds = new int[]{2, 3, 4, 6}; break;
            default: speeds = new int[]{2, 3, 4, 6}; break;
        }
        // The handle represents the character's vertical travel; scenery moves in the opposite direction.
        return speeds[layer] == 0 ? 0 : -(((Integer) cameraY.getValue()) >> speeds[layer]);
    }
    private void refresh() { preview.repaint(); if(output!=null) output.setText(exportText()); }

    private class Preview extends JPanel {
        Preview(){setBackground(new Color(28,30,38));}
        public Dimension getPreferredSize(){return new Dimension((Integer)screenWidth.getValue(), (Integer)screenHeight.getValue());}
        protected void paintComponent(Graphics g0){super.paintComponent(g0); Graphics2D g=(Graphics2D)g0.create(); int gh=(Integer)screenHeight.getValue(), cw=(Integer)screenWidth.getValue(); g.clipRect(0,0,cw,gh); g.setColor(new Color(12,14,20));g.fillRect(0,0,cw,gh);
            // Client paints higher numbered BG layers first, so layer 0 is composited on top.
            for(int i=3;i>=0;i--) if(layerVisible[i].isSelected()&&images[i]!=null){int iw=Math.max(1,images[i].getWidth()/4), ih=Math.max(1,images[i].getHeight()/4), py=y[i]-cameraShift(i); for(int x=0;x<cw;x+=iw){g.drawImage(images[i],x,py,x+iw,py+ih,0,0,images[i].getWidth(),images[i].getHeight(),null); if(selected.getSelectedIndex()==i){g.setColor(new Color(255,220,70));g.drawRect(x,py,iw-1,ih-1);}}}
            g.setColor(Color.WHITE);g.drawRect(0,0,cw-1,gh-1);g.drawString("Preview "+cw+" x "+gh+" | ảnh x4 25% | Camera Y="+cameraY.getValue(),8,16);g.dispose();}
        int layerAt(Point p){for(int i=0;i<4;i++)if(layerVisible[i].isSelected()&&images[i]!=null){int py=y[i]-cameraShift(i), ih=Math.max(1,images[i].getHeight()/4);if(p.y>=py&&p.y<py+ih)return i;}return -1;}
    }

    /** Fixed camera-position handle at the right edge of the preview viewport. */
    private class CameraControl extends JComponent {
        private boolean dragging;
        CameraControl() {
            setToolTipText("Kéo nút tròn lên/xuống để thay đổi vị trí camera");
            MouseAdapter mouse = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { dragging = true; updateCamera(e.getY()); }
                @Override public void mouseDragged(MouseEvent e) { if (dragging) updateCamera(e.getY()); }
                @Override public void mouseReleased(MouseEvent e) { dragging = false; }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }
        @Override public Dimension getPreferredSize() { return new Dimension(32, (Integer) screenHeight.getValue()); }
        @Override public Dimension getMinimumSize() { return getPreferredSize(); }
        @Override public Dimension getMaximumSize() { return getPreferredSize(); }
        private void updateCamera(int mouseY) {
            int top = 7, bottom = Math.max(top + 1, getHeight() - 8);
            int clamped = Math.max(top, Math.min(bottom, mouseY));
            int value = (int) Math.round((bottom - clamped) * 4000.0 / (bottom - top));
            cameraY.setValue(value);
        }
        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int cx = getWidth() / 2, top = 0, bottom = Math.max(top + 1, getHeight() - 1);
            g.setColor(new Color(110, 115, 130));
            g.setStroke(new BasicStroke(2f));
            g.drawLine(cx, top, cx, bottom);
            int value = (Integer) cameraY.getValue();
            int knobTop = 7, knobBottom = Math.max(knobTop + 1, getHeight() - 8);
            int knobY = knobBottom - (int) Math.round(value * (knobBottom - knobTop) / 4000.0);
            g.setColor(new Color(245, 190, 55));
            g.fillOval(cx - 7, knobY - 7, 14, 14);
            g.setColor(Color.WHITE);
            g.drawOval(cx - 7, knobY - 7, 14, 14);
            g.dispose();
        }
    }
}
