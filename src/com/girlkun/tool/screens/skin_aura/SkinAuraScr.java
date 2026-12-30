package com.girlkun.tool.screens.skin_aura;

import com.girlkun.tool.shopmanager.services.ShopManagerDAO;
import com.girlkun.tool.utils.PathConfig;
import org.json.simple.JSONArray;
import org.json.simple.parser.JSONParser;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Màn hình cấu hình Aura cho Skin (`item_skin_aura`) và Body 2 Frame (`array_body_2_frames`).
 * Hỗ trợ xem trước nhân vật (giống Create Boss), chọn cải trang, chọn aura,
 * tự động load/lưu dữ liệu vào 2 bảng tương ứng.
 */
public class SkinAuraScr extends JInternalFrame {

    private static final int ZOOM = 4;
    private static final Pattern AUTO_AURA_PATTERN = Pattern.compile("^aura_(\\d+)_([01])_(\\d+)\\.png$");

    private static String getIconPath() {
        return PathConfig.getDataPath() + "/icon/x4";
    }

    private static String getAuraPath() {
        return PathConfig.getDataPath() + "/img_by_name/x4";
    }

    private static class PartFrame {
        final int iconId;
        final int dx, dy;

        PartFrame(int iconId, int dx, int dy) {
            this.iconId = iconId;
            this.dx = dx;
            this.dy = dy;
        }
    }

    private static class AuraPreview {
        final BufferedImage[] layers = new BufferedImage[2];
        final int[] frames = new int[2];

        void drawLayer(Graphics2D g, int layerIndex, int tick, int x, int y, double scale) {
            if (layerIndex < 0 || layerIndex >= layers.length) return;
            BufferedImage img = layers[layerIndex];
            if (img == null || frames[layerIndex] <= 0) return;
            int h = img.getHeight() / frames[layerIndex];
            if (h <= 0) return;
            int frame = Math.floorMod(tick, frames[layerIndex]);
            int wDraw = (int) Math.round(img.getWidth() * scale);
            int hDraw = (int) Math.round(h * scale);
            g.drawImage(img, x - wDraw / 2, y - hDraw, x - wDraw / 2 + wDraw, y,
                    0, frame * h, img.getWidth(), (frame + 1) * h, null);
        }

        void drawAll(Graphics2D g, int tick, int x, int y, double scale) {
            drawLayer(g, 0, tick, x, y, scale);
            drawLayer(g, 1, tick, x, y, scale);
        }

        ImageIcon icon() {
            BufferedImage icon = new BufferedImage(90, 90, BufferedImage.TYPE_INT_ARGB);
            int w = 1, h = 1;
            for (int i = 0; i < layers.length; i++) {
                if (layers[i] != null && frames[i] > 0) {
                    w = Math.max(w, layers[i].getWidth());
                    h = Math.max(h, layers[i].getHeight() / frames[i]);
                }
            }
            Graphics2D g = icon.createGraphics();
            drawAll(g, 0, 45, 88, Math.min(86.0 / w, 86.0 / h));
            g.dispose();
            return new ImageIcon(icon);
        }
    }

    private static final int[][][] CHAR_INFO = {
            { { 0, -13, 34 }, { 1, -8, 10 }, { 1, -9, 16 } }, // 0: Dung 1
            { { 0, -13, 35 }, { 1, -8, 10 }, { 1, -9, 17 } }, // 1: Dung 2
            { { 1, -10, 33 }, { 2, -10, 11 }, { 2, -8, 16 } }, // 2: Chay 1
            { { 1, -10, 32 }, { 3, -12, 10 }, { 3, -11, 15 } }, // 3: Chay 2
            { { 1, -10, 34 }, { 4, -8, 11 }, { 4, -7, 17 } }, // 4: Chay 3
            { { 1, -10, 34 }, { 5, -12, 11 }, { 5, -9, 17 } }, // 5: Chay 4
            { { 1, -10, 33 }, { 6, -10, 10 }, { 6, -8, 16 } }, // 6: Chay 5
            { { 0, -9, 36 }, { 7, -5, 17 }, { 7, -11, 25 } }, // 7: Nhay 1
            { { 0, -7, 35 }, { 0, -18, 22 }, { 7, -10, 25 } }, // 8: Bay 1
            { { 1, -11, 35 }, { 10, -3, 25 }, { 12, -10, 26 } }, // 9: Da 1
            { { 1, -11, 37 }, { 11, -3, 25 }, { 12, -11, 27 } }, // 10: Da 2
            { { 0, -14, 34 }, { 12, -8, 21 }, { 9, -7, 31 } }, // 11: Da 3
            { { 0, -12, 35 }, { 8, -5, 14 }, { 8, -15, 29 } }, // 12: Nhay xuong
            { { 1, -9, 34 }, { 9, -12, 9 }, { 10, -7, 19 } }, // 13: Dam 1
            { { 1, -13, 34 }, { 9, -12, 9 }, { 11, -10, 19 } }, // 14: Dam 2
            { { 1, -8, 32 }, { 9, -12, 9 }, { 2, -6, 15 } }, // 15: Dam 3
            { { 1, -8, 32 }, { 9, -12, 9 }, { 13, -12, 16 } }, // 16: Dam 4
            { { 0, -10, 31 }, { 9, -12, 9 }, { 7, -13, 20 } }, // 17: Gong 1
            { { 0, -11, 32 }, { 9, -12, 9 }, { 8, -15, 26 } }, // 18: Gong 2
            { { 0, -9, 33 }, { 9, -12, 9 }, { 14, -8, 18 } }, // 19: Tu chuong
            { { 0, -11, 33 }, { 9, -12, 9 }, { 15, -6, 19 } }, // 20: Chuong 1
            { { 0, -16, 31 }, { 9, -12, 9 }, { 9, -8, 28 } }, // 21: Dam moc
            { { 0, -14, 34 }, { 1, -8, 10 }, { 8, -16, 28 } }, // 22: Tu chuong 2
            { { 0, -8, 36 }, { 7, -5, 17 }, { 0, -5, 25 } }, // 23: Do don
            { { 0, -9, 31 }, { 9, -12, 9 }, { 0, -6, 20 } }, // 24: Do don 2
            { { 2, -9, 36 }, { 13, -5, 17 }, { 16, -11, 25 } }, // 25: Bong mo
            { { 1, -9, 34 }, { 8, -5, 13 }, { 10, -7, 19 } }, // 26: Bay dam 1
            { { 1, -13, 34 }, { 8, -5, 13 }, { 11, -10, 19 } }, // 27: Bay dam 2
            { { 1, -8, 32 }, { 8, -5, 13 }, { 2, -6, 15 } }, // 28: Bay dam 3
            { { 1, -8, 32 }, { 8, -5, 13 }, { 13, -12, 16 } }, // 29: Bay dam 4
            { { 0, -9, 33 }, { 8, -5, 13 }, { 14, -8, 18 } }, // 30: Bay tu
            { { 0, -11, 33 }, { 8, -5, 13 }, { 15, -6, 19 } }, // 31: Bay chuong
            { { 0, -16, 32 }, { 8, -5, 13 }, { 9, -8, 29 } } // 32: Bay moc
    };

    // Cached data
    private final List<ShopManagerDAO.CaiTrangTemplate> allSkins = new ArrayList<>();
    private final List<ShopManagerDAO.CaiTrangTemplate> filteredSkins = new ArrayList<>();
    private final Map<Integer, Integer> skinAuraMap = new HashMap<>();
    private final Map<Integer, SkinAuraDAO.Body2FrameRecord> body2FrameMap = new HashMap<>();

