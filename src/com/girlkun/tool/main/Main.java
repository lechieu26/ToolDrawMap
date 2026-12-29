package com.girlkun.tool.main;

import com.formdev.flatlaf.intellijthemes.FlatDarkPurpleIJTheme;
import com.girlkun.database.GirlkunDB;
import com.girlkun.tool.screens.draw_map_scr.DrawMapScr;
import com.girlkun.tool.screens.npc_scr.CreateNPCScr;
import com.girlkun.tool.screens.server.ServerRunnerScr;
import com.girlkun.tool.screens.mob_reward.MobRewardScr;
import com.girlkun.tool.screens.spin_item.SpinItemScr;
import com.girlkun.tool.screens.part_scr.AddSkinScr;
import com.girlkun.tool.screens.skin_aura.SkinAuraScr;
import com.girlkun.tool.screens.effect_scr.EffectEditor;
import com.girlkun.tool.screens.effect_scr.FlagBagEditor;
import com.girlkun.tool.screens.mob_scr.MobEditor;
import com.girlkun.tool.screens.sprite_scr.SpriteEditorScr;
import com.girlkun.tool.screens.path_scr.PathEditor;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.GroupLayout;
import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;

import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JButton;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.GroupLayout.Alignment;

/**
 * Draw Map Tool - Tách từ GirlkunToolCBRO
 * Công cụ vẽ và chỉnh sửa map cho game NRO
 */
public class Main extends JFrame {

    public static Main I;
    private boolean fullScr = false;
    private Color unFullScreen = new Color(204, 204, 255);
    private Color fullScreen = new Color(255, 0, 204);
    private int cX, cY, cW, cH;

    private JMenuItem btnDrawMap;
    private JButton btnFullScreen;
    private JButton btnDrawMapToolbar;
    private JButton btnPathEditor;
    private JButton btnCreateItemIcon;
    private JButton btnMobEditor;
    private JButton btnImageScaler;
    private JButton btnBackgroundAligner;
    private JButton btnTeaShopManager;
    private JButton btnCreateNPC;
    private JButton btnDbConfig;
    private JButton btnRunServer;
    private JButton btnCreateBoss;
    private JButton btnEffectEditor;
    private JButton btnMobReward;
    private JButton btnSpinItem;
    private JButton btnAddSkin;
    private JButton btnSkinAura;
    private JButton btnCreateSkill;
    private JDesktopPane desktop;
    private JMenu jMenu1;
    private JMenuBar jMenuBar1;
    private JPanel jPanel1;
    private JScrollPane jScrollPane1;
    private JToolBar jToolBar1;

    public Main() {
        initComponents();
        setup();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent windowEvent) {
                GirlkunDB.close();
            }
        });
        I = this;

        // Hiển thị DbConfigScr đầu tiên khi khởi động
        EventQueue.invokeLater(() -> {
            try {
                Thread.sleep(500); // Đợi UI load xong
                // Mở cửa sổ cấu hình DB đầu tiên
                openDbConfig();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void initComponents() {
        jToolBar1 = new JToolBar();
        btnFullScreen = new JButton();
        jScrollPane1 = new JScrollPane();
        jPanel1 = new JPanel();
        desktop = new JDesktopPane();
        jMenuBar1 = new JMenuBar();
        jMenu1 = new JMenu();
        btnDrawMap = new JMenuItem();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        jToolBar1.setFloatable(false);
        jToolBar1.setOrientation(JToolBar.VERTICAL);
        jToolBar1.setRollover(true);

        btnFullScreen.setBackground(new Color(255, 0, 204));
        btnFullScreen.setForeground(Color.WHITE);
        btnFullScreen.setText("Full screen");
        btnFullScreen.setFocusable(false);
        btnFullScreen.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnFullScreen.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnFullScreen.addActionListener(this::btnFullScreenActionPerformed);
        jToolBar1.add(btnFullScreen);

        btnDbConfig = new JButton();
        btnDbConfig.setBackground(new Color(0, 128, 128));
        btnDbConfig.setForeground(Color.WHITE);
        btnDbConfig.setText("Cấu hình DB");
        btnDbConfig.setFocusable(false);
        btnDbConfig.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnDbConfig.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnDbConfig.addActionListener(this::btnDbConfigActionPerformed);
        jToolBar1.add(btnDbConfig);

        btnRunServer = new JButton();
        btnRunServer.setBackground(new Color(255, 69, 0));
        btnRunServer.setForeground(Color.WHITE);
        btnRunServer.setText("Run Server");
        btnRunServer.setFocusable(false);
        btnRunServer.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnRunServer.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnRunServer.addActionListener(this::btnRunServerActionPerformed);
        jToolBar1.add(btnRunServer);

        btnDrawMapToolbar = new JButton();
        btnDrawMapToolbar.setBackground(new Color(0, 153, 204));
        btnDrawMapToolbar.setForeground(Color.WHITE);
        btnDrawMapToolbar.setText("Draw Map");
        btnDrawMapToolbar.setFocusable(false);
        btnDrawMapToolbar.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnDrawMapToolbar.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnDrawMapToolbar.addActionListener(this::btnDrawMapActionPerformed);
        jToolBar1.add(btnDrawMapToolbar);

        btnPathEditor = new JButton();
        btnPathEditor.setBackground(new Color(153, 102, 0));
        btnPathEditor.setForeground(Color.WHITE);
        btnPathEditor.setText("Path Editor");
        btnPathEditor.setFocusable(false);
        btnPathEditor.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnPathEditor.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnPathEditor.addActionListener(this::btnPathEditorActionPerformed);
        jToolBar1.add(btnPathEditor);

        btnCreateItemIcon = new JButton();
        btnCreateItemIcon.setBackground(new Color(102, 0, 153));
        btnCreateItemIcon.setForeground(Color.WHITE);
        btnCreateItemIcon.setText("Create Item icon");
        btnCreateItemIcon.setFocusable(false);
        btnCreateItemIcon.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnCreateItemIcon.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnCreateItemIcon.addActionListener(this::btnCreateItemIconActionPerformed);
        jToolBar1.add(btnCreateItemIcon);

        btnMobEditor = new JButton();
        btnMobEditor.setBackground(new Color(0, 153, 51));
        btnMobEditor.setForeground(Color.WHITE);
        btnMobEditor.setText("Create Mob");
        btnMobEditor.setFocusable(false);
        btnMobEditor.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnMobEditor.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnMobEditor.addActionListener(this::btnMobEditorActionPerformed);
        jToolBar1.add(btnMobEditor);

        btnImageScaler = new JButton();
        btnImageScaler.setBackground(new Color(204, 102, 0));
        btnImageScaler.setForeground(Color.WHITE);
        btnImageScaler.setText("Image Scaler");
        btnImageScaler.setFocusable(false);
        btnImageScaler.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnImageScaler.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnImageScaler.addActionListener(this::btnImageScalerActionPerformed);
        jToolBar1.add(btnImageScaler);

        btnBackgroundAligner = new JButton();
        btnBackgroundAligner.setBackground(new Color(46, 125, 50));
        btnBackgroundAligner.setForeground(Color.WHITE);
        btnBackgroundAligner.setText("Căn Background");
        btnBackgroundAligner.setFocusable(false);
        btnBackgroundAligner.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnBackgroundAligner.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnBackgroundAligner.addActionListener(e -> openBackgroundAligner());
        jToolBar1.add(btnBackgroundAligner);

        JButton btnIndexedConverter = new JButton("Indexed Converter");
        btnIndexedConverter.setBackground(new Color(37, 99, 235));
        btnIndexedConverter.setForeground(Color.WHITE);
        btnIndexedConverter.setFocusable(false);
        btnIndexedConverter.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnIndexedConverter.setMaximumSize(new Dimension(Short.MAX_VALUE, 45));
        btnIndexedConverter.addActionListener(evt -> openIndexedConverter());
        jToolBar1.add(btnIndexedConverter);

        btnTeaShopManager = new JButton();
        btnTeaShopManager.setBackground(new Color(204, 51, 102));
        btnTeaShopManager.setForeground(Color.WHITE);
        btnTeaShopManager.setText("Shop Manager");
        btnTeaShopManager.setFocusable(false);
        btnTeaShopManager.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnTeaShopManager.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnTeaShopManager.addActionListener(this::btnTeaShopManagerActionPerformed);
        jToolBar1.add(btnTeaShopManager);

        btnCreateNPC = new JButton();
        btnCreateNPC.setBackground(new Color(75, 0, 130));
        btnCreateNPC.setForeground(Color.WHITE);
        btnCreateNPC.setText("Create NPC");
        btnCreateNPC.setFocusable(false);
        btnCreateNPC.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnCreateNPC.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnCreateNPC.addActionListener(this::btnCreateNPCActionPerformed);
        jToolBar1.add(btnCreateNPC);

        btnCreateBoss = new JButton();
        btnCreateBoss.setBackground(new Color(178, 34, 34)); // Firebrick red
        btnCreateBoss.setForeground(Color.WHITE);
        btnCreateBoss.setText("Create Boss");
        btnCreateBoss.setFocusable(false);
        btnCreateBoss.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnCreateBoss.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnCreateBoss.addActionListener(this::btnCreateBossActionPerformed);
        jToolBar1.add(btnCreateBoss);

        btnEffectEditor = new JButton();
        btnEffectEditor.setBackground(new Color(255, 105, 180)); // Hot Pink
        btnEffectEditor.setForeground(Color.WHITE);
        btnEffectEditor.setText("Effect editor");
        btnEffectEditor.setFocusable(false);
        btnEffectEditor.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnEffectEditor.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnEffectEditor.addActionListener(this::btnEffectEditorActionPerformed);
        jToolBar1.add(btnEffectEditor);

        JButton btnFlagBag = new JButton("Flag bag");
        btnFlagBag.setBackground(new Color(70, 130, 180));
        btnFlagBag.setForeground(Color.WHITE);
        btnFlagBag.setFocusable(false);
        btnFlagBag.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnFlagBag.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnFlagBag.addActionListener(evt -> openFlagBagEditor());
        jToolBar1.add(btnFlagBag);

        btnMobReward = new JButton();
        btnMobReward.setBackground(new Color(255, 140, 0)); // Dark Orange
        btnMobReward.setForeground(Color.WHITE);
        btnMobReward.setText("Mob Reward");
        btnMobReward.setFocusable(false);
        btnMobReward.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnMobReward.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnMobReward.addActionListener(this::btnMobRewardActionPerformed);
        jToolBar1.add(btnMobReward);

        btnSpinItem = new JButton();
        btnSpinItem.setBackground(new Color(148, 0, 211));
        btnSpinItem.setForeground(Color.WHITE);
        btnSpinItem.setText("Spin Item");
        btnSpinItem.setFocusable(false);
        btnSpinItem.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnSpinItem.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnSpinItem.addActionListener(this::btnSpinItemActionPerformed);
        jToolBar1.add(btnSpinItem);

        btnAddSkin = new JButton();
        btnAddSkin.setBackground(new Color(0, 128, 0));
        btnAddSkin.setForeground(Color.WHITE);
        btnAddSkin.setText("Add new Skin");
        btnAddSkin.setFocusable(false);
        btnAddSkin.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnAddSkin.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnAddSkin.addActionListener(this::btnAddSkinActionPerformed);
        jToolBar1.add(btnAddSkin);

        btnSkinAura = new JButton();
        btnSkinAura.setBackground(new Color(123, 31, 162));
        btnSkinAura.setForeground(Color.WHITE);
        btnSkinAura.setText("Skin Aura");
        btnSkinAura.setFocusable(false);
        btnSkinAura.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnSkinAura.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnSkinAura.addActionListener(this::btnSkinAuraActionPerformed);
        jToolBar1.add(btnSkinAura);

        btnCreateSkill = new JButton();
        btnCreateSkill.setBackground(new Color(0, 150, 136));
        btnCreateSkill.setForeground(Color.WHITE);
        btnCreateSkill.setText("Create Skill");
        btnCreateSkill.setFocusable(false);
        btnCreateSkill.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnCreateSkill.setMaximumSize(new java.awt.Dimension(Short.MAX_VALUE, 45));
        btnCreateSkill.addActionListener(evt -> openCreateSkill());
        jToolBar1.add(btnCreateSkill);

        jPanel1.setPreferredSize(new Dimension(1200, 950));
        jPanel1.setLayout(new BorderLayout());

        desktop.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
        desktop.setPreferredSize(new Dimension(1200, 950));

        GroupLayout desktopLayout = new GroupLayout(desktop);
        desktop.setLayout(desktopLayout);
        desktopLayout.setHorizontalGroup(desktopLayout.createParallelGroup(Alignment.LEADING).addGap(0, 32767, 32767));
        desktopLayout.setVerticalGroup(desktopLayout.createParallelGroup(Alignment.LEADING).addGap(0, 853, 32767));

        jPanel1.add(desktop, BorderLayout.CENTER);
        jScrollPane1.setViewportView(jPanel1);

        jMenu1.setText("Draw Map Tool");

        btnDrawMap.setAccelerator(
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_D, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        btnDrawMap.setText("New Draw Map Window");
        btnDrawMap.addActionListener(this::btnDrawMapActionPerformed);
        jMenu1.add(btnDrawMap);

        jMenuBar1.add(jMenu1);
        setJMenuBar(jMenuBar1);

        GroupLayout layout = new GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addComponent(jToolBar1, GroupLayout.PREFERRED_SIZE, 180, GroupLayout.PREFERRED_SIZE)
                                .addGap(0, 0, 0)
                                .addComponent(jScrollPane1, GroupLayout.DEFAULT_SIZE, 1669, Short.MAX_VALUE)));
        layout.setVerticalGroup(
                layout.createParallelGroup(Alignment.LEADING)
                        .addComponent(jScrollPane1, GroupLayout.DEFAULT_SIZE, 872, Short.MAX_VALUE)
                        .addGroup(Alignment.TRAILING, layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jToolBar1, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE,
                                        Short.MAX_VALUE)));

        pack();
    }

    private void btnFullScreenActionPerformed(ActionEvent evt) {
        fullScr = !fullScr;
        if (fullScr) {
            cX = getX();
            cY = getY();
            cW = getWidth();
            cH = getHeight();
            setExtendedState(JFrame.MAXIMIZED_BOTH);
            btnFullScreen.setBackground(unFullScreen);
        } else {
            setSize(new Dimension(cW, cH));
            setLocation(cX, cY);
            btnFullScreen.setBackground(fullScreen);
        }
        dispose();
        setUndecorated(fullScr);
        setVisible(true);
    }

    private void btnDrawMapActionPerformed(ActionEvent evt) {
        openDrawMap();
    }

    private void minimizeAllFrames() {
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            try {
                if (!frame.isIcon()) {
                    frame.setIcon(true);
                }
            } catch (java.beans.PropertyVetoException e) {
                e.printStackTrace();
            }
        }
    }

    private void openDrawMap() {
        minimizeAllFrames();
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof DrawMapScr) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }
        DrawMapScr drawMapScr = new DrawMapScr();
        desktop.add(drawMapScr);
        drawMapScr.setLocation(0, 0);
        drawMapScr.setVisible(true);
    }

    private void btnPathEditorActionPerformed(ActionEvent evt) {
        openPathEditor();
    }

    private void openPathEditor() {
        minimizeAllFrames();
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof PathEditor) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }
        PathEditor scr = new PathEditor();
        desktop.add(scr);
        scr.setLocation(0, 0);
        scr.setVisible(true);
        try {
            scr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void btnCreateItemIconActionPerformed(ActionEvent evt) {
        openSpriteEditor();
    }

    private void btnMobEditorActionPerformed(ActionEvent evt) {
        openMobEditor();
    }

    private void openMobEditor() {
        minimizeAllFrames();
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof MobEditor) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }
        MobEditor scr = new MobEditor();
        desktop.add(scr);
        scr.setLocation(0, 0);
        scr.setVisible(true);
        try {
            scr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private java.io.File findRelativeFile(String relativePath, int maxLevels) throws Exception {
        // Support IDE, dist JAR and packaged app launches, including paths with spaces.
        java.io.File codeLocation = new java.io.File(
                Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        java.io.File[] roots = {new java.io.File(System.getProperty("user.dir")),
            codeLocation.isDirectory() ? codeLocation : codeLocation.getParentFile()};
        for (java.io.File root : roots) {
            for (int level = 0; root != null && level < maxLevels; level++, root = root.getParentFile()) {
                java.io.File target = new java.io.File(root, relativePath);
                if (target.isFile()) {
                    return target;
                }
            }
        }
        return null;
    }

    private void openIndexedConverter() {
        try {
            java.io.File executable = findRelativeFile("external tools/ConvertImgToIndexedMode.exe", 4);
            if (executable != null) {
                new ProcessBuilder(executable.getAbsolutePath())
                        .directory(executable.getParentFile()).start();
                return;
            }
            javax.swing.JOptionPane.showMessageDialog(this,
                    "Không tìm thấy external tools/ConvertImgToIndexedMode.exe",
                    "Indexed Converter", javax.swing.JOptionPane.ERROR_MESSAGE);
        } catch (Exception error) {
            javax.swing.JOptionPane.showMessageDialog(this,
                    "Không thể mở Indexed Converter: " + error.getMessage(),
                    "Indexed Converter", javax.swing.JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openCreateSkill() {
        try {
            java.io.File startScript = findRelativeFile("SkillCreate/start.bat", 6);
            if (startScript != null) {
                new ProcessBuilder("cmd", "/c", "start", "\"Create Skill\"", startScript.getName())
                        .directory(startScript.getParentFile())
                        .start();
                return;
            }
            javax.swing.JOptionPane.showMessageDialog(this,
                    "Không tìm thấy SkillCreate/start.bat",
                    "Create Skill", javax.swing.JOptionPane.ERROR_MESSAGE);
        } catch (Exception error) {
            javax.swing.JOptionPane.showMessageDialog(this,
                    "Không thể mở Create Skill: " + error.getMessage(),
                    "Create Skill", javax.swing.JOptionPane.ERROR_MESSAGE);
        }
    }

    private void btnImageScalerActionPerformed(ActionEvent evt) {
        openImageScaler();
    }

    private void openImageScaler() {
        minimizeAllFrames();
        // Check existing
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof com.girlkun.tool.screens.image_scaler.ImageScalerDialog) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }

        // New instance
        com.girlkun.tool.screens.image_scaler.ImageScalerDialog imageScaler = new com.girlkun.tool.screens.image_scaler.ImageScalerDialog();
        desktop.add(imageScaler);
        imageScaler.setLocation(0, 0);
        imageScaler.setVisible(true);
        try {
            imageScaler.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void openBackgroundAligner() {
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof com.girlkun.tool.screens.draw_map_scr.BackgroundAlignerDialog) {
                try { if (frame.isIcon()) frame.setIcon(false); frame.setSelected(true); frame.moveToFront(); }
                catch (java.beans.PropertyVetoException e) { e.printStackTrace(); }
                return;
            }
        }
        com.girlkun.tool.screens.draw_map_scr.BackgroundAlignerDialog dialog =
                new com.girlkun.tool.screens.draw_map_scr.BackgroundAlignerDialog();
        desktop.add(dialog); dialog.setLocation(0, 0); dialog.setVisible(true);
        try { dialog.setSelected(true); } catch (java.beans.PropertyVetoException e) { e.printStackTrace(); }
    }

    private void btnTeaShopManagerActionPerformed(ActionEvent evt) {
        openTeaShopManager();
    }

    private void openTeaShopManager() {
        minimizeAllFrames();
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof com.girlkun.tool.shopmanager.ui.ShopManagerScr) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }

        com.girlkun.tool.shopmanager.ui.ShopManagerScr scr = new com.girlkun.tool.shopmanager.ui.ShopManagerScr();
        desktop.add(scr);
        scr.setLocation(0, 0);
        scr.setVisible(true);
        try {
            scr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void btnCreateNPCActionPerformed(ActionEvent evt) {
        openCreateNPC();
    }

    private void openCreateNPC() {
        minimizeAllFrames();
        // Check existing
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof CreateNPCScr) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }

        // New instance
        CreateNPCScr createNPCScr = new CreateNPCScr();
        desktop.add(createNPCScr);
        createNPCScr.setLocation(0, 0);
        createNPCScr.setVisible(true);
        try {
            createNPCScr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void btnRunServerActionPerformed(ActionEvent evt) {
        openServerRunner();
    }

    private void openServerRunner() {
        minimizeAllFrames();
        // Check existing
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof ServerRunnerScr) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }

        // New instance
        ServerRunnerScr serverRunnerScr = new ServerRunnerScr();
        desktop.add(serverRunnerScr);
        serverRunnerScr.setLocation(0, 0);
        serverRunnerScr.setVisible(true);
        try {
            serverRunnerScr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void btnDbConfigActionPerformed(ActionEvent evt) {
        openDbConfig();
    }

    private void openDbConfig() {
        minimizeAllFrames();
        // Check existing
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof com.girlkun.tool.shopmanager.ui.DbConfigScr) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }

        // New instance
        com.girlkun.tool.shopmanager.ui.DbConfigScr dbConfigScr = new com.girlkun.tool.shopmanager.ui.DbConfigScr();
        desktop.add(dbConfigScr);
        dbConfigScr.setLocation(0, 0);
        dbConfigScr.setVisible(true);
        try {
            dbConfigScr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void btnCreateBossActionPerformed(ActionEvent evt) {
        openCreateBoss();
    }

    private void openCreateBoss() {
        minimizeAllFrames();
        // Check existing
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof com.girlkun.tool.screens.boss_scr.CreateBossScr) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }

        // New instance
        com.girlkun.tool.screens.boss_scr.CreateBossScr createBossScr = new com.girlkun.tool.screens.boss_scr.CreateBossScr();
        desktop.add(createBossScr);
        createBossScr.setLocation(0, 0);
        createBossScr.setVisible(true);
        try {
            createBossScr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void btnEffectEditorActionPerformed(ActionEvent evt) {
        openEffectEditor();
    }

    private void btnMobRewardActionPerformed(ActionEvent evt) {
        openMobReward();
    }

    private void btnSpinItemActionPerformed(ActionEvent evt) {
        openSpinItem();
    }

    private void openSpinItem() {
        minimizeAllFrames();
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof SpinItemScr) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }

        SpinItemScr spinItemScr = new SpinItemScr();
        desktop.add(spinItemScr);
        spinItemScr.setLocation(0, 0);
        spinItemScr.setVisible(true);
        try {
            spinItemScr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void btnAddSkinActionPerformed(ActionEvent evt) {
        openAddSkin();
    }

    private void btnSkinAuraActionPerformed(ActionEvent evt) {
        openSkinAura();
    }

    private void openMobReward() {
        minimizeAllFrames();
        // Check existing
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof MobRewardScr) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }

        // New instance
        MobRewardScr mobRewardScr = new MobRewardScr();
        desktop.add(mobRewardScr);
        mobRewardScr.setLocation(0, 0);
        mobRewardScr.setVisible(true);
        try {
            mobRewardScr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void openAddSkin() {
        minimizeAllFrames();
        // Check existing
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof AddSkinScr) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }

        // New instance
        AddSkinScr addSkinScr = new AddSkinScr();
        desktop.add(addSkinScr);
        addSkinScr.setLocation(0, 0);
        addSkinScr.setVisible(true);
        try {
            addSkinScr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void openSkinAura() {
        minimizeAllFrames();
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof SkinAuraScr) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }

        SkinAuraScr skinAuraScr = new SkinAuraScr();
        desktop.add(skinAuraScr);
        skinAuraScr.setLocation(0, 0);
        skinAuraScr.setVisible(true);
        try {
            skinAuraScr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void openEffectEditor() {
        minimizeAllFrames();
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof EffectEditor) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }
        EffectEditor scr = new EffectEditor();
        desktop.add(scr);
        scr.setLocation(0, 0);
        scr.setVisible(true);
        try {
            scr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void openFlagBagEditor() {
        minimizeAllFrames();
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof FlagBagEditor) {
                try {
                    if (frame.isIcon()) frame.setIcon(false);
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }
        FlagBagEditor editor = new FlagBagEditor();
        desktop.add(editor);
        editor.setLocation(0, 0);
        editor.setVisible(true);
        try {
            editor.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void openSpriteEditor() {
        minimizeAllFrames();
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof SpriteEditorScr) {
                try {
                    if (frame.isIcon()) {
                        frame.setIcon(false);
                    }
                    frame.setSelected(true);
                    frame.moveToFront();
                } catch (java.beans.PropertyVetoException e) {
                    e.printStackTrace();
                }
                return;
            }
        }
        SpriteEditorScr scr = new SpriteEditorScr();
        desktop.add(scr);
        scr.setLocation(0, 0);
        scr.setVisible(true);
        try {
            scr.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void openExternalTool(String name, String path, String exe, String desc) {
        minimizeAllFrames();
        // Check existing
        for (javax.swing.JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof com.girlkun.tool.screens.common.ExternalToolLauncher) {
                com.girlkun.tool.screens.common.ExternalToolLauncher tool = (com.girlkun.tool.screens.common.ExternalToolLauncher) frame;
                if (tool.getToolName().equals(name)) {
                    try {
                        if (frame.isIcon()) {
                            frame.setIcon(false);
                        }
                        frame.setSelected(true);
                        frame.moveToFront();
                    } catch (java.beans.PropertyVetoException e) {
                        e.printStackTrace();
                    }
                    return;
                }
            }
        }

        // New instance
        com.girlkun.tool.screens.common.ExternalToolLauncher launcher = new com.girlkun.tool.screens.common.ExternalToolLauncher(
                name, path, exe, desc);
        desktop.add(launcher);

        // Position - neo ở góc trên bên trái
        launcher.setLocation(0, 0);
        launcher.setVisible(true);
        try {
            launcher.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }

    private void setup() {
        setTitle("Draw Map Tool - NRO");
        setSize(1920, 1000);
        setLocationRelativeTo(null);
        jScrollPane1.getHorizontalScrollBar().setUnitIncrement(64);
        jScrollPane1.getVerticalScrollBar().setUnitIncrement(64);
    }

    public static void main(String[] args) {
        // Setup Look and Feel
        FlatDarkPurpleIJTheme.setup();

        EventQueue.invokeLater(() -> {
            System.out.println("=== Draw Map Tool ===");
            System.out.println("Đang load dữ liệu...");

            // Load Manager (database data)
            Manager.gI();

            // Connect Shop Manager DB in background
            com.girlkun.tool.shopmanager.services.ShopManagerDAO.gI().initBackground();

            // Show Main window
            new Main().setVisible(true);
        });
    }

    public JDesktopPane getDesktop() {
        return desktop;
    }
}