    // Preview assets & caches
    private final List<PartFrame> headFrames = new ArrayList<>();
    private final List<PartFrame> bodyFrames = new ArrayList<>();
    private final List<PartFrame> legFrames = new ArrayList<>();
    private final Map<Integer, BufferedImage> iconCache = new HashMap<>();
    private final Map<Integer, ImageIcon> smallIconCache = new HashMap<>();
    private final Map<Integer, AuraPreview> auraPreviews = new TreeMap<>();
    private boolean auraLoading = true;
    private String auraLoadError;

    // Selection state
    private ShopManagerDAO.CaiTrangTemplate selectedSkin;
    private Integer selectedAuraId;
    private Integer dbAuraId;
    private SkinAuraDAO.Body2FrameRecord dbBody2Frame;
    private List<Integer> previewBody2Imgs = Collections.emptyList();
    private boolean isUpdatingUi = false;

    // Animation state
    private SkinPreviewCanvas canvas;
    private javax.swing.Timer animationTimer;
    private int currentFrame = 0;
    private int auraFrame = 0;
    private int body2Tick = 0;
    private int animMode = 0; // 0: Stand, 1: Play All, 2: Pause

    // Left list UI
    private JTextField txtSearchLeft;
    private JComboBox<String> cboFilterMode;
    private DefaultTableModel skinListModel;
    private JTable tblSkins;
    private JLabel lblListCount;

    // Right config UI
    private JLabel lblSelectedIcon;
    private JLabel lblSelectedTitle;
    private JLabel lblSelectedParts;
    private JButton btnSelectSkin;
    private JButton btnSelectAura;
    private JButton btnClearAura;
    private JTextField txtAuraId;
    private JLabel lblAuraDbState;

    private JLabel lblTargetBodyId;
    private JTextField txtBody2Frame;
    private JSpinner spnBody2Speed;
    private JLabel lblBody2State;

    private JButton btnSave;
    private JButton btnReloadSkin;
    private JLabel lblStatus;

    public SkinAuraScr() {
        super("Cấu Hình Aura Skin & Body 2 Frame", true, true, true, true);
        setSize(1360, 860);
        setFrameIcon(new ImageIcon("icon.png"));
        initComponents();
        startAnimation();
        loadAuraPreviews();
        loadAllData(null);
    }

    @Override
    public void dispose() {
        if (animationTimer != null) {
            animationTimer.stop();
        }
        super.dispose();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel leftPanel = createLeftPanel();
        JPanel rightPanel = createRightPanel();

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
        splitPane.setDividerLocation(460);
        root.add(splitPane, BorderLayout.CENTER);

        // Status bar
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(new EmptyBorder(2, 4, 2, 4));
        lblStatus = new JLabel("Sẵn sàng");
        lblStatus.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        statusBar.add(lblStatus, BorderLayout.WEST);
        root.add(statusBar, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JPanel createLeftPanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setPreferredSize(new Dimension(460, 0));
        panel.setBorder(BorderFactory.createTitledBorder("Danh sách Skin (Cải Trang)"));

        JPanel filterPanel = new JPanel(new GridLayout(2, 1, 4, 4));
        cboFilterMode = new JComboBox<>(new String[]{
                "Đã cấu hình (Aura / Body 2 Frame)",
                "Có Aura (item_skin_aura)",
                "Có Body 2 Frame (array_body_2_frames)",
                "Tất cả Cải Trang"
        });
        cboFilterMode.addActionListener(e -> refreshLeftTable());

        txtSearchLeft = new JTextField();
        txtSearchLeft.setBorder(BorderFactory.createTitledBorder("Tìm nhanh (ID / Tên / Aura / Body ID):"));
        txtSearchLeft.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshLeftTable(); }
            public void removeUpdate(DocumentEvent e) { refreshLeftTable(); }
            public void changedUpdate(DocumentEvent e) { refreshLeftTable(); }
        });

        filterPanel.add(cboFilterMode);
        filterPanel.add(txtSearchLeft);
        panel.add(filterPanel, BorderLayout.NORTH);

        String[] cols = {"Icon", "Item ID", "Tên Cải Trang", "Aura", "Body 2 Frame"};
        skinListModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 0 ? ImageIcon.class : Object.class;
            }
        };

        tblSkins = new JTable(skinListModel);
        tblSkins.setRowHeight(44);
        tblSkins.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblSkins.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tblSkins.getColumnModel().getColumn(0).setPreferredWidth(50);
        tblSkins.getColumnModel().getColumn(0).setMaxWidth(58);
        tblSkins.getColumnModel().getColumn(1).setPreferredWidth(62);
        tblSkins.getColumnModel().getColumn(1).setMaxWidth(72);
        tblSkins.getColumnModel().getColumn(2).setPreferredWidth(160);
        tblSkins.getColumnModel().getColumn(3).setPreferredWidth(55);
        tblSkins.getColumnModel().getColumn(3).setMaxWidth(65);
        tblSkins.getColumnModel().getColumn(4).setPreferredWidth(110);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        tblSkins.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);
        tblSkins.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);

        tblSkins.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !isUpdatingUi) {
                int row = tblSkins.getSelectedRow();
                if (row >= 0 && row < filteredSkins.size()) {
                    selectSkin(filteredSkins.get(row));
                }
            }
        });

        panel.add(new JScrollPane(tblSkins), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(6, 0));
        lblListCount = new JLabel("Đang tải dữ liệu...");
        lblListCount.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        JButton btnRefreshAll = new JButton("Tải lại DB");
        btnRefreshAll.addActionListener(e -> loadAllData(selectedSkin != null ? selectedSkin.id : null));
        bottom.add(lblListCount, BorderLayout.CENTER);
        bottom.add(btnRefreshAll, BorderLayout.EAST);
        panel.add(bottom, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createRightPanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));

        // 1. TOP: Thông tin Skin đang chọn + nút Chọn Cải Trang & Chọn Aura
        JPanel topInfo = new JPanel(new BorderLayout(10, 6));
        topInfo.setBorder(BorderFactory.createTitledBorder("Cải Trang (Skin) đang chọn"));

        JPanel infoLeft = new JPanel(new BorderLayout(10, 0));
        lblSelectedIcon = new JLabel("Chưa chọn", SwingConstants.CENTER);
        lblSelectedIcon.setPreferredSize(new Dimension(74, 74));
        lblSelectedIcon.setBorder(BorderFactory.createLineBorder(Color.GRAY));

        JPanel textInfo = new JPanel(new GridLayout(2, 1, 2, 2));
        lblSelectedTitle = new JLabel("Chưa chọn cải trang — bấm 'Chọn Cải Trang' hoặc chọn từ danh sách bên trái");
        lblSelectedTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblSelectedParts = new JLabel("Head: - | Body: - | Leg: -");
        lblSelectedParts.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSelectedParts.setForeground(new Color(140, 190, 255));
        textInfo.add(lblSelectedTitle);
        textInfo.add(lblSelectedParts);

        infoLeft.add(lblSelectedIcon, BorderLayout.WEST);
        infoLeft.add(textInfo, BorderLayout.CENTER);

        JPanel topButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 16));
        btnSelectSkin = new JButton("Chọn Cải Trang (Skin)");
        btnSelectSkin.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnSelectSkin.setBackground(new Color(111, 66, 193));
        btnSelectSkin.setForeground(Color.WHITE);
        btnSelectSkin.setPreferredSize(new Dimension(180, 38));
        btnSelectSkin.addActionListener(e -> openSkinSelectorDialog());

        btnSelectAura = new JButton("Chọn Aura");
        btnSelectAura.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnSelectAura.setBackground(new Color(0, 123, 255));
        btnSelectAura.setForeground(Color.WHITE);
        btnSelectAura.setPreferredSize(new Dimension(150, 38));
        btnSelectAura.addActionListener(e -> openAuraSelector());

        topButtons.add(btnSelectSkin);
        topButtons.add(btnSelectAura);

        topInfo.add(infoLeft, BorderLayout.CENTER);
        topInfo.add(topButtons, BorderLayout.EAST);
        panel.add(topInfo, BorderLayout.NORTH);

        // 2. CENTER: Character Preview Canvas (giống Create Boss)
        JPanel previewWrapper = new JPanel(new BorderLayout());
        previewWrapper.setBorder(BorderFactory.createTitledBorder("Xem trước & Diễn hoạt nhân vật"));

        canvas = new SkinPreviewCanvas();
        previewWrapper.add(new JScrollPane(canvas), BorderLayout.CENTER);

        JPanel animControls = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        JButton btnPrev = new JButton("<");
        JButton btnPlayPause = new JButton("Run All");
        JButton btnStand = new JButton("Stand");
        JButton btnNext = new JButton(">");
        JSlider sliderSpeed = new JSlider(1, 60, 5);

        btnPrev.addActionListener(e -> {
            animMode = 2;
            currentFrame--;
            if (currentFrame < 0) currentFrame = CHAR_INFO.length - 1;
            btnPlayPause.setText("Run All");
            canvas.repaint();
        });
        btnNext.addActionListener(e -> {
            animMode = 2;
            currentFrame = (currentFrame + 1) % CHAR_INFO.length;
            btnPlayPause.setText("Run All");
            canvas.repaint();
        });
        btnPlayPause.addActionListener(e -> {
            if (animMode == 1) {
                animMode = 2;
                btnPlayPause.setText("Run All");
            } else {
                animMode = 1;
                btnPlayPause.setText("|| Pause");
            }
        });
        btnStand.addActionListener(e -> {
            animMode = 0;
            currentFrame = 0;
            btnPlayPause.setText("Run All");
            canvas.repaint();
        });
        sliderSpeed.addChangeListener(e -> {
            if (animationTimer != null) {
                animationTimer.setDelay(Math.max(16, 1000 / Math.max(1, sliderSpeed.getValue())));
            }
        });

        animControls.add(btnPrev);
        animControls.add(btnPlayPause);
        animControls.add(btnStand);
        animControls.add(btnNext);
        animControls.add(new JLabel("Tốc độ:"));
        animControls.add(sliderSpeed);
        previewWrapper.add(animControls, BorderLayout.SOUTH);

        panel.add(previewWrapper, BorderLayout.CENTER);

        // 3. SOUTH: Form cấu hình item_skin_aura & array_body_2_frames + nút Lưu
        JPanel configPanel = new JPanel(new BorderLayout(8, 8));
        configPanel.setBorder(BorderFactory.createTitledBorder("Cấu hình dữ liệu lưu vào Database"));

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setBorder(new EmptyBorder(6, 8, 6, 8));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // Row 0: Aura (item_skin_aura)
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        JLabel lblAura = new JLabel("Aura ID (item_skin_aura):");
        lblAura.setFont(new Font("Segoe UI", Font.BOLD, 13));
        formGrid.add(lblAura, gbc);

        JPanel auraInputRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        txtAuraId = new JTextField(10);
        txtAuraId.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtAuraId.setToolTipText("Để trống nếu không gắn aura");
        txtAuraId.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { onAuraTextChanged(); }
            public void removeUpdate(DocumentEvent e) { onAuraTextChanged(); }
            public void changedUpdate(DocumentEvent e) { onAuraTextChanged(); }
        });

        JButton btnPickAuraInline = new JButton("Chọn Aura...");
        btnPickAuraInline.addActionListener(e -> openAuraSelector());

        btnClearAura = new JButton("Bỏ Aura");
        btnClearAura.addActionListener(e -> setSelectedAura(null));

        lblAuraDbState = new JLabel("Chưa chọn skin");
        lblAuraDbState.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblAuraDbState.setForeground(Color.GRAY);

        auraInputRow.add(txtAuraId);
        auraInputRow.add(btnPickAuraInline);
        auraInputRow.add(btnClearAura);
        auraInputRow.add(lblAuraDbState);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        formGrid.add(auraInputRow, gbc);

        // Row 1: Body_2_frame (array_body_2_frames)
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        JLabel lblBody2 = new JLabel("Body_2_frame (array_body_2_frames):");
        lblBody2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        formGrid.add(lblBody2, gbc);

        JPanel body2InputPanel = new JPanel(new BorderLayout(8, 0));
        txtBody2Frame = new JTextField();
        txtBody2Frame.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtBody2Frame.setToolTipText("Danh sách Image ID lặp cho pose đứng, VD: [30000,40000] hoặc 30000,40000");
        txtBody2Frame.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { onBody2FrameTextChanged(); }
            public void removeUpdate(DocumentEvent e) { onBody2FrameTextChanged(); }
            public void changedUpdate(DocumentEvent e) { onBody2FrameTextChanged(); }
        });

        JPanel speedPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        lblTargetBodyId = new JLabel("Body ID: -");
        lblTargetBodyId.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTargetBodyId.setForeground(new Color(255, 193, 7));

        spnBody2Speed = new JSpinner(new SpinnerNumberModel(4, 1, 100, 1));
        spnBody2Speed.setPreferredSize(new Dimension(65, 26));
        spnBody2Speed.setToolTipText("Số tick mỗi frame (mặc định 4, nhỏ hơn = nhanh hơn)");

        speedPanel.add(lblTargetBodyId);
        speedPanel.add(new JLabel(" | Speed:"));
        speedPanel.add(spnBody2Speed);

        body2InputPanel.add(txtBody2Frame, BorderLayout.CENTER);
        body2InputPanel.add(speedPanel, BorderLayout.EAST);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        formGrid.add(body2InputPanel, gbc);

        // Row 2: Body_2_frame state / hint
        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.weightx = 1.0;
        lblBody2State = new JLabel("Nhập dạng [30000,40000] hoặc 30000,40000. Nếu skin có data trong array_body_2_frames sẽ tự load lên đây.");
        lblBody2State.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblBody2State.setForeground(Color.GRAY);
        formGrid.add(lblBody2State, gbc);

        configPanel.add(formGrid, BorderLayout.CENTER);

        // Action Buttons
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 8));
        btnReloadSkin = new JButton("Tải lại từ DB");
        btnReloadSkin.setPreferredSize(new Dimension(140, 38));
        btnReloadSkin.addActionListener(e -> {
            if (selectedSkin != null) {
                loadSelectedSkinConfigFromDb(selectedSkin);
            }
        });

        btnSave = new JButton("LƯU CẤU HÌNH VÀO DATABASE");
        btnSave.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnSave.setBackground(new Color(40, 167, 69));
        btnSave.setForeground(Color.WHITE);
        btnSave.setPreferredSize(new Dimension(300, 38));
        btnSave.addActionListener(e -> saveCurrentSkinConfig());

        actionPanel.add(btnReloadSkin);
        actionPanel.add(btnSave);
        configPanel.add(actionPanel, BorderLayout.SOUTH);

        panel.add(configPanel, BorderLayout.SOUTH);
        return panel;
    }

    private void startAnimation() {
        if (animationTimer != null) {
            animationTimer.stop();
        }
        animationTimer = new javax.swing.Timer(200, e -> {
            if (animMode != 2) {
                auraFrame++;
                body2Tick++;
            }
            if (animMode == 0) {
                currentFrame = (currentFrame + 1) % 2;
                if (canvas != null) canvas.repaint();
            } else if (animMode == 1) {
                currentFrame = (currentFrame + 1) % CHAR_INFO.length;
                if (canvas != null) canvas.repaint();
            }
        });
        animationTimer.start();
    }

    private void loadAllData(Integer reselectItemId) {
        setStatus("Đang tải danh sách cải trang, item_skin_aura và array_body_2_frames...", new Color(255, 193, 7));
        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() throws Exception {
                List<ShopManagerDAO.CaiTrangTemplate> skins = ShopManagerDAO.gI().getAllCaiTrang();
                Map<Integer, Integer> auras = SkinAuraDAO.gI().getAllItemSkinAuras();
                Map<Integer, SkinAuraDAO.Body2FrameRecord> b2 = SkinAuraDAO.gI().getAllBody2Frames();
                return new Object[]{skins, auras, b2};
            }

            @Override
            @SuppressWarnings("unchecked")
            protected void done() {
                try {
                    Object[] data = get();
                    allSkins.clear();
                    allSkins.addAll((List<ShopManagerDAO.CaiTrangTemplate>) data[0]);
                    skinAuraMap.clear();
                    skinAuraMap.putAll((Map<Integer, Integer>) data[1]);
                    body2FrameMap.clear();
                    body2FrameMap.putAll((Map<Integer, SkinAuraDAO.Body2FrameRecord>) data[2]);

                    refreshLeftTable();
                    setStatus(String.format("Đã tải %d cải trang | %d cấu hình aura | %d cấu hình body_2_frame",
                            allSkins.size(), skinAuraMap.size(), body2FrameMap.size()), new Color(40, 167, 69));

                    if (reselectItemId != null) {
                        for (ShopManagerDAO.CaiTrangTemplate s : allSkins) {
                            if (s.id == reselectItemId) {
                                selectSkin(s);
                                highlightSkinInLeftTable(s.id);
                                break;
                            }
                        }
                    }
                } catch (Exception e) {
                    setStatus("Lỗi tải dữ liệu DB: " + e.getMessage(), Color.RED);
                }
            }
        }.execute();
    }

    private void refreshLeftTable() {
        boolean prev = isUpdatingUi;
        isUpdatingUi = true;
        try {
            String kw = txtSearchLeft.getText().trim().toLowerCase();
            int mode = cboFilterMode.getSelectedIndex();

            filteredSkins.clear();
            skinListModel.setRowCount(0);

            for (ShopManagerDAO.CaiTrangTemplate ct : allSkins) {
                Integer aura = skinAuraMap.get(ct.id);
                SkinAuraDAO.Body2FrameRecord b2 = ct.body >= 0 ? body2FrameMap.get(ct.body) : null;

                if (mode == 0 && aura == null && b2 == null) continue;
                if (mode == 1 && aura == null) continue;
                if (mode == 2 && b2 == null) continue;

                boolean match = kw.isEmpty()
                        || String.valueOf(ct.id).contains(kw)
                        || (ct.name != null && ct.name.toLowerCase().contains(kw))
                        || String.valueOf(ct.body).contains(kw)
                        || (aura != null && String.valueOf(aura).contains(kw))
                        || (b2 != null && b2.img != null && b2.img.toLowerCase().contains(kw));
                if (!match) continue;

                filteredSkins.add(ct);
                ImageIcon icon = ct.iconId > 0 ? getSmallIcon(ct.iconId, 38) : null;
                skinListModel.addRow(new Object[]{
                        icon,
                        ct.id,
                        ct.name,
                        aura != null ? aura : "-",
                        b2 != null ? b2.img : "-"
                });
            }

            lblListCount.setText("Hiển thị: " + filteredSkins.size() + " / " + allSkins.size() + " cải trang");
            if (selectedSkin != null) {
                highlightSkinInLeftTable(selectedSkin.id);
            }
        } finally {
            isUpdatingUi = prev;
        }
    }

    private void highlightSkinInLeftTable(int itemId) {
        boolean prev = isUpdatingUi;
        isUpdatingUi = true;
        try {
            for (int i = 0; i < filteredSkins.size(); i++) {
                if (filteredSkins.get(i).id == itemId) {
                    tblSkins.setRowSelectionInterval(i, i);
                    tblSkins.scrollRectToVisible(tblSkins.getCellRect(i, 0, true));
                    return;
                }
            }
            tblSkins.clearSelection();
        } finally {
            isUpdatingUi = prev;
        }
    }

    private void selectSkin(ShopManagerDAO.CaiTrangTemplate skin) {
        if (skin == null) return;
        this.selectedSkin = skin;

        ImageIcon icon = skin.iconId > 0 ? getSmallIcon(skin.iconId, 64) : null;
        lblSelectedIcon.setIcon(icon);
        lblSelectedIcon.setText(icon == null ? ("ID " + skin.iconId) : "");
        lblSelectedTitle.setText(String.format("[%d] %s", skin.id, skin.name != null ? skin.name : ""));
        lblSelectedParts.setText(String.format("Head: %d  |  Body: %d  |  Leg: %d  |  Icon: %d",
                skin.head, skin.body, skin.leg, skin.iconId));
        lblTargetBodyId.setText("Body ID: " + skin.body);

        // Load part frames cho preview
        loadPartPositions(skin.head, skin.body, skin.leg);

        // Load dữ liệu mới nhất từ 2 bảng trong DB cho skin này
        loadSelectedSkinConfigFromDb(skin);
    }

    private void loadSelectedSkinConfigFromDb(ShopManagerDAO.CaiTrangTemplate skin) {
        if (skin == null) return;
        final int targetItemId = skin.id;
        final int targetBodyId = skin.body;
        setStatus("Đang tải cấu hình cho skin [" + targetItemId + "]...", new Color(255, 193, 7));

        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() throws Exception {
                Integer aura = SkinAuraDAO.gI().getAuraByItemId(targetItemId);
                SkinAuraDAO.Body2FrameRecord b2 = targetBodyId >= 0
                        ? SkinAuraDAO.gI().getBody2FrameByBodyId(targetBodyId)
                        : null;
                return new Object[]{aura, b2};
            }

            @Override
            protected void done() {
                if (selectedSkin == null || selectedSkin.id != targetItemId) {
                    return;
                }
                try {
                    Object[] res = get();
                    dbAuraId = (Integer) res[0];
                    dbBody2Frame = (SkinAuraDAO.Body2FrameRecord) res[1];

                    // Đồng bộ lại cache
                    if (dbAuraId != null) {
                        skinAuraMap.put(targetItemId, dbAuraId);
                    } else {
                        skinAuraMap.remove(targetItemId);
                    }
                    if (targetBodyId >= 0) {
                        if (dbBody2Frame != null) {
                            body2FrameMap.put(targetBodyId, dbBody2Frame);
                        } else {
                            body2FrameMap.remove(targetBodyId);
                        }
                    }

                    applyLoadedDbStateToForm();
                    setStatus("Đã tải cấu hình skin [" + targetItemId + "] " + skin.name, new Color(40, 167, 69));
                } catch (Exception e) {
                    setStatus("Lỗi tải cấu hình skin: " + e.getMessage(), Color.RED);
                }
            }
        }.execute();
    }

    private void applyLoadedDbStateToForm() {
        isUpdatingUi = true;
        try {
            selectedAuraId = dbAuraId;
            txtAuraId.setText(selectedAuraId != null ? String.valueOf(selectedAuraId) : "");
            updateAuraButtonText();
            updateAuraDbStateLabel();

            if (dbBody2Frame != null) {
                txtBody2Frame.setText(dbBody2Frame.img != null ? dbBody2Frame.img : "");
                spnBody2Speed.setValue(Math.max(1, dbBody2Frame.speed));
            } else {
                txtBody2Frame.setText("");
                spnBody2Speed.setValue(4);
            }
        } finally {
            isUpdatingUi = false;
        }
        parseAndUpdateBody2Preview();
        updateAuraCanvasSize();
        canvas.repaint();
    }

    private void updateAuraDbStateLabel() {
        if (selectedSkin == null) {
            lblAuraDbState.setText("Chưa chọn skin");
            lblAuraDbState.setForeground(Color.GRAY);
        } else if (dbAuraId != null) {
            lblAuraDbState.setText("(DB hiện tại: Aura " + dbAuraId + " → sẽ cập nhật)");
            lblAuraDbState.setForeground(new Color(40, 167, 69));
        } else {
            lblAuraDbState.setText("(Chưa có trong item_skin_aura → sẽ thêm mới nếu chọn)");
            lblAuraDbState.setForeground(new Color(23, 162, 184));
        }
    }

    private void onAuraTextChanged() {
        if (isUpdatingUi) return;
        String text = txtAuraId.getText().trim();
        if (text.isEmpty()) {
            selectedAuraId = null;
        } else {
            try {
                int val = Integer.parseInt(text);
                selectedAuraId = val >= 0 ? val : null;
            } catch (NumberFormatException e) {
                selectedAuraId = null;
            }
        }
        auraFrame = 0;
        updateAuraButtonText();
        updateAuraCanvasSize();
        canvas.repaint();
    }

    private void setSelectedAura(Integer id) {
        selectedAuraId = (id == null || id < 0) ? null : id;
        auraFrame = 0;
        isUpdatingUi = true;
        try {
            txtAuraId.setText(selectedAuraId == null ? "" : String.valueOf(selectedAuraId));
        } finally {
            isUpdatingUi = false;
        }
        updateAuraButtonText();
        updateAuraCanvasSize();
        canvas.repaint();
    }

    private void updateAuraButtonText() {
        btnSelectAura.setText(selectedAuraId == null ? "Chọn Aura" : "Aura: " + selectedAuraId);
    }

    private void onBody2FrameTextChanged() {
        if (isUpdatingUi) return;
        parseAndUpdateBody2Preview();
        canvas.repaint();
    }

    private void parseAndUpdateBody2Preview() {
        String raw = txtBody2Frame.getText().trim();
        if (raw.isEmpty()) {
            previewBody2Imgs = Collections.emptyList();
            if (selectedSkin == null) {
                lblBody2State.setText("Nhập dạng [30000,40000] hoặc 30000,40000.");
                lblBody2State.setForeground(Color.GRAY);
            } else if (selectedSkin.body < 0) {
                lblBody2State.setText("Skin này có Body ID = " + selectedSkin.body + " (không có part body để cấu hình Body_2_frame).");
                lblBody2State.setForeground(new Color(255, 140, 0));
            } else if (dbBody2Frame != null) {
                lblBody2State.setText("(DB đang có id=" + dbBody2Frame.id + ", img=" + dbBody2Frame.img + " — để trống khi lưu sẽ hỏi xóa)");
                lblBody2State.setForeground(new Color(255, 140, 0));
            } else {
                lblBody2State.setText("(Chưa có trong array_body_2_frames cho Body ID " + selectedSkin.body + ")");
                lblBody2State.setForeground(Color.GRAY);
            }
            return;
        }

        try {
            List<Integer> parsed = SkinAuraDAO.parseBody2FrameImgs(raw);
            previewBody2Imgs = parsed;
            String normalized = SkinAuraDAO.formatBody2FrameImgs(parsed);
            if (selectedSkin != null && selectedSkin.body < 0) {
                lblBody2State.setText("Lỗi: Skin không có Body ID hợp lệ (" + selectedSkin.body + ").");
                lblBody2State.setForeground(Color.RED);
            } else if (dbBody2Frame != null) {
                lblBody2State.setText("Hợp lệ (" + parsed.size() + " frames: " + normalized + ") — DB đang có id=" + dbBody2Frame.id + " → sẽ cập nhật");
                lblBody2State.setForeground(new Color(40, 167, 69));
            } else {
                lblBody2State.setText("Hợp lệ (" + parsed.size() + " frames: " + normalized + ") — chưa có trong DB → sẽ thêm mới");
                lblBody2State.setForeground(new Color(23, 162, 184));
            }
        } catch (IllegalArgumentException ex) {
            previewBody2Imgs = Collections.emptyList();
            lblBody2State.setText("Lỗi định dạng: " + ex.getMessage());
            lblBody2State.setForeground(Color.RED);
        }
    }

    private void saveCurrentSkinConfig() {
        if (selectedSkin == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một Cải Trang (Skin) trước khi lưu!",
                    "Chưa chọn Skin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Validate Aura ID
        String rawAura = txtAuraId.getText().trim();
        Integer auraToSave = null;
        if (!rawAura.isEmpty()) {
            try {
                int parsedAura = Integer.parseInt(rawAura);
                if (parsedAura < 0) {
                    JOptionPane.showMessageDialog(this, "Aura ID phải là số nguyên >= 0 (hoặc để trống nếu không dùng aura)!",
                            "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                auraToSave = parsedAura;
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Aura ID phải là số nguyên hợp lệ!",
                        "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        // Validate Body_2_frame
        String rawBody2 = txtBody2Frame.getText().trim();
        String normalizedBody2 = "";
        if (!rawBody2.isEmpty()) {
            if (selectedSkin.body < 0) {
                JOptionPane.showMessageDialog(this,
                        "Skin [" + selectedSkin.id + "] không có Body ID hợp lệ (body = " + selectedSkin.body + "), không thể lưu array_body_2_frames!",
                        "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                List<Integer> imgs = SkinAuraDAO.parseBody2FrameImgs(rawBody2);
                if (imgs.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Body_2_frame không có Image ID nào hợp lệ!",
                            "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                normalizedBody2 = SkinAuraDAO.formatBody2FrameImgs(imgs);
            } catch (IllegalArgumentException e) {
                JOptionPane.showMessageDialog(this, e.getMessage(),
                        "Body_2_frame không hợp lệ", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        int speed = ((Number) spnBody2Speed.getValue()).intValue();

        // Kiểm tra trường hợp người dùng xóa trắng dữ liệu đang tồn tại trong DB
        boolean deleteAura = false;
        if (auraToSave == null && dbAuraId != null) {
            int opt = JOptionPane.showConfirmDialog(this,
                    "Skin [" + selectedSkin.id + "] hiện đang có Aura " + dbAuraId + " trong item_skin_aura.\n"
                            + "Bạn đang để trống Aura ID. Bạn có muốn XÓA bản ghi này khỏi item_skin_aura không?",
                    "Xác nhận xóa Aura", JOptionPane.YES_NO_CANCEL_OPTION);
            if (opt == JOptionPane.CANCEL_OPTION || opt == JOptionPane.CLOSED_OPTION) {
                return;
            }
            deleteAura = (opt == JOptionPane.YES_OPTION);
        }

        boolean deleteBody2 = false;
        if (normalizedBody2.isEmpty() && dbBody2Frame != null) {
            int opt = JOptionPane.showConfirmDialog(this,
                    "Body ID " + selectedSkin.body + " hiện đang có dữ liệu " + dbBody2Frame.img + " trong array_body_2_frames.\n"
                            + "Bạn đang để trống Body_2_frame. Bạn có muốn XÓA bản ghi này khỏi array_body_2_frames không?",
                    "Xác nhận xóa Body_2_frame", JOptionPane.YES_NO_CANCEL_OPTION);
            if (opt == JOptionPane.CANCEL_OPTION || opt == JOptionPane.CLOSED_OPTION) {
                return;
            }
            deleteBody2 = (opt == JOptionPane.YES_OPTION);
        }

        boolean willTouchAura = (auraToSave != null) || deleteAura;
        boolean willTouchBody2 = !normalizedBody2.isEmpty() || deleteBody2;
        if (!willTouchAura && !willTouchBody2) {
            JOptionPane.showMessageDialog(this,
                    "Không có dữ liệu Aura hoặc Body_2_frame nào để lưu!",
                    "Không có thay đổi", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        final int itemId = selectedSkin.id;
        final int bodyId = selectedSkin.body;
        final Integer finalAura = auraToSave;
        final boolean finalDeleteAura = deleteAura;
        final String finalBody2 = normalizedBody2;
        final boolean finalDeleteBody2 = deleteBody2;

        btnSave.setEnabled(false);
        setStatus("Đang lưu cấu hình vào Database...", new Color(255, 193, 7));

        new SwingWorker<SkinAuraDAO.SaveResult, Void>() {
            @Override
            protected SkinAuraDAO.SaveResult doInBackground() throws Exception {
                return SkinAuraDAO.gI().saveConfig(
                        itemId, finalAura, finalDeleteAura,
                        bodyId, finalBody2, speed, finalDeleteBody2
                );
            }

            @Override
            protected void done() {
                btnSave.setEnabled(true);
                try {
                    SkinAuraDAO.SaveResult result = get();
                    setStatus("Lưu thành công: " + result.auraAction + " | " + result.body2FrameAction,
                            new Color(40, 167, 69));
                    JOptionPane.showMessageDialog(SkinAuraScr.this,
                            "Lưu thành công cho Skin [" + itemId + "] " + selectedSkin.name + "!\n\n"
                                    + "- " + result.auraAction + "\n"
                                    + "- " + result.body2FrameAction,
                            "Lưu thành công", JOptionPane.INFORMATION_MESSAGE);
                    loadAllData(itemId);
                } catch (Exception e) {
                    setStatus("Lỗi khi lưu: " + e.getMessage(), Color.RED);
                    JOptionPane.showMessageDialog(SkinAuraScr.this,
                            "Lỗi khi lưu vào Database:\n" + e.getMessage(),
                            "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // === Aura Previews & Selector ===

    private void loadAuraPreviews() {
        auraLoading = true;
        new SwingWorker<Map<Integer, AuraPreview>, Void>() {
            @Override
            protected Map<Integer, AuraPreview> doInBackground() {
                Map<Integer, AuraPreview> result = new TreeMap<>();
                File dir = new File(getAuraPath());

                // 1. Quét tự động các file aura_<id>_<layer>_<nFrame>.png (quy ước của SERVER_NRO)
                if (dir.isDirectory()) {
                    File[] files = dir.listFiles();
                    if (files != null) {
                        for (File file : files) {
                            if (!file.isFile()) continue;
                            Matcher m = AUTO_AURA_PATTERN.matcher(file.getName());
                            if (!m.matches()) continue;
                            try {
                                int id = Integer.parseInt(m.group(1));
                                int layer = Integer.parseInt(m.group(2));
                                int frames = Math.max(1, Integer.parseInt(m.group(3)));
                                BufferedImage img = ImageIO.read(file);
                                if (img == null || img.getHeight() < frames) continue;
                                AuraPreview preview = result.computeIfAbsent(id, k -> new AuraPreview());
                                preview.layers[layer] = img;
                                preview.frames[layer] = frames;
                            } catch (Exception ignored) {
                            }
                        }
                    }
                }

                // 2. Quét thêm từ bảng img_by_name (file dạng aura_<id>_<layer>.png)
                try {
                    Connection con = ShopManagerDAO.gI().getConnection();
                    try (PreparedStatement ps = con.prepareStatement(
                            "SELECT name, n_frame FROM img_by_name WHERE name LIKE 'aura_%'");
                         ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            String name = rs.getString("name");
                            if (name == null || !name.matches("aura_[0-9]+_[01]")) continue;
                            String[] parts = name.split("_");
                            int id = Integer.parseInt(parts[1]);
                            int layer = Integer.parseInt(parts[2]);
                            AuraPreview existing = result.get(id);
                            if (existing != null && existing.layers[layer] != null) continue;
                            File file = new File(dir, name + ".png");
                            if (!file.isFile()) continue;
                            BufferedImage img = ImageIO.read(file);
                            int frames = Math.max(1, rs.getInt("n_frame"));
                            if (img == null || img.getHeight() < frames) continue;
                            AuraPreview preview = result.computeIfAbsent(id, k -> new AuraPreview());
                            preview.layers[layer] = img;
                            preview.frames[layer] = frames;
                        }
                    }
                } catch (Exception e) {
                    if (result.isEmpty()) {
                        auraLoadError = "Không tải được aura: " + e.getMessage();
                    }
                }
                return result;
            }

            @Override
            protected void done() {
                try {
                    auraPreviews.clear();
                    auraPreviews.putAll(get());
                    if (!auraPreviews.isEmpty()) {
                        auraLoadError = null;
                    }
                } catch (Exception e) {
                    auraLoadError = "Không tải được aura: " + e.getMessage();
                }
                auraLoading = false;
                updateAuraCanvasSize();
                if (canvas != null) canvas.repaint();
            }
        }.execute();
    }

    private void updateAuraCanvasSize() {
        if (canvas == null) return;
        int w = 420, h = 320;
        AuraPreview aura = selectedAuraId == null ? null : auraPreviews.get(selectedAuraId);
        if (aura != null) {
            for (int i = 0; i < aura.layers.length; i++) {
                if (aura.layers[i] == null || aura.frames[i] <= 0) continue;
                w = Math.max(w, aura.layers[i].getWidth() + 60);
                h = Math.max(h, aura.layers[i].getHeight() / aura.frames[i] + 90);
            }
        }
        canvas.setPreferredSize(new Dimension(w, h));
        canvas.revalidate();
    }

    private void openAuraSelector() {
        if (auraLoading) {
            JOptionPane.showMessageDialog(this, "Đang tải danh sách aura, vui lòng thử lại sau giây lát...");
            return;
        }
        if (auraLoadError != null && auraPreviews.isEmpty()) {
            JOptionPane.showMessageDialog(this, auraLoadError);
            loadAuraPreviews();
            return;
        }

        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Chọn Aura cho Skin (" + auraPreviews.size() + " aura)", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(6, 6));

        JTextField txtFilterAura = new JTextField();
        txtFilterAura.setBorder(BorderFactory.createTitledBorder("Lọc theo Aura ID:"));
        dialog.add(txtFilterAura, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(0, 5, 6, 6));
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(new EmptyBorder(6, 6, 6, 6));
        wrapper.add(grid, BorderLayout.NORTH);

        Runnable rebuildGrid = () -> {
            String kw = txtFilterAura.getText().trim();
            grid.removeAll();

            if (kw.isEmpty()) {
                JButton none = new JButton("Không có (null)");
                none.setPreferredSize(new Dimension(110, 115));
                if (selectedAuraId == null) {
                    none.setBorder(BorderFactory.createLineBorder(new Color(30, 144, 255), 3));
                }
                none.addActionListener(e -> {
                    setSelectedAura(null);
                    dialog.dispose();
                });
                grid.add(none);
            }

            for (Map.Entry<Integer, AuraPreview> entry : auraPreviews.entrySet()) {
                int id = entry.getKey();
                if (!kw.isEmpty() && !String.valueOf(id).contains(kw)) continue;
                JButton item = new JButton("Aura " + id, entry.getValue().icon());
                item.setVerticalTextPosition(SwingConstants.BOTTOM);
                item.setHorizontalTextPosition(SwingConstants.CENTER);
                item.setPreferredSize(new Dimension(110, 115));
                if (selectedAuraId != null && selectedAuraId == id) {
                    item.setBorder(BorderFactory.createLineBorder(new Color(30, 144, 255), 3));
                }
                item.addActionListener(e -> {
                    setSelectedAura(id);
                    dialog.dispose();
                });
                grid.add(item);
            }
            grid.revalidate();
            grid.repaint();
        };

        txtFilterAura.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { rebuildGrid.run(); }
            public void removeUpdate(DocumentEvent e) { rebuildGrid.run(); }
            public void changedUpdate(DocumentEvent e) { rebuildGrid.run(); }
        });

        rebuildGrid.run();

        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        dialog.add(scroll, BorderLayout.CENTER);
        dialog.add(new JLabel(auraPreviews.isEmpty()
                ? "Không tìm thấy ảnh aura trong " + getAuraPath()
                : "Chọn aura để xem trước; bấm 'LƯU CẤU HÌNH VÀO DATABASE' để lưu."), BorderLayout.SOUTH);
        dialog.setSize(700, 580);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // === Skin Selector Dialog (giống Create Boss) ===

    private void openSkinSelectorDialog() {
        SkinSelectorDialog dialog = new SkinSelectorDialog();
        dialog.setVisible(true);
        ShopManagerDAO.CaiTrangTemplate chosen = dialog.getSelectedSkin();
        if (chosen != null) {
            selectSkin(chosen);
            highlightSkinInLeftTable(chosen.id);
        }
    }

    private class SkinSelectorDialog extends JDialog {
        private ShopManagerDAO.CaiTrangTemplate chosenSkin = null;
        private final List<ShopManagerDAO.CaiTrangTemplate> currentFiltered = new ArrayList<>();
        private final DefaultTableModel model;
        private final JTable table;
        private final JTextField txtSearch;
        private final JLabel lblCount;

        SkinSelectorDialog() {
            super(SwingUtilities.getWindowAncestor(SkinAuraScr.this),
                    "Chọn Cải Trang (Skin từ item_template type = 5)", Dialog.ModalityType.APPLICATION_MODAL);
            setSize(820, 600);
            setLocationRelativeTo(SkinAuraScr.this);
            setLayout(new BorderLayout(5, 5));

            JPanel topPnl = new JPanel(new BorderLayout(5, 5));
            topPnl.setBorder(new EmptyBorder(6, 8, 4, 8));
            txtSearch = new JTextField();
            txtSearch.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            txtSearch.setBorder(BorderFactory.createTitledBorder("Tìm kiếm Skin (Tên, ID Cải Trang, Head, Body, Leg, Aura):"));
            topPnl.add(txtSearch, BorderLayout.CENTER);
            add(topPnl, BorderLayout.NORTH);

            String[] columns = {"Icon", "ID Item", "Tên Cải Trang", "Head", "Body", "Leg", "Aura DB", "Body 2 Frame"};
            model = new DefaultTableModel(columns, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }

                @Override
                public Class<?> getColumnClass(int columnIndex) {
                    return columnIndex == 0 ? ImageIcon.class : Object.class;
                }
            };

            table = new JTable(model);
            table.setRowHeight(46);
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.setFont(new Font("Segoe UI", Font.PLAIN, 12));

            table.getColumnModel().getColumn(0).setPreferredWidth(55);
            table.getColumnModel().getColumn(0).setMaxWidth(64);
            table.getColumnModel().getColumn(1).setPreferredWidth(65);
            table.getColumnModel().getColumn(1).setMaxWidth(75);
            table.getColumnModel().getColumn(2).setPreferredWidth(220);
            table.getColumnModel().getColumn(3).setPreferredWidth(55);
            table.getColumnModel().getColumn(4).setPreferredWidth(55);
            table.getColumnModel().getColumn(5).setPreferredWidth(55);
            table.getColumnModel().getColumn(6).setPreferredWidth(60);
            table.getColumnModel().getColumn(7).setPreferredWidth(120);

            DefaultTableCellRenderer center = new DefaultTableCellRenderer();
            center.setHorizontalAlignment(SwingConstants.CENTER);
            for (int col : new int[]{1, 3, 4, 5, 6}) {
                table.getColumnModel().getColumn(col).setCellRenderer(center);
            }

            add(new JScrollPane(table), BorderLayout.CENTER);

            JPanel btmPnl = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
            lblCount = new JLabel("Tổng số: " + allSkins.size() + " cải trang");
            lblCount.setFont(new Font("Segoe UI", Font.ITALIC, 12));
            btmPnl.add(lblCount);

            JButton btnSelect = new JButton("Chọn Cải Trang Này");
            btnSelect.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnSelect.setBackground(new Color(40, 167, 69));
            btnSelect.setForeground(Color.WHITE);
            btnSelect.addActionListener(e -> applySelection());

            JButton btnCancel = new JButton("Đóng");
            btnCancel.addActionListener(e -> dispose());

            btmPnl.add(btnSelect);
            btmPnl.add(btnCancel);
            add(btmPnl, BorderLayout.SOUTH);

            table.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2) {
                        applySelection();
                    }
                }
            });

            txtSearch.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { filterTable(); }
                public void removeUpdate(DocumentEvent e) { filterTable(); }
                public void changedUpdate(DocumentEvent e) { filterTable(); }
            });

            if (allSkins.isEmpty()) {
                lblCount.setText("Đang tải danh sách cải trang từ DB...");
                new SwingWorker<Object[], Void>() {
                    @Override
                    protected Object[] doInBackground() throws Exception {
                        List<ShopManagerDAO.CaiTrangTemplate> skins = ShopManagerDAO.gI().getAllCaiTrang();
                        Map<Integer, Integer> auras = SkinAuraDAO.gI().getAllItemSkinAuras();
                        Map<Integer, SkinAuraDAO.Body2FrameRecord> b2 = SkinAuraDAO.gI().getAllBody2Frames();
                        return new Object[]{skins, auras, b2};
                    }

                    @Override
                    @SuppressWarnings("unchecked")
                    protected void done() {
                        try {
                            Object[] data = get();
                            allSkins.clear();
                            allSkins.addAll((List<ShopManagerDAO.CaiTrangTemplate>) data[0]);
                            skinAuraMap.clear();
                            skinAuraMap.putAll((Map<Integer, Integer>) data[1]);
                            body2FrameMap.clear();
                            body2FrameMap.putAll((Map<Integer, SkinAuraDAO.Body2FrameRecord>) data[2]);
                            refreshLeftTable();
                            filterTable();
                        } catch (Exception e) {
                            lblCount.setText("Lỗi tải cải trang: " + e.getMessage());
                        }
                    }
                }.execute();
            } else {
                filterTable();
            }
        }

        private void filterTable() {
            String kw = txtSearch.getText().trim().toLowerCase();
            model.setRowCount(0);
            currentFiltered.clear();
            for (ShopManagerDAO.CaiTrangTemplate ct : allSkins) {
                Integer aura = skinAuraMap.get(ct.id);
                SkinAuraDAO.Body2FrameRecord b2 = ct.body >= 0 ? body2FrameMap.get(ct.body) : null;
                boolean match = kw.isEmpty()
                        || String.valueOf(ct.id).contains(kw)
                        || (ct.name != null && ct.name.toLowerCase().contains(kw))
                        || String.valueOf(ct.head).contains(kw)
                        || String.valueOf(ct.body).contains(kw)
                        || String.valueOf(ct.leg).contains(kw)
                        || (aura != null && String.valueOf(aura).contains(kw))
                        || (b2 != null && b2.img != null && b2.img.toLowerCase().contains(kw));
                if (match) {
                    currentFiltered.add(ct);
                    ImageIcon icon = ct.iconId > 0 ? getSmallIcon(ct.iconId, 40) : null;
                    model.addRow(new Object[]{
                            icon,
                            ct.id,
                            ct.name,
                            ct.head,
                            ct.body,
                            ct.leg,
                            aura != null ? aura : "-",
                            b2 != null ? b2.img : "-"
                    });
                }
            }
            lblCount.setText("Hiển thị: " + currentFiltered.size() + " / " + allSkins.size() + " cải trang");
        }

        private void applySelection() {
            int row = table.getSelectedRow();
            if (row >= 0 && row < currentFiltered.size()) {
                chosenSkin = currentFiltered.get(row);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn một cải trang trong bảng!");
            }
        }

        ShopManagerDAO.CaiTrangTemplate getSelectedSkin() {
            return chosenSkin;
        }
    }

    // === Part & Icon loading ===

    private void loadPartPositions(int headId, int bodyId, int legId) {
        headFrames.clear();
        bodyFrames.clear();
        legFrames.clear();
        if (headId >= 0) loadFrames(headId, "head");
        if (bodyId >= 0) loadFrames(bodyId, "body");
        if (legId >= 0) loadFrames(legId, "leg");
        if (canvas != null) canvas.repaint();
    }

    private void loadFrames(int partId, String type) {
        final int targetPartId = partId;
        new SwingWorker<List<PartFrame>, Void>() {
            @Override
            protected List<PartFrame> doInBackground() {
                List<PartFrame> list = new ArrayList<>();
                try {
                    ShopManagerDAO.PartData pd = ShopManagerDAO.gI().getPartData(targetPartId);
                    if (pd != null && pd.data != null) {
                        JSONParser parser = new JSONParser();
                        Object obj = parser.parse(pd.data);
                        if (obj instanceof JSONArray) {
                            JSONArray arr = (JSONArray) obj;
                            for (Object item : arr) {
                                if (item instanceof JSONArray) {
                                    JSONArray frame = (JSONArray) item;
                                    if (frame.size() >= 3) {
                                        list.add(new PartFrame(
                                                ((Number) frame.get(0)).intValue(),
                                                ((Number) frame.get(1)).intValue(),
                                                ((Number) frame.get(2)).intValue()));
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                return list;
            }

            @Override
            protected void done() {
                if (selectedSkin == null) return;
                try {
                    List<PartFrame> res = get();
                    if ("head".equals(type) && selectedSkin.head == targetPartId) {
                        headFrames.clear();
                        headFrames.addAll(res);
                    } else if ("body".equals(type) && selectedSkin.body == targetPartId) {
                        bodyFrames.clear();
                        bodyFrames.addAll(res);
                    } else if ("leg".equals(type) && selectedSkin.leg == targetPartId) {
                        legFrames.clear();
                        legFrames.addAll(res);
                    }
                    if (canvas != null) canvas.repaint();
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    private BufferedImage loadIcon(int id) {
        if (iconCache.containsKey(id)) {
            return iconCache.get(id);
        }
        try {
            File f = new File(getIconPath(), id + ".png");
            if (f.isFile()) {
                BufferedImage img = ImageIO.read(f);
                iconCache.put(id, img);
                return img;
            }
        } catch (Exception ignored) {
        }
        iconCache.put(id, null);
        return null;
    }

    private ImageIcon getSmallIcon(int id, int maxDim) {
        int key = id * 1000 + maxDim;
        if (smallIconCache.containsKey(key)) {
            return smallIconCache.get(key);
        }
        BufferedImage img = loadIcon(id);
        if (img != null) {
            int w = img.getWidth();
            int h = img.getHeight();
            if (w > h) {
                h = (h * maxDim) / Math.max(w, 1);
                w = maxDim;
            } else {
                w = (w * maxDim) / Math.max(h, 1);
                h = maxDim;
            }
            if (w <= 0) w = 1;
            if (h <= 0) h = 1;
            ImageIcon ic = new ImageIcon(img.getScaledInstance(w, h, Image.SCALE_SMOOTH));
            smallIconCache.put(key, ic);
            return ic;
        }
        smallIconCache.put(key, null);
        return null;
    }

    private void setStatus(String msg, Color color) {
        if (lblStatus != null) {
            lblStatus.setText(msg);
            lblStatus.setForeground(color);
        }
    }

    // === Character Preview Canvas ===

    private class SkinPreviewCanvas extends JPanel {
        SkinPreviewCanvas() {
            setPreferredSize(new Dimension(420, 320));
            setBackground(new Color(30, 30, 40));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            int cx = getWidth() / 2;
            int cy = getHeight() / 2 + 55;

            g2d.setColor(Color.WHITE);
            if (selectedSkin == null) {
                g2d.drawString("Chưa chọn Cải Trang (Skin)", 12, 22);
                return;
            }

            g2d.drawString(String.format("Skin [%d] %s | Head [%d] | Body [%d] | Leg [%d]",
                    selectedSkin.id,
                    selectedSkin.name != null ? selectedSkin.name : "",
                    selectedSkin.head, selectedSkin.body, selectedSkin.leg), 12, 20);

            AuraPreview aura = selectedAuraId == null ? null : auraPreviews.get(selectedAuraId);
            if (selectedAuraId != null) {
                if (aura != null) {
                    for (int i = 0; i < aura.layers.length; i++) {
                        if (aura.layers[i] != null && aura.frames[i] > 0) {
                            cy = Math.max(cy, aura.layers[i].getHeight() / aura.frames[i] + 45);
                        }
                    }
                    g2d.drawString("Aura: " + selectedAuraId, 12, 38);
                } else {
                    g2d.setColor(new Color(255, 193, 7));
                    g2d.drawString("Aura " + selectedAuraId + ": chưa có ảnh preview trong " + getAuraPath(), 12, 38);
                    g2d.setColor(Color.WHITE);
                }
            }

            if (!previewBody2Imgs.isEmpty()) {
                g2d.setColor(new Color(144, 238, 144));
                g2d.drawString("Body_2_frame: " + SkinAuraDAO.formatBody2FrameImgs(previewBody2Imgs)
                        + " (speed=" + spnBody2Speed.getValue() + ")", 12, 56);
                g2d.setColor(Color.WHITE);
            }

            // 1. Aura layer 0 (sau nhân vật)
            if (aura != null) {
                aura.drawLayer(g2d, 0, auraFrame, cx, cy, 1.0);
            }

            // 2. Nhân vật: Head -> Leg -> Body (Body vẽ sau cùng để đè lên Head và Leg giống client)
            drawPart(g2d, "head", cx, cy);
            drawPart(g2d, "leg", cx, cy);
            drawPart(g2d, "body", cx, cy);

            // 3. Aura layer 1 (trước nhân vật)
            if (aura != null) {
                aura.drawLayer(g2d, 1, auraFrame, cx, cy, 1.0);
            }
        }

        private void drawPart(Graphics2D g2d, String type, int cx, int cy) {
            List<PartFrame> frms = "head".equals(type) ? headFrames : ("body".equals(type) ? bodyFrames : legFrames);
            int idx = "head".equals(type) ? 0 : ("body".equals(type) ? 2 : 1);
            if (!frms.isEmpty()) {
                int frameIdx = currentFrame % CHAR_INFO.length;
                int[] info = CHAR_INFO[frameIdx][idx];
                PartFrame pf = frms.get(info[0] % frms.size());
                int iconId = pf.iconId;

                // Mô phỏng chính xác Client (Char.cs): khi pose đứng (bodyPiIndex == 1),
                // nếu có Body_2_frame thì thay ảnh thân bằng frame đang lặp
                if ("body".equals(type) && info[0] == 1 && !previewBody2Imgs.isEmpty()) {
                    int speed = Math.max(1, ((Number) spnBody2Speed.getValue()).intValue());
                    int frameIndex = Math.floorMod(body2Tick / Math.max(1, (speed + 1) / 2), previewBody2Imgs.size());
                    iconId = previewBody2Imgs.get(frameIndex);
                }

                BufferedImage img = loadIcon(iconId);
                if (img != null) {
                    int x = cx + (info[1] + pf.dx) * ZOOM;
                    int y = cy + (-info[2] + pf.dy) * ZOOM;
                    g2d.drawImage(img, x, y, null);
                }
            }
        }
    }
}
