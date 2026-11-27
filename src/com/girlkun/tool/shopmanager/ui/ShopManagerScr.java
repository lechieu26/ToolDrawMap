package com.girlkun.tool.shopmanager.ui;

import com.girlkun.tool.shopmanager.models.*;
import com.girlkun.tool.shopmanager.services.ShopManagerDAO;

import java.util.ArrayList;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.NumberFormat;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.border.CompoundBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;

public class ShopManagerScr extends JInternalFrame {

    private final ShopManagerDAO dao;
    private JTabbedPane tabbedPane;

    // UI Components
    // Shop & Tab Shop (Merged)
    private JComboBox<NpcTemplate> cbShopNpc;
    private JTextField txtShopTag;
    private JComboBox<String> cbShopType;
    private JTextField txtFilterShops;
    private JButton btnAddShop, btnEditShop, btnDelShop;
    private JTable tblShops;
    private DefaultTableModel modelShops;
    private List<Shop> shopList = new ArrayList<>();
    private List<ShopTableRow> shopTableRows = new ArrayList<>();
    private Shop selectedShop;
    private JLabel lblShopStatus;

    private static class ShopTableRow {
        Shop shop;
        String npcDisplay;
        boolean isFirstInNpcGroup;
        int npcGroupIndex;
        int groupStartRow;
        int groupSize;
    }

    private JPanel pnlTabShop;
    private TitledBorder tabShopBorder;
    private JTextField txtTabName;
    private JButton btnAddTab, btnEditTab, btnDelTab, btnResetTab;
    private JTable tblTabs;
    private DefaultTableModel modelTabs;
    private List<TabShop> tabList = new ArrayList<>();
    private TabShop selectedTabShop;
    private JLabel lblTabStatus;
    private boolean isUpdatingShopSelection = false;
    private boolean isUpdatingTabSelection = false;

    // Item Shop
    private JComboBox<Shop> cbItemShopList;
    private JComboBox<TabShop> cbItemTabList;
    private JTextField txtFilterTabItems;
    private JLabel lblItemCount;
    private JPanel pnlItemModeBanner;
    private JLabel lblItemMode;
    private JButton btnResetItemForm;
    private JTextField txtFindItem;
    private JLabel lblFindItemCount;
    private JComboBox<ItemTemplate> cbItemTemplate;
    private JCheckBox chkNewItem, chkSellItem;
    private JComboBox<TypeSell> cbItemSellType;
    private JTextField txtItemCost;
    private JPanel pnlIconSpecSection;
    private JLabel lblClanPointHint;
    private JComboBox<ItemTemplate> cbIconSpec;
    private JTextField txtFindIconSpec;
    private JLabel lblFindIconSpec;
    private JLabel lblSelectIconSpec;
    private JButton btnAddItem, btnEditItem, btnDelItem;
    private JButton btnMoveItemUp, btnMoveItemDown, btnDuplicateItem;
    private JTable tblItems;
    private DefaultTableModel modelItems;
    private JLabel lblItemStatus;

    private JPanel optPanel;
    private TitledBorder optPanelBorder;
    private JComboBox<ItemOptionTemplate> cbItemOption;
    private JTextField txtFindOption;
    private List<ItemTemplate> allItemTemplates = new ArrayList<>();
    private List<ItemOptionTemplate> itemOptionTemplates = new ArrayList<>();
    private JTextField txtOptionParam;
    private JButton btnAddOpt, btnEditOpt, btnDelOpt, btnSaveDb;
    private JLabel lblOptionStatus;
    private JTable tblOptions;
    private DefaultTableModel modelOptions;

    private List<DisplayItem> currentDisplayItems = new ArrayList<>();
    private List<ItemData> currentRawItems = new ArrayList<>();
    private List<Integer> filteredItemIndices = new ArrayList<>();
    private int selectedItemIdx = -1;
    private boolean isUpdatingItemSelection = false;
    private boolean isUpdatingOptionSelection = false;

    public ShopManagerScr() {
        super("Shop Manager", true, true, true, true);
        this.setSize(1280, 850);
        this.setFrameIcon(new ImageIcon("icon.png")); // Placeholder

        dao = ShopManagerDAO.gI(); // Use singleton
        initComponents();
        loadData();
    }

    private void initComponents() {
        tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Shop & Tab", createShopAndTabPanel());
        tabbedPane.addTab("Item shop", createItemShopPanel());

        this.add(tabbedPane);
    }

    private void loadData() {
        // Clear and add shop types if not already added
        if (cbShopType.getItemCount() == 0) {
            cbShopType.addItem("Normal");
            cbShopType.addItem("Special");
        }

        // Run Check operations in background thread
        new Thread(() -> {
            boolean isConnected = dao.checkConnection();
            if (!isConnected) {
                // Try force reconnect once if status is unsure, or rely on internal logic
                try {
                    dao.connect();
                    isConnected = true;
                } catch (Exception e) {
                }
            }

            final boolean connectedFinal = dao.checkConnection();

            // Update UI on EDT
            SwingUtilities.invokeLater(() -> {
                if (!connectedFinal) {
                    JOptionPane.showMessageDialog(ShopManagerScr.this,
                            "Chưa kết nối được Database Shop!\nVui lòng bấm 'Cấu hình DB' để kiểm tra lại thông tin kết nối.",
                            "Cảnh báo kết nối", JOptionPane.WARNING_MESSAGE);
                } else {
                    // Update connection success status silently
                    new Thread(() -> {
                        // Load data from DB
                        List<Shop> shops = dao.getShops();
                        List<NpcTemplate> npcs = dao.getNpcs();
                        List<TypeSell> typeSells = dao.getTypeSells(); // Load Type Sell
                        List<ItemTemplate> itemTemplates = dao.getItemTemplates("");
                        List<ItemOptionTemplate> optTemplates = dao.getItemOptionTemplates();

                        SwingUtilities.invokeLater(() -> {
                            // Load templates & sell types first so Item Shop tab has full data when shop/tab auto-selects
                            allItemTemplates = itemTemplates != null ? itemTemplates : new ArrayList<>();
                            itemOptionTemplates = optTemplates != null ? optTemplates : new ArrayList<>();
                            filterItemTemplates();
                            filterIconSpecTemplates();
                            filterItemOptions();

                            cbItemSellType.removeAllItems();
                            for (TypeSell ts : typeSells) {
                                cbItemSellType.addItem(ts);
                            }

                            cbShopNpc.removeAllItems();
                            for (NpcTemplate npc : npcs) {
                                cbShopNpc.addItem(npc);
                            }

                            // Update UI components
                            shopList = shops != null ? shops : new ArrayList<>();
                            cbItemShopList.removeAllItems();
                            for (Shop s : shopList) {
                                cbItemShopList.addItem(s);
                            }
                            rebuildShopTable();

                            if (!shopList.isEmpty()) {
                                selectShopById(shopList.get(0).id);
                            } else {
                                clearShopSelection();
                            }

                            updateInputStateByShopType();
                        });
                    }).start();
                }
            });
        }).start();
    }

    // Method for external call to reload data
    public void reloadData() {
        loadData();
    }

    // --- Helper method for form rows ---
    private void addFormRow(JPanel p, GridBagConstraints gbc, int row, String label, Component cmp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        p.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        p.add(cmp, gbc);
    }

    // --- Helper for Button Style ---
    private void styleBtn(JButton btn, Color c) {
        btn.setBackground(c);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setPreferredSize(new Dimension(80, 30));
    }

    // --- Helper for Clear Table Style (Centered + Subtle Zebra Striping) ---
    private void applyClearTableStyle(JTable table) {
        boolean dark = isDarkTheme();
        Color tableGridCol = UIManager.getColor("Table.gridColor");
        if (tableGridCol == null) {
            tableGridCol = dark ? new Color(68, 71, 90) : new Color(225, 228, 232);
        }

        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setGridColor(tableGridCol);
        table.setSelectionBackground(new Color(51, 153, 255));
        table.setSelectionForeground(Color.WHITE);
        table.getTableHeader().setReorderingAllowed(false);

        if (table.getTableHeader().getDefaultRenderer() instanceof DefaultTableCellRenderer) {
            ((DefaultTableCellRenderer) table.getTableHeader().getDefaultRenderer())
                    .setHorizontalAlignment(SwingConstants.CENTER);
        }

        DefaultTableCellRenderer stripedCenterCell = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                if (!isSelected) {
                    Color baseBg = tbl.getBackground();
                    if (baseBg != null) {
                        if (row % 2 == 1) {
                            int delta = dark ? 11 : -10;
                            c.setBackground(new Color(
                                    Math.max(0, Math.min(255, baseBg.getRed() + delta)),
                                    Math.max(0, Math.min(255, baseBg.getGreen() + delta)),
                                    Math.max(0, Math.min(255, baseBg.getBlue() + delta))));
                        } else {
                            c.setBackground(baseBg);
                        }
                    }
                    c.setForeground(tbl.getForeground());
                }
                return c;
            }
        };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(stripedCenterCell);
        }
    }

    private void setStatusLabel(JLabel lbl, String msg, boolean isError) {
        boolean dark = isDarkTheme();
        lbl.setText(msg);
        lbl.setForeground(isError
                ? (dark ? new Color(255, 110, 110) : new Color(200, 35, 51))
                : (dark ? new Color(105, 225, 130) : new Color(0, 153, 51)));
    }

    // --- Merged Shop & Tab Shop Panel ---
    private JPanel createShopAndTabPanel() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBorder(new EmptyBorder(10, 10, 10, 10));

        // LEFT: Shop Panel
        JPanel shopPanel = new JPanel(new BorderLayout(0, 8));
        shopPanel.setBorder(BorderFactory.createTitledBorder("Danh sách Shop"));

        JPanel shopForm = new JPanel(new GridBagLayout());
        shopForm.setBorder(new EmptyBorder(4, 6, 4, 6));
        GridBagConstraints sgbc = new GridBagConstraints();
        sgbc.insets = new Insets(4, 4, 4, 4);
        sgbc.fill = GridBagConstraints.HORIZONTAL;

        cbShopNpc = new JComboBox<>();
        cbShopNpc.setPreferredSize(new Dimension(180, 28));
        cbShopNpc.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof NpcTemplate) {
                    NpcTemplate npc = (NpcTemplate) value;
                    setText("[" + npc.id + "] " + npc.name);
                }
                return this;
            }
        });
        txtShopTag = new JTextField();
        txtShopTag.setPreferredSize(new Dimension(130, 28));
        cbShopType = new JComboBox<>();
        cbShopType.setPreferredSize(new Dimension(95, 28));

        sgbc.gridy = 0;
        sgbc.gridx = 0;
        sgbc.weightx = 0;
        shopForm.add(new JLabel("NPC:"), sgbc);
        sgbc.gridx = 1;
        sgbc.weightx = 0.45;
        shopForm.add(cbShopNpc, sgbc);

        sgbc.gridx = 2;
        sgbc.weightx = 0;
        shopForm.add(new JLabel("Tag:"), sgbc);
        sgbc.gridx = 3;
        sgbc.weightx = 0.35;
        shopForm.add(txtShopTag, sgbc);

        sgbc.gridx = 4;
        sgbc.weightx = 0;
        shopForm.add(new JLabel("Loại:"), sgbc);
        sgbc.gridx = 5;
        sgbc.weightx = 0.2;
        shopForm.add(cbShopType, sgbc);

        JPanel shopActionRow = new JPanel(new BorderLayout(8, 0));
        JPanel shopBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        btnAddShop = new JButton("Thêm");
        btnEditShop = new JButton("Sửa");
        btnDelShop = new JButton("Xóa");
        JButton btnResetShop = new JButton("Mới");

        styleBtn(btnAddShop, new Color(40, 167, 69));
        styleBtn(btnEditShop, new Color(243, 156, 18));
        styleBtn(btnDelShop, new Color(220, 53, 69));
        styleBtn(btnResetShop, new Color(108, 117, 125));

        btnAddShop.setPreferredSize(new Dimension(76, 28));
        btnEditShop.setPreferredSize(new Dimension(70, 28));
        btnDelShop.setPreferredSize(new Dimension(70, 28));
        btnResetShop.setPreferredSize(new Dimension(64, 28));
        btnResetShop.setToolTipText("Bỏ chọn để thêm shop mới");

        btnAddShop.addActionListener(e -> addShop());
        btnEditShop.addActionListener(e -> editShop());
        btnDelShop.addActionListener(e -> deleteShop());
        btnResetShop.addActionListener(e -> clearShopSelection());

        shopBtns.add(btnAddShop);
        shopBtns.add(btnEditShop);
        shopBtns.add(btnDelShop);
        shopBtns.add(btnResetShop);

        lblShopStatus = new JLabel(" ");
        lblShopStatus.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblShopStatus.setHorizontalAlignment(SwingConstants.RIGHT);

        shopActionRow.add(shopBtns, BorderLayout.WEST);
        shopActionRow.add(lblShopStatus, BorderLayout.CENTER);

        sgbc.gridy = 1;
        sgbc.gridx = 0;
        sgbc.gridwidth = 6;
        sgbc.weightx = 1.0;
        shopForm.add(shopActionRow, sgbc);

        // Filter bar for NPC / Shop
        JPanel shopFilterRow = new JPanel(new BorderLayout(6, 0));
        txtFilterShops = new JTextField();
        txtFilterShops.setPreferredSize(new Dimension(160, 26));
        txtFilterShops.setToolTipText("Lọc theo tên NPC, ID NPC hoặc Tag Shop");
        txtFilterShops.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                rebuildShopTable();
            }

            public void removeUpdate(DocumentEvent e) {
                rebuildShopTable();
            }

            public void changedUpdate(DocumentEvent e) {
                rebuildShopTable();
            }
        });

        shopFilterRow.add(new JLabel("Lọc NPC / Shop:"), BorderLayout.WEST);
        shopFilterRow.add(txtFilterShops, BorderLayout.CENTER);

        sgbc.gridy = 2;
        sgbc.gridx = 0;
        sgbc.gridwidth = 6;
        sgbc.weightx = 1.0;
        shopForm.add(shopFilterRow, sgbc);

        String[] shopCols = { "NPC", "ID", "Tag Shop", "Loại" };
        modelShops = new DefaultTableModel(shopCols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        boolean dark = isDarkTheme();
        Color groupDividerCol = dark ? new Color(95, 102, 128) : new Color(180, 190, 205);
        Color tableGridCol = UIManager.getColor("Table.gridColor");
        final Color finalGridCol = tableGridCol != null ? tableGridCol
                : (dark ? new Color(68, 71, 90) : new Color(225, 228, 232));

        tblShops = new JTable(modelShops) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (shopTableRows.isEmpty() || getColumnCount() == 0) {
                    return;
                }
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    Font boldFont = getFont().deriveFont(Font.BOLD);
                    g2.setFont(boldFont);
                    FontMetrics fm = g2.getFontMetrics(boldFont);
                    Color baseBg = getBackground();
                    Color fg = getForeground();
                    Rectangle clip = g2.getClipBounds();

                    int r = 0;
                    while (r < shopTableRows.size()) {
                        ShopTableRow rowData = shopTableRows.get(r);
                        int start = rowData.groupStartRow;
                        int size = Math.max(1, rowData.groupSize);
                        int end = Math.min(shopTableRows.size() - 1, start + size - 1);

                        Rectangle rStart = getCellRect(start, 0, true);
                        Rectangle rEnd = getCellRect(end, 0, true);
                        Rectangle merged = rStart.union(rEnd);

                        if (clip == null || merged.intersects(clip)) {
                            Color groupBg = baseBg;
                            if (baseBg != null && rowData.npcGroupIndex % 2 == 1) {
                                int delta = dark ? 12 : -11;
                                groupBg = new Color(
                                        Math.max(0, Math.min(255, baseBg.getRed() + delta)),
                                        Math.max(0, Math.min(255, baseBg.getGreen() + delta)),
                                        Math.max(0, Math.min(255, baseBg.getBlue() + delta)));
                            }
                            if (groupBg != null) {
                                g2.setColor(groupBg);
                                g2.fillRect(merged.x, merged.y, merged.width, merged.height);
                            }

                            // Right border separating NPC column from ID column
                            g2.setColor(finalGridCol);
                            g2.drawLine(merged.x + merged.width - 1, merged.y,
                                    merged.x + merged.width - 1, merged.y + merged.height - 1);

                            // Top divider line between NPC groups
                            if (start > 0) {
                                g2.setColor(groupDividerCol);
                                g2.drawLine(merged.x, merged.y, merged.x + merged.width - 1, merged.y);
                            }

                            // Centered text both horizontally and vertically
                            String text = rowData.npcDisplay != null ? rowData.npcDisplay : "";
                            int maxTextWidth = merged.width - 10;
                            if (fm.stringWidth(text) > maxTextWidth && maxTextWidth > 16) {
                                String ellipsis = "...";
                                int ellipsisW = fm.stringWidth(ellipsis);
                                StringBuilder sb = new StringBuilder();
                                for (int ci = 0; ci < text.length(); ci++) {
                                    if (fm.stringWidth(sb.toString() + text.charAt(ci)) + ellipsisW > maxTextWidth) {
                                        break;
                                    }
                                    sb.append(text.charAt(ci));
                                }
                                text = sb.append(ellipsis).toString();
                            }

                            Shape oldClip = g2.getClip();
                            g2.clipRect(merged.x + 2, merged.y + 1, Math.max(0, merged.width - 4),
                                    Math.max(0, merged.height - 2));
                            g2.setColor(fg);
                            int textX = merged.x + (merged.width - fm.stringWidth(text)) / 2;
                            int textY = merged.y + (merged.height - fm.getHeight()) / 2 + fm.getAscent();
                            g2.drawString(text, Math.max(merged.x + 4, textX), textY);
                            g2.setClip(oldClip);
                        }
                        r = end + 1;
                    }
                } finally {
                    g2.dispose();
                }
            }
        };
        applyClearTableStyle(tblShops);

        DefaultTableCellRenderer groupedShopRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                ShopTableRow rowData = (row >= 0 && row < shopTableRows.size()) ? shopTableRows.get(row) : null;

                if (column == 0) {
                    lbl.setText("");
                }
                lbl.setFont(tbl.getFont().deriveFont(Font.PLAIN));

                if (!isSelected || column == 0) {
                    Color baseBg = tbl.getBackground();
                    if (baseBg != null) {
                        int delta = 0;
                        if (rowData != null && rowData.npcGroupIndex % 2 == 1) {
                            delta = dark ? 12 : -11;
                        }
                        if (delta != 0) {
                            lbl.setBackground(new Color(
                                    Math.max(0, Math.min(255, baseBg.getRed() + delta)),
                                    Math.max(0, Math.min(255, baseBg.getGreen() + delta)),
                                    Math.max(0, Math.min(255, baseBg.getBlue() + delta))));
                        } else {
                            lbl.setBackground(baseBg);
                        }
                    }
                    lbl.setForeground(tbl.getForeground());
                }

                if (row > 0 && rowData != null && rowData.isFirstInNpcGroup) {
                    lbl.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, groupDividerCol));
                } else {
                    lbl.setBorder(noFocusBorder);
                }
                return lbl;
            }
        };
        for (int i = 0; i < tblShops.getColumnCount(); i++) {
            tblShops.getColumnModel().getColumn(i).setCellRenderer(groupedShopRenderer);
        }

        tblShops.getColumnModel().getColumn(0).setPreferredWidth(165);
        tblShops.getColumnModel().getColumn(1).setPreferredWidth(50);
        tblShops.getColumnModel().getColumn(1).setMaxWidth(65);
        tblShops.getColumnModel().getColumn(2).setPreferredWidth(185);
        tblShops.getColumnModel().getColumn(3).setPreferredWidth(80);
        tblShops.getColumnModel().getColumn(3).setMaxWidth(95);

        tblShops.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || isUpdatingShopSelection) {
                return;
            }
            int row = tblShops.getSelectedRow();
            if (row >= 0 && row < shopTableRows.size()) {
                ShopTableRow rowData = shopTableRows.get(row);
                if (rowData.shop != null) {
                    selectShop(rowData.shop);
                }
            }
        });

        shopPanel.add(shopForm, BorderLayout.NORTH);
        shopPanel.add(new JScrollPane(tblShops), BorderLayout.CENTER);

        // RIGHT: Tab Shop Panel (follows selected Shop on the left)
        pnlTabShop = new JPanel(new BorderLayout(0, 8));
        tabShopBorder = BorderFactory.createTitledBorder("Tab Shop — Chọn một Shop bên trái");
        pnlTabShop.setBorder(tabShopBorder);

        JPanel tabForm = new JPanel(new GridBagLayout());
        tabForm.setBorder(new EmptyBorder(4, 6, 4, 6));
        GridBagConstraints tgbc = new GridBagConstraints();
        tgbc.insets = new Insets(4, 4, 4, 4);
        tgbc.fill = GridBagConstraints.HORIZONTAL;

        txtTabName = new JTextField();
        txtTabName.setPreferredSize(new Dimension(200, 28));

        tgbc.gridy = 0;
        tgbc.gridx = 0;
        tgbc.weightx = 0;
        tabForm.add(new JLabel("Tên Tab:"), tgbc);
        tgbc.gridx = 1;
        tgbc.weightx = 1.0;
        tabForm.add(txtTabName, tgbc);

        JPanel tabActionRow = new JPanel(new BorderLayout(8, 0));
        JPanel tabBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        btnAddTab = new JButton("Thêm");
        btnEditTab = new JButton("Sửa");
        btnDelTab = new JButton("Xóa");
        btnResetTab = new JButton("Mới");

        styleBtn(btnAddTab, new Color(40, 167, 69));
        styleBtn(btnEditTab, new Color(243, 156, 18));
        styleBtn(btnDelTab, new Color(220, 53, 69));
        styleBtn(btnResetTab, new Color(108, 117, 125));

        btnAddTab.setPreferredSize(new Dimension(76, 28));
        btnEditTab.setPreferredSize(new Dimension(70, 28));
        btnDelTab.setPreferredSize(new Dimension(70, 28));
        btnResetTab.setPreferredSize(new Dimension(64, 28));
        btnResetTab.setToolTipText("Bỏ chọn để thêm tab mới");

        btnAddTab.addActionListener(e -> addTab());
        btnEditTab.addActionListener(e -> editTab());
        btnDelTab.addActionListener(e -> deleteTab());
        btnResetTab.addActionListener(e -> clearTabSelection());

        tabBtns.add(btnAddTab);
        tabBtns.add(btnEditTab);
        tabBtns.add(btnDelTab);
        tabBtns.add(btnResetTab);

        lblTabStatus = new JLabel(" ");
        lblTabStatus.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblTabStatus.setHorizontalAlignment(SwingConstants.RIGHT);

        tabActionRow.add(tabBtns, BorderLayout.WEST);
        tabActionRow.add(lblTabStatus, BorderLayout.CENTER);

        tgbc.gridy = 1;
        tgbc.gridx = 0;
        tgbc.gridwidth = 2;
        tgbc.weightx = 1.0;
        tabForm.add(tabActionRow, tgbc);

        modelTabs = new DefaultTableModel(new String[] { "ID", "Tên Tab" }, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        tblTabs = new JTable(modelTabs);
        applyClearTableStyle(tblTabs);

        tblTabs.getColumnModel().getColumn(0).setPreferredWidth(65);
        tblTabs.getColumnModel().getColumn(0).setMaxWidth(85);
        tblTabs.getColumnModel().getColumn(1).setPreferredWidth(260);

        tblTabs.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || isUpdatingTabSelection) {
                return;
            }
            int row = tblTabs.getSelectedRow();
            if (row >= 0 && row < tabList.size()) {
                selectedTabShop = tabList.get(row);
                txtTabName.setText(selectedTabShop.tabName);
                updateTabButtonsState();
            }
        });

        pnlTabShop.add(tabForm, BorderLayout.NORTH);
        pnlTabShop.add(new JScrollPane(tblTabs), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, shopPanel, pnlTabShop);
        split.setResizeWeight(0.58);
        split.setDividerLocation(710);

        p.add(split, BorderLayout.CENTER);

        updateShopButtonsState();
        updateTabButtonsState();
        return p;
    }

    private void updateShopButtonsState() {
        boolean hasShop = selectedShop != null;
        if (btnEditShop != null) {
            btnEditShop.setEnabled(hasShop);
            btnDelShop.setEnabled(hasShop);
        }
    }

    private void updateTabButtonsState() {
        boolean hasShop = selectedShop != null;
        boolean hasTab = hasShop && selectedTabShop != null;
        if (txtTabName != null) {
            txtTabName.setEnabled(hasShop);
            btnAddTab.setEnabled(hasShop);
            btnResetTab.setEnabled(hasShop);
            btnEditTab.setEnabled(hasTab);
            btnDelTab.setEnabled(hasTab);
        }
    }

    private void clearShopSelection() {
        isUpdatingShopSelection = true;
        try {
            selectedShop = null;
            tblShops.clearSelection();
        } finally {
            isUpdatingShopSelection = false;
        }
        txtShopTag.setText("");
        if (cbShopType.getItemCount() > 0) {
            cbShopType.setSelectedIndex(0);
        }
        tabShopBorder.setTitle("Tab Shop — Chọn một Shop bên trái");
        pnlTabShop.repaint();
        tabList = new ArrayList<>();
        modelTabs.setRowCount(0);
        clearTabSelection();
        updateShopButtonsState();
        updateTabButtonsState();
    }

    private void clearTabSelection() {
        isUpdatingTabSelection = true;
        try {
            selectedTabShop = null;
            tblTabs.clearSelection();
        } finally {
            isUpdatingTabSelection = false;
        }
        txtTabName.setText("");
        updateTabButtonsState();
    }

    private void selectNpcInCombo(int npcId) {
        for (int i = 0; i < cbShopNpc.getItemCount(); i++) {
            if (cbShopNpc.getItemAt(i).id == npcId) {
                cbShopNpc.setSelectedIndex(i);
                break;
            }
        }
    }

    private void rebuildShopTable() {
        String filter = txtFilterShops != null ? txtFilterShops.getText().trim().toLowerCase(Locale.ROOT) : "";
        int selectedShopId = selectedShop != null ? selectedShop.id : -1;

        Map<Integer, List<Shop>> groupedByNpc = new LinkedHashMap<>();
        Map<Integer, String> npcNames = new LinkedHashMap<>();

        for (Shop s : shopList) {
            String npcName = (s.npcName != null && !s.npcName.isEmpty()) ? s.npcName : ("NPC " + s.npcId);
            if (!filter.isEmpty()) {
                boolean matchNpc = npcName.toLowerCase(Locale.ROOT).contains(filter)
                        || String.valueOf(s.npcId).contains(filter);
                boolean matchShop = (s.tagName != null && s.tagName.toLowerCase(Locale.ROOT).contains(filter))
                        || String.valueOf(s.id).contains(filter);
                if (!matchNpc && !matchShop) {
                    continue;
                }
            }
            groupedByNpc.computeIfAbsent(s.npcId, k -> new ArrayList<>()).add(s);
            npcNames.putIfAbsent(s.npcId, npcName);
        }

        isUpdatingShopSelection = true;
        try {
            shopTableRows.clear();
            modelShops.setRowCount(0);
            int rowToSelect = -1;
            int groupIdx = 0;

            for (Map.Entry<Integer, List<Shop>> entry : groupedByNpc.entrySet()) {
                int npcId = entry.getKey();
                List<Shop> npcShops = entry.getValue();
                String npcDisplay = "[" + npcId + "] " + npcNames.get(npcId);
                int groupStartRow = shopTableRows.size();
                int groupSize = npcShops.size();

                for (int i = 0; i < npcShops.size(); i++) {
                    Shop s = npcShops.get(i);
                    ShopTableRow row = new ShopTableRow();
                    row.shop = s;
                    row.npcDisplay = npcDisplay;
                    row.isFirstInNpcGroup = (i == 0);
                    row.npcGroupIndex = groupIdx;
                    row.groupStartRow = groupStartRow;
                    row.groupSize = groupSize;
                    shopTableRows.add(row);

                    if (s.id == selectedShopId) {
                        rowToSelect = shopTableRows.size() - 1;
                    }

                    modelShops.addRow(new Object[] {
                            npcDisplay,
                            s.id,
                            s.tagName,
                            getTypeShopName(s.typeShop)
                    });
                }
                groupIdx++;
            }

            if (rowToSelect >= 0) {
                tblShops.setRowSelectionInterval(rowToSelect, rowToSelect);
            } else {
                tblShops.clearSelection();
            }
        } finally {
            isUpdatingShopSelection = false;
        }
    }

    private void selectShopById(int shopId) {
        rebuildShopTable();

        for (int i = 0; i < shopTableRows.size(); i++) {
            ShopTableRow r = shopTableRows.get(i);
            if (r.shop != null && r.shop.id == shopId) {
                final int rowIdx = i;
                final Shop foundShop = r.shop;
                SwingUtilities.invokeLater(() -> {
                    isUpdatingShopSelection = true;
                    try {
                        tblShops.setRowSelectionInterval(rowIdx, rowIdx);
                        tblShops.scrollRectToVisible(tblShops.getCellRect(rowIdx, 0, true));
                    } finally {
                        isUpdatingShopSelection = false;
                    }
                    selectShop(foundShop);
                });
                break;
            }
        }
    }

    private void refreshShopList() {
        Shop prevItemShop = (Shop) cbItemShopList.getSelectedItem();
        int prevItemShopId = prevItemShop != null ? prevItemShop.id : -1;

        shopList = dao.getShops();
        cbItemShopList.removeAllItems();
        for (Shop s : shopList) {
            cbItemShopList.addItem(s);
        }
        rebuildShopTable();

        if (prevItemShopId != -1) {
            for (int i = 0; i < cbItemShopList.getItemCount(); i++) {
                if (cbItemShopList.getItemAt(i).id == prevItemShopId) {
                    cbItemShopList.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private String getTypeShopName(int type) {
        return switch (type) {
            case 0 -> "Normal";
            default -> "Special";
        };
    }

    private int getTypeShopValue(String name) {
        return switch (name) {
            case "Normal" -> 0;
            default -> 3;
        };
    }

    private void selectShop(Shop s) {
        selectedShop = s;
        txtShopTag.setText(s.tagName);
        cbShopType.setSelectedItem(getTypeShopName(s.typeShop));
        selectNpcInCombo(s.npcId);
        String npcText = (s.npcName != null && !s.npcName.isEmpty()) ? " (" + s.npcName + ")" : "";
        tabShopBorder.setTitle("Tab Shop — [" + s.id + "] " + s.tagName + npcText);
        pnlTabShop.repaint();
        lblTabStatus.setText(" ");
        loadTabsForSelectedShop();
        updateShopButtonsState();
    }

    private void addShop() {
        try {
            NpcTemplate npc = (NpcTemplate) cbShopNpc.getSelectedItem();
            if (npc == null) {
                setStatusLabel(lblShopStatus, "Vui lòng chọn NPC!", true);
                return;
            }
            Shop s = new Shop();
            s.npcId = npc.id;
            s.tagName = txtShopTag.getText().trim();
            s.typeShop = getTypeShopValue((String) cbShopType.getSelectedItem());
            dao.addShop(s);
            refreshShopList();

            setStatusLabel(lblShopStatus, "Thêm shop thành công!", false);

            int maxId = -1;
            for (Shop sh : shopList) {
                if (sh.npcId == s.npcId && s.tagName.equals(sh.tagName) && sh.typeShop == s.typeShop) {
                    if (sh.id > maxId) {
                        maxId = sh.id;
                    }
                }
            }
            if (maxId != -1) {
                selectShopById(maxId);
            }
        } catch (Exception e) {
            e.printStackTrace();
            setStatusLabel(lblShopStatus, "Thêm thất bại!", true);
        }
    }

    private void editShop() {
        if (selectedShop == null) {
            setStatusLabel(lblShopStatus, "Chưa chọn shop để sửa!", true);
            return;
        }
        try {
            NpcTemplate npc = (NpcTemplate) cbShopNpc.getSelectedItem();
            if (npc == null) {
                setStatusLabel(lblShopStatus, "Vui lòng chọn NPC!", true);
                return;
            }
            selectedShop.npcId = npc.id;
            selectedShop.tagName = txtShopTag.getText().trim();
            selectedShop.typeShop = getTypeShopValue((String) cbShopType.getSelectedItem());
            dao.updateShop(selectedShop);

            int savedId = selectedShop.id;
            refreshShopList();

            setStatusLabel(lblShopStatus, "Sửa shop thành công!", false);
            selectShopById(savedId);
        } catch (Exception e) {
            e.printStackTrace();
            setStatusLabel(lblShopStatus, "Sửa thất bại!", true);
        }
    }

    private void deleteShop() {
        if (selectedShop == null) {
            setStatusLabel(lblShopStatus, "Chưa chọn shop để xóa!", true);
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "Bạn có chắc muốn xóa shop [" + selectedShop.id + "] " + selectedShop.tagName + "?",
                "Xác nhận xóa shop", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            try {
                dao.deleteShop(selectedShop.id);
                refreshShopList();
                clearShopSelection();
                setStatusLabel(lblShopStatus, "Xóa shop thành công!", false);
            } catch (Exception e) {
                setStatusLabel(lblShopStatus, "Xóa thất bại!", true);
            }
        }
    }

    private void loadTabsForSelectedShop() {
        if (selectedShop == null) {
            tabList = new ArrayList<>();
            modelTabs.setRowCount(0);
            clearTabSelection();
            return;
        }
        tabList = dao.getTabsByShopId(selectedShop.id);
        isUpdatingTabSelection = true;
        try {
            modelTabs.setRowCount(0);
            for (TabShop t : tabList) {
                modelTabs.addRow(new Object[] { t.id, t.tabName });
            }
        } finally {
            isUpdatingTabSelection = false;
        }
        clearTabSelection();
    }

    private void syncItemTabComboIfMatchingShop(int shopId) {
        Shop itemTabShop = (Shop) cbItemShopList.getSelectedItem();
        if (itemTabShop != null && itemTabShop.id == shopId) {
            loadTabsForItemShop();
        }
    }

    private void addTab() {
        if (selectedShop == null) {
            setStatusLabel(lblTabStatus, "Chưa chọn shop!", true);
            return;
        }
        String tabName = txtTabName.getText().trim();
        if (tabName.isEmpty()) {
            setStatusLabel(lblTabStatus, "Vui lòng nhập tên tab!", true);
            return;
        }
        int count = dao.countTabsByShopId(selectedShop.id);
        TabShop t = new TabShop();
        t.shopId = selectedShop.id;
        t.tabName = tabName;
        dao.addTab(t, count + 1);
        loadTabsForSelectedShop();
        syncItemTabComboIfMatchingShop(selectedShop.id);
        setStatusLabel(lblTabStatus, "Thêm tab thành công!", false);
    }

    private void editTab() {
        if (selectedTabShop == null || selectedShop == null) {
            setStatusLabel(lblTabStatus, "Chưa chọn tab!", true);
            return;
        }
        String tabName = txtTabName.getText().trim();
        if (tabName.isEmpty()) {
            setStatusLabel(lblTabStatus, "Vui lòng nhập tên tab!", true);
            return;
        }
        int savedTabId = selectedTabShop.id;
        selectedTabShop.tabName = tabName;
        dao.updateTab(selectedTabShop);
        loadTabsForSelectedShop();
        syncItemTabComboIfMatchingShop(selectedShop.id);
        for (int i = 0; i < tabList.size(); i++) {
            if (tabList.get(i).id == savedTabId) {
                tblTabs.setRowSelectionInterval(i, i);
                break;
            }
        }
        setStatusLabel(lblTabStatus, "Sửa tab thành công!", false);
    }

    private void deleteTab() {
        if (selectedTabShop == null || selectedShop == null) {
            setStatusLabel(lblTabStatus, "Chưa chọn tab!", true);
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "Bạn có chắc muốn xóa tab [" + selectedTabShop.id + "] " + selectedTabShop.tabName + "?",
                "Xác nhận xóa tab", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            dao.deleteTab(selectedTabShop.id);
            loadTabsForSelectedShop();
            syncItemTabComboIfMatchingShop(selectedShop.id);
            setStatusLabel(lblTabStatus, "Xóa tab thành công!", false);
        }
    }

    // --- Item Shop Panel ---
    private JPanel createItemShopPanel() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBorder(new EmptyBorder(10, 10, 10, 10));

        // 1. TOP BAR: Shop & Tab Selector + Quick Filter
        boolean dark = isDarkTheme();
        Color borderCol = UIManager.getColor("Component.borderColor");
        if (borderCol == null) {
            borderCol = dark ? new Color(75, 79, 98) : new Color(218, 224, 232);
        }
        JPanel topBar = new JPanel(new GridBagLayout());
        Color panelBg = UIManager.getColor("Panel.background");
        if (panelBg != null) {
            int delta = dark ? 10 : -6;
            topBar.setBackground(new Color(
                    Math.max(0, Math.min(255, panelBg.getRed() + delta)),
                    Math.max(0, Math.min(255, panelBg.getGreen() + delta)),
                    Math.max(0, Math.min(255, panelBg.getBlue() + delta))));
        }
        topBar.setBorder(new CompoundBorder(
                new LineBorder(borderCol, 1, true),
                new EmptyBorder(8, 12, 8, 12)));

        GridBagConstraints tgbc = new GridBagConstraints();
        tgbc.insets = new Insets(0, 4, 0, 8);
        tgbc.fill = GridBagConstraints.HORIZONTAL;
        tgbc.gridy = 0;

        cbItemShopList = new JComboBox<>();
        cbItemShopList.setPreferredSize(new Dimension(240, 28));
        cbItemShopList.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Shop) {
                    Shop s = (Shop) value;
                    String npc = (s.npcName != null && !s.npcName.isEmpty()) ? " (" + s.npcName + ")" : "";
                    setText("[" + s.id + "] " + s.tagName + npc);
                }
                return this;
            }
        });

        cbItemTabList = new JComboBox<>();
        cbItemTabList.setPreferredSize(new Dimension(200, 28));
        cbItemTabList.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof TabShop) {
                    TabShop t = (TabShop) value;
                    setText("[" + t.id + "] " + t.tabName);
                }
                return this;
            }
        });

        txtFilterTabItems = new JTextField(16);
        txtFilterTabItems.setPreferredSize(new Dimension(170, 28));
        txtFilterTabItems.setToolTipText("Lọc nhanh item đang có trong tab theo ID hoặc tên");

        JButton btnReloadItems = new JButton("Tải lại");
        styleBtn(btnReloadItems, new Color(60, 141, 188));
        btnReloadItems.setPreferredSize(new Dimension(78, 28));
        btnReloadItems.addActionListener(e -> loadItemsForTab());

        cbItemShopList.addActionListener(e -> loadTabsForItemShop());
        cbItemTabList.addActionListener(e -> loadItemsForTab());
        txtFilterTabItems.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                refreshItemTable();
            }

            public void removeUpdate(DocumentEvent e) {
                refreshItemTable();
            }

            public void changedUpdate(DocumentEvent e) {
                refreshItemTable();
            }
        });

        tgbc.gridx = 0;
        tgbc.weightx = 0;
        JLabel lblShop = new JLabel("Shop:");
        lblShop.setFont(new Font("Segoe UI", Font.BOLD, 12));
        topBar.add(lblShop, tgbc);

        tgbc.gridx = 1;
        tgbc.weightx = 0.35;
        topBar.add(cbItemShopList, tgbc);

        tgbc.gridx = 2;
        tgbc.weightx = 0;
        JLabel lblTab = new JLabel("Tab:");
        lblTab.setFont(new Font("Segoe UI", Font.BOLD, 12));
        topBar.add(lblTab, tgbc);

        tgbc.gridx = 3;
        tgbc.weightx = 0.3;
        topBar.add(cbItemTabList, tgbc);

        tgbc.gridx = 4;
        tgbc.weightx = 0;
        JLabel lblFilter = new JLabel("Lọc danh sách:");
        lblFilter.setFont(new Font("Segoe UI", Font.BOLD, 12));
        topBar.add(lblFilter, tgbc);

        tgbc.gridx = 5;
        tgbc.weightx = 0.35;
        topBar.add(txtFilterTabItems, tgbc);

        tgbc.gridx = 6;
        tgbc.weightx = 0;
        tgbc.insets = new Insets(0, 4, 0, 0);
        topBar.add(btnReloadItems, tgbc);

        p.add(topBar, BorderLayout.NORTH);

        // 2. LEFT PANEL: Item Editor Form
        JPanel formContainer = new JPanel(new BorderLayout(0, 8));
        formContainer.setPreferredSize(new Dimension(415, 0));

        // Mode Banner (shows clearly whether Adding New or Editing selected item)
        pnlItemModeBanner = new JPanel(new BorderLayout(8, 0));
        pnlItemModeBanner.setBorder(new CompoundBorder(
                new LineBorder(new Color(165, 214, 167), 1, true),
                new EmptyBorder(7, 10, 7, 8)));
        pnlItemModeBanner.setBackground(new Color(232, 245, 233));

        lblItemMode = new JLabel("Chế độ: THÊM ITEM MỚI");
        lblItemMode.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblItemMode.setForeground(new Color(27, 94, 32));

        btnResetItemForm = new JButton("Tạo mới");
        btnResetItemForm.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnResetItemForm.setFocusPainted(false);
        btnResetItemForm.setMargin(new Insets(2, 8, 2, 8));
        btnResetItemForm.setToolTipText("Bỏ chọn item hiện tại và làm mới form để thêm item mới");
        btnResetItemForm.addActionListener(e -> resetItemFormForNew());

        pnlItemModeBanner.add(lblItemMode, BorderLayout.CENTER);
        pnlItemModeBanner.add(btnResetItemForm, BorderLayout.EAST);
        formContainer.add(pnlItemModeBanner, BorderLayout.NORTH);

        // Form Fields Body
        JPanel formBody = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 0, 8, 0);

        DefaultListCellRenderer itemTemplateRenderer = new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof ItemTemplate) {
                    ItemTemplate t = (ItemTemplate) value;
                    setText("[" + t.id + "] " + t.name);
                }
                return this;
            }
        };

        // Group 1: Item Selection
        JPanel pnlItemSelect = new JPanel(new GridBagLayout());
        pnlItemSelect.setBorder(BorderFactory.createTitledBorder("1. Chọn vật phẩm"));
        GridBagConstraints g1 = new GridBagConstraints();
        g1.insets = new Insets(4, 6, 4, 6);
        g1.fill = GridBagConstraints.HORIZONTAL;
        g1.weightx = 1.0;

        txtFindItem = new JTextField();
        txtFindItem.setPreferredSize(new Dimension(0, 28));
        txtFindItem.setToolTipText("Gõ ID hoặc tên vật phẩm để lọc nhanh");

        lblFindItemCount = new JLabel(" ");
        lblFindItemCount.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblFindItemCount.setForeground(dark ? new Color(160, 168, 184) : new Color(100, 110, 120));

        cbItemTemplate = new JComboBox<>();
        cbItemTemplate.setPreferredSize(new Dimension(0, 28));
        cbItemTemplate.setRenderer(itemTemplateRenderer);

        JPanel findItemHeader = new JPanel(new BorderLayout());
        findItemHeader.add(new JLabel("Tìm nhanh (ID / tên):"), BorderLayout.WEST);
        findItemHeader.add(lblFindItemCount, BorderLayout.EAST);

        g1.gridx = 0;
        g1.gridy = 0;
        pnlItemSelect.add(findItemHeader, g1);

        g1.gridy = 1;
        pnlItemSelect.add(txtFindItem, g1);

        g1.gridy = 2;
        pnlItemSelect.add(new JLabel("Vật phẩm:"), g1);

        g1.gridy = 3;
        pnlItemSelect.add(cbItemTemplate, g1);

        txtFindItem.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                filterItemTemplates();
            }

            public void removeUpdate(DocumentEvent e) {
                filterItemTemplates();
            }

            public void changedUpdate(DocumentEvent e) {
                filterItemTemplates();
            }
        });

        gbc.gridy = 0;
        formBody.add(pnlItemSelect, gbc);

        // Group 2: Pricing & Status
        JPanel pnlPricing = new JPanel(new GridBagLayout());
        pnlPricing.setBorder(BorderFactory.createTitledBorder("2. Giá bán & Trạng thái"));
        GridBagConstraints g2 = new GridBagConstraints();
        g2.insets = new Insets(4, 6, 4, 6);
        g2.fill = GridBagConstraints.HORIZONTAL;

        cbItemSellType = new JComboBox<>();
        cbItemSellType.setPreferredSize(new Dimension(0, 28));
        cbItemSellType.addActionListener(e -> updateIconSpecInputState());

        txtItemCost = new JTextField("0");
        txtItemCost.setPreferredSize(new Dimension(0, 28));
        txtItemCost.setToolTipText("Nhập giá bán (số nguyên >= 0)");

        chkNewItem = new JCheckBox("Đánh dấu Mới (New)");
        chkSellItem = new JCheckBox("Đang mở bán (Sell)", true);

        g2.gridx = 0;
        g2.gridy = 0;
        g2.weightx = 0;
        pnlPricing.add(new JLabel("Loại bán:"), g2);
        g2.gridx = 1;
        g2.weightx = 1.0;
        pnlPricing.add(cbItemSellType, g2);

        g2.gridx = 0;
        g2.gridy = 1;
        g2.weightx = 0;
        pnlPricing.add(new JLabel("Giá bán (Cost):"), g2);
        g2.gridx = 1;
        g2.weightx = 1.0;
        pnlPricing.add(txtItemCost, g2);

        JPanel checks = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        checks.add(chkNewItem);
        checks.add(chkSellItem);
        g2.gridx = 0;
        g2.gridy = 2;
        g2.gridwidth = 2;
        g2.weightx = 1.0;
        pnlPricing.add(checks, g2);

        lblClanPointHint = new JLabel("Tự động dùng icon điểm bang hội (ID 7223).");
        lblClanPointHint.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblClanPointHint.setForeground(dark ? new Color(120, 200, 255) : new Color(0, 102, 153));
        lblClanPointHint.setVisible(false);
        g2.gridy = 3;
        pnlPricing.add(lblClanPointHint, g2);

        gbc.gridy = 1;
        formBody.add(pnlPricing, gbc);

        // Group 3: Special Currency Item (Icon Spec)
        pnlIconSpecSection = new JPanel(new GridBagLayout());
        pnlIconSpecSection.setBorder(BorderFactory.createTitledBorder("3. Vật phẩm dùng làm đơn giá"));
        GridBagConstraints g3 = new GridBagConstraints();
        g3.insets = new Insets(4, 6, 4, 6);
        g3.fill = GridBagConstraints.HORIZONTAL;
        g3.weightx = 1.0;
        g3.gridx = 0;

        txtFindIconSpec = new JTextField();
        txtFindIconSpec.setPreferredSize(new Dimension(0, 28));
        txtFindIconSpec.setToolTipText("Gõ ID hoặc tên vật phẩm đơn giá để lọc nhanh");

        cbIconSpec = new JComboBox<>();
        cbIconSpec.setPreferredSize(new Dimension(0, 28));
        cbIconSpec.setRenderer(itemTemplateRenderer);

        lblFindIconSpec = new JLabel("Tìm item đơn giá (ID / tên):");
        lblSelectIconSpec = new JLabel("Chọn item đơn giá:");

        g3.gridy = 0;
        pnlIconSpecSection.add(lblFindIconSpec, g3);
        g3.gridy = 1;
        pnlIconSpecSection.add(txtFindIconSpec, g3);
        g3.gridy = 2;
        pnlIconSpecSection.add(lblSelectIconSpec, g3);
        g3.gridy = 3;
        pnlIconSpecSection.add(cbIconSpec, g3);

        txtFindIconSpec.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                filterIconSpecTemplates();
            }

            public void removeUpdate(DocumentEvent e) {
                filterIconSpecTemplates();
            }

            public void changedUpdate(DocumentEvent e) {
                filterIconSpecTemplates();
            }
        });

        gbc.gridy = 2;
        formBody.add(pnlIconSpecSection, gbc);

        // Action Buttons
        JPanel itemBtns = new JPanel(new GridLayout(1, 3, 8, 0));
        btnAddItem = new JButton("Thêm mới");
        btnEditItem = new JButton("Lưu sửa");
        btnDelItem = new JButton("Xóa item");

        styleBtn(btnAddItem, new Color(40, 167, 69));
        styleBtn(btnEditItem, new Color(243, 156, 18));
        styleBtn(btnDelItem, new Color(220, 53, 69));

        btnAddItem.setPreferredSize(new Dimension(0, 34));
        btnEditItem.setPreferredSize(new Dimension(0, 34));
        btnDelItem.setPreferredSize(new Dimension(0, 34));

        btnAddItem.addActionListener(e -> addItem());
        btnEditItem.addActionListener(e -> editItem());
        btnDelItem.addActionListener(e -> deleteItem());

        itemBtns.add(btnAddItem);
        itemBtns.add(btnEditItem);
        itemBtns.add(btnDelItem);

        gbc.gridy = 3;
        gbc.insets = new Insets(4, 0, 4, 0);
        formBody.add(itemBtns, gbc);

        lblItemStatus = new JLabel(" ");
        lblItemStatus.setHorizontalAlignment(SwingConstants.CENTER);
        lblItemStatus.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        gbc.gridy = 4;
        formBody.add(lblItemStatus, gbc);

        // Push content to top
        gbc.gridy = 5;
        gbc.weighty = 1.0;
        formBody.add(new Box.Filler(new Dimension(0, 0), new Dimension(0, 0), new Dimension(0, 32767)), gbc);

        JScrollPane formScroll = new JScrollPane(formBody);
        formScroll.setBorder(null);
        formScroll.getVerticalScrollBar().setUnitIncrement(16);
        formContainer.add(formScroll, BorderLayout.CENTER);

        p.add(formContainer, BorderLayout.WEST);

        // 3. RIGHT SIDE (Split Pane: Top = Item List, Bottom = Options)
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        split.setResizeWeight(0.55);

        // Top: Item List Panel
        JPanel itemListPanel = new JPanel(new BorderLayout(5, 5));
        itemListPanel.setBorder(BorderFactory.createTitledBorder("Danh sách Item trong Tab (click để điền vào form sửa)"));

        JPanel itemListToolbar = new JPanel(new BorderLayout());
        lblItemCount = new JLabel("Tổng: 0 item");
        lblItemCount.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblItemCount.setBorder(new EmptyBorder(0, 4, 0, 0));

        JPanel orderBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        btnMoveItemUp = new JButton("▲ Lên");
        btnMoveItemDown = new JButton("▼ Xuống");
        btnDuplicateItem = new JButton("Nhân bản");

        btnMoveItemUp.setFocusPainted(false);
        btnMoveItemDown.setFocusPainted(false);
        btnDuplicateItem.setFocusPainted(false);
        btnMoveItemUp.setToolTipText("Đẩy item đang chọn lên 1 vị trí");
        btnMoveItemDown.setToolTipText("Đẩy item đang chọn xuống 1 vị trí");
        btnDuplicateItem.setToolTipText("Tạo bản sao item đang chọn (gồm toàn bộ option)");

        btnMoveItemUp.addActionListener(e -> moveSelectedItem(-1));
        btnMoveItemDown.addActionListener(e -> moveSelectedItem(1));
        btnDuplicateItem.addActionListener(e -> duplicateItem());

        orderBtns.add(btnMoveItemUp);
        orderBtns.add(btnMoveItemDown);
        orderBtns.add(btnDuplicateItem);

        itemListToolbar.add(lblItemCount, BorderLayout.WEST);
        itemListToolbar.add(orderBtns, BorderLayout.EAST);
        itemListPanel.add(itemListToolbar, BorderLayout.NORTH);

        modelItems = new DefaultTableModel(
                new String[] { "#", "ID", "Tên vật phẩm", "Loại bán", "Giá", "Mới", "Bán", "Options" }, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        Color tableGridCol = UIManager.getColor("Table.gridColor");
        if (tableGridCol == null) {
            tableGridCol = dark ? new Color(68, 71, 90) : new Color(225, 228, 232);
        }

        tblItems = new JTable(modelItems);
        tblItems.setRowHeight(26);
        tblItems.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblItems.setGridColor(tableGridCol);
        tblItems.setSelectionBackground(new Color(51, 153, 255));
        tblItems.setSelectionForeground(Color.WHITE);
        tblItems.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer stripedCenterCell = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                if (!isSelected) {
                    Color baseBg = table.getBackground();
                    if (baseBg != null) {
                        if (row % 2 == 1) {
                            int delta = dark ? 11 : -10;
                            c.setBackground(new Color(
                                    Math.max(0, Math.min(255, baseBg.getRed() + delta)),
                                    Math.max(0, Math.min(255, baseBg.getGreen() + delta)),
                                    Math.max(0, Math.min(255, baseBg.getBlue() + delta))));
                        } else {
                            c.setBackground(baseBg);
                        }
                    }
                    c.setForeground(table.getForeground());
                }
                return c;
            }
        };

        if (tblItems.getTableHeader().getDefaultRenderer() instanceof DefaultTableCellRenderer) {
            ((DefaultTableCellRenderer) tblItems.getTableHeader().getDefaultRenderer())
                    .setHorizontalAlignment(SwingConstants.CENTER);
        }

        tblItems.getColumnModel().getColumn(0).setPreferredWidth(35);
        tblItems.getColumnModel().getColumn(0).setMaxWidth(45);

        tblItems.getColumnModel().getColumn(1).setPreferredWidth(55);
        tblItems.getColumnModel().getColumn(1).setMaxWidth(70);

        tblItems.getColumnModel().getColumn(2).setPreferredWidth(210);

        tblItems.getColumnModel().getColumn(3).setPreferredWidth(95);

        tblItems.getColumnModel().getColumn(4).setPreferredWidth(90);

        tblItems.getColumnModel().getColumn(5).setPreferredWidth(45);
        tblItems.getColumnModel().getColumn(5).setMaxWidth(55);

        tblItems.getColumnModel().getColumn(6).setPreferredWidth(45);
        tblItems.getColumnModel().getColumn(6).setMaxWidth(55);

        tblItems.getColumnModel().getColumn(7).setPreferredWidth(60);
        tblItems.getColumnModel().getColumn(7).setMaxWidth(75);

        for (int i = 0; i < tblItems.getColumnCount(); i++) {
            tblItems.getColumnModel().getColumn(i).setCellRenderer(stripedCenterCell);
        }

        tblItems.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || isUpdatingItemSelection) {
                return;
            }
            int viewRow = tblItems.getSelectedRow();
            if (viewRow >= 0 && viewRow < filteredItemIndices.size()) {
                selectItem(filteredItemIndices.get(viewRow));
            }
        });

        itemListPanel.add(new JScrollPane(tblItems), BorderLayout.CENTER);
        split.setTopComponent(itemListPanel);

        // Bottom: Option Section
        optPanel = new JPanel(new BorderLayout(5, 5));
        optPanelBorder = BorderFactory.createTitledBorder("Chỉ số (Item Option) — Chọn một Item ở danh sách trên để chỉnh sửa");
        optPanel.setBorder(optPanelBorder);

        JPanel optControls = new JPanel(new GridBagLayout());
        GridBagConstraints ogbc = new GridBagConstraints();
        ogbc.insets = new Insets(3, 4, 3, 4);
        ogbc.fill = GridBagConstraints.HORIZONTAL;

        txtFindOption = new JTextField();
        txtFindOption.setPreferredSize(new Dimension(130, 28));
        txtFindOption.setToolTipText("Lọc option theo ID hoặc tên");

        cbItemOption = new JComboBox<>();
        cbItemOption.setPreferredSize(new Dimension(250, 28));
        cbItemOption.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof ItemOptionTemplate) {
                    ItemOptionTemplate option = (ItemOptionTemplate) value;
                    setText("[" + option.id + "] " + option.name);
                }
                return this;
            }
        });

        txtOptionParam = new JTextField();
        txtOptionParam.setPreferredSize(new Dimension(80, 28));
        txtOptionParam.setToolTipText("Nhập giá trị chỉ số (số nguyên)");

        ogbc.gridy = 0;
        ogbc.gridx = 0;
        ogbc.weightx = 0;
        optControls.add(new JLabel("Tìm:"), ogbc);

        ogbc.gridx = 1;
        ogbc.weightx = 0.25;
        optControls.add(txtFindOption, ogbc);

        ogbc.gridx = 2;
        ogbc.weightx = 0;
        optControls.add(new JLabel("Option:"), ogbc);

        ogbc.gridx = 3;
        ogbc.weightx = 0.6;
        optControls.add(cbItemOption, ogbc);

        ogbc.gridx = 4;
        ogbc.weightx = 0;
        optControls.add(new JLabel("Param:"), ogbc);

        ogbc.gridx = 5;
        ogbc.weightx = 0.15;
        optControls.add(txtOptionParam, ogbc);

        // Option action row
        JPanel optBtnRow = new JPanel(new BorderLayout(8, 0));
        JPanel optBtnsLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));

        btnAddOpt = new JButton("Thêm option");
        btnEditOpt = new JButton("Cập nhật option");
        btnDelOpt = new JButton("Xóa option");
        btnSaveDb = new JButton("Lưu DB");

        styleBtn(btnAddOpt, new Color(23, 162, 184));
        styleBtn(btnEditOpt, new Color(243, 156, 18));
        styleBtn(btnDelOpt, new Color(220, 53, 69));
        styleBtn(btnSaveDb, new Color(40, 167, 69));

        btnAddOpt.setPreferredSize(new Dimension(112, 28));
        btnEditOpt.setPreferredSize(new Dimension(128, 28));
        btnDelOpt.setPreferredSize(new Dimension(102, 28));
        btnSaveDb.setPreferredSize(new Dimension(82, 28));
        btnSaveDb.setToolTipText("Các thao tác thêm/sửa/xóa đã tự động lưu; bấm để đồng bộ lại DB nếu cần");

        btnAddOpt.addActionListener(e -> addOption());
        btnEditOpt.addActionListener(e -> updateOption());
        btnDelOpt.addActionListener(e -> deleteOption());
        btnSaveDb.addActionListener(e -> saveItemsToDb());

        optBtnsLeft.add(btnAddOpt);
        optBtnsLeft.add(btnEditOpt);
        optBtnsLeft.add(btnDelOpt);
        optBtnsLeft.add(btnSaveDb);

        lblOptionStatus = new JLabel(" ");
        lblOptionStatus.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblOptionStatus.setHorizontalAlignment(SwingConstants.RIGHT);

        optBtnRow.add(optBtnsLeft, BorderLayout.WEST);
        optBtnRow.add(lblOptionStatus, BorderLayout.CENTER);

        ogbc.gridy = 1;
        ogbc.gridx = 0;
        ogbc.gridwidth = 6;
        ogbc.weightx = 1.0;
        optControls.add(optBtnRow, ogbc);

        txtFindOption.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                filterItemOptions();
            }

            public void removeUpdate(DocumentEvent e) {
                filterItemOptions();
            }

            public void changedUpdate(DocumentEvent e) {
                filterItemOptions();
            }
        });

        modelOptions = new DefaultTableModel(new String[] { "ID", "Tên chỉ số (Option)", "Giá trị (Param)" }, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        tblOptions = new JTable(modelOptions);
        tblOptions.setRowHeight(25);
        tblOptions.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblOptions.setGridColor(tableGridCol);
        tblOptions.setSelectionBackground(new Color(51, 153, 255));
        tblOptions.setSelectionForeground(Color.WHITE);
        tblOptions.getTableHeader().setReorderingAllowed(false);

        if (tblOptions.getTableHeader().getDefaultRenderer() instanceof DefaultTableCellRenderer) {
            ((DefaultTableCellRenderer) tblOptions.getTableHeader().getDefaultRenderer())
                    .setHorizontalAlignment(SwingConstants.CENTER);
        }

        tblOptions.getColumnModel().getColumn(0).setPreferredWidth(60);
        tblOptions.getColumnModel().getColumn(0).setMaxWidth(75);
        tblOptions.getColumnModel().getColumn(1).setPreferredWidth(300);
        tblOptions.getColumnModel().getColumn(2).setPreferredWidth(100);
        for (int i = 0; i < tblOptions.getColumnCount(); i++) {
            tblOptions.getColumnModel().getColumn(i).setCellRenderer(stripedCenterCell);
        }

        tblOptions.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || isUpdatingOptionSelection) {
                return;
            }
            int row = tblOptions.getSelectedRow();
            if (row >= 0 && selectedItemIdx >= 0 && selectedItemIdx < currentDisplayItems.size()) {
                List<DisplayItem.ItemOptionDisplay> opts = currentDisplayItems.get(selectedItemIdx).options;
                if (row < opts.size()) {
                    DisplayItem.ItemOptionDisplay opt = opts.get(row);
                    txtOptionParam.setText(String.valueOf(opt.param));
                    selectOptionTemplateInCombo(opt.id, opt.name);
                }
            }
            updateOptionControlsState();
        });

        optPanel.add(optControls, BorderLayout.NORTH);
        optPanel.add(new JScrollPane(tblOptions), BorderLayout.CENTER);

        split.setBottomComponent(optPanel);
        split.setDividerLocation(340);

        p.add(split, BorderLayout.CENTER);

        updateItemFormMode();
        updateOptionControlsState();
        return p;
    }

    private void filterItemTemplates() {
        int count = filterTemplateCombo(cbItemTemplate, txtFindItem.getText());
        if (lblFindItemCount != null) {
            lblFindItemCount.setText("(" + count + " vật phẩm)");
        }
    }

    private void filterIconSpecTemplates() {
        filterTemplateCombo(cbIconSpec, txtFindIconSpec.getText());
    }

    private int filterTemplateCombo(JComboBox<ItemTemplate> combo, String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
        ItemTemplate selected = (ItemTemplate) combo.getSelectedItem();
        DefaultComboBoxModel<ItemTemplate> model = new DefaultComboBoxModel<>();
        List<ItemTemplate> exactIdMatches = new ArrayList<>();
        List<ItemTemplate> otherMatches = new ArrayList<>();

        for (ItemTemplate tpl : allItemTemplates) {
            String idStr = String.valueOf(tpl.id);
            String nameLower = tpl.name != null ? tpl.name.toLowerCase(Locale.ROOT) : "";
            if (query.isEmpty()) {
                otherMatches.add(tpl);
            } else if (idStr.equals(query)) {
                exactIdMatches.add(tpl);
            } else if (idStr.contains(query) || nameLower.contains(query)) {
                otherMatches.add(tpl);
            }
        }

        for (ItemTemplate tpl : exactIdMatches) {
            model.addElement(tpl);
        }
        for (ItemTemplate tpl : otherMatches) {
            model.addElement(tpl);
        }

        if (selected != null) {
            for (int i = 0; i < model.getSize(); i++) {
                if (model.getElementAt(i).id == selected.id) {
                    model.setSelectedItem(model.getElementAt(i));
                    break;
                }
            }
        }
        combo.setModel(model);
        return model.getSize();
    }

    private void selectItemTemplateInCombo(JComboBox<ItemTemplate> combo, JTextField searchField, int targetId, String fallbackName) {
        if (searchField != null && !searchField.getText().isEmpty()) {
            searchField.setText("");
        } else if (combo.getItemCount() == 0 && !allItemTemplates.isEmpty()) {
            filterTemplateCombo(combo, "");
        }

        for (int i = 0; i < combo.getItemCount(); i++) {
            ItemTemplate item = combo.getItemAt(i);
            if (item != null && item.id == targetId) {
                combo.setSelectedIndex(i);
                return;
            }
        }

        String name = (fallbackName != null && !fallbackName.isEmpty()) ? fallbackName : dao.getItemName(targetId);
        ItemTemplate fallback = new ItemTemplate(targetId, name);
        combo.addItem(fallback);
        combo.setSelectedItem(fallback);
    }

    private void selectOptionTemplateInCombo(int targetId, String fallbackName) {
        if (!txtFindOption.getText().isEmpty()) {
            txtFindOption.setText("");
        }
        for (int i = 0; i < cbItemOption.getItemCount(); i++) {
            ItemOptionTemplate opt = cbItemOption.getItemAt(i);
            if (opt != null && opt.id == targetId) {
                cbItemOption.setSelectedIndex(i);
                return;
            }
        }
        String name = (fallbackName != null && !fallbackName.isEmpty()) ? fallbackName : dao.getOptionName(targetId);
        ItemOptionTemplate fallback = new ItemOptionTemplate(targetId, name);
        cbItemOption.addItem(fallback);
        cbItemOption.setSelectedItem(fallback);
    }

    private void filterItemOptions() {
        String query = txtFindOption.getText().trim().toLowerCase(Locale.ROOT);
        ItemOptionTemplate selected = (ItemOptionTemplate) cbItemOption.getSelectedItem();
        DefaultComboBoxModel<ItemOptionTemplate> model = new DefaultComboBoxModel<>();
        List<ItemOptionTemplate> exactIdMatches = new ArrayList<>();
        List<ItemOptionTemplate> otherMatches = new ArrayList<>();

        for (ItemOptionTemplate option : itemOptionTemplates) {
            String idStr = String.valueOf(option.id);
            String nameLower = option.name != null ? option.name.toLowerCase(Locale.ROOT) : "";
            if (query.isEmpty()) {
                otherMatches.add(option);
            } else if (idStr.equals(query)) {
                exactIdMatches.add(option);
            } else if (idStr.contains(query) || nameLower.contains(query)) {
                otherMatches.add(option);
            }
        }

        for (ItemOptionTemplate opt : exactIdMatches) {
            model.addElement(opt);
        }
        for (ItemOptionTemplate opt : otherMatches) {
            model.addElement(opt);
        }

        if (selected != null) {
            for (int i = 0; i < model.getSize(); i++) {
                if (model.getElementAt(i).id == selected.id) {
                    model.setSelectedItem(model.getElementAt(i));
                    break;
                }
            }
        }
        cbItemOption.setModel(model);
    }

    private void loadTabsForItemShop() {
        Shop s = (Shop) cbItemShopList.getSelectedItem();
        if (s == null)
            return;
        cbItemTabList.removeAllItems();
        List<TabShop> tabs = dao.getTabsByShopId(s.id);
        for (TabShop t : tabs)
            cbItemTabList.addItem(t);

        if (tabs.isEmpty()) {
            currentDisplayItems = new ArrayList<>();
            currentRawItems = new ArrayList<>();
            refreshItemTable();
            resetItemFormForNew();
        }

        // Update input state based on shop type
        updateInputStateByShopType();
    }

    private void loadItemsForTab() {
        TabShop t = (TabShop) cbItemTabList.getSelectedItem();
        if (t == null) {
            currentDisplayItems = new ArrayList<>();
            currentRawItems = new ArrayList<>();
            refreshItemTable();
            resetItemFormForNew();
            return;
        }

        ShopManagerDAO.ItemResult res = dao.getItemDataAndDisplayByTabId(t.id);
        currentDisplayItems = res.displayItems != null ? res.displayItems : new ArrayList<>();
        currentRawItems = res.rawItems != null ? res.rawItems : new ArrayList<>();

        selectedItemIdx = -1;
        refreshItemTable();
        resetItemFormForNew();
    }

    private void refreshItemTable() {
        isUpdatingItemSelection = true;
        try {
            modelItems.setRowCount(0);
            filteredItemIndices.clear();
            String filter = txtFilterTabItems != null ? txtFilterTabItems.getText().trim().toLowerCase(Locale.ROOT) : "";
            NumberFormat nf = NumberFormat.getIntegerInstance(Locale.US);

            int viewRowToSelect = -1;
            for (int i = 0; i < currentDisplayItems.size(); i++) {
                DisplayItem d = currentDisplayItems.get(i);
                ItemData raw = i < currentRawItems.size() ? currentRawItems.get(i) : null;

                if (!filter.isEmpty()) {
                    boolean matchId = String.valueOf(d.id).contains(filter);
                    boolean matchName = d.name != null && d.name.toLowerCase(Locale.ROOT).contains(filter);
                    if (!matchId && !matchName) {
                        continue;
                    }
                }

                filteredItemIndices.add(i);
                if (i == selectedItemIdx) {
                    viewRowToSelect = filteredItemIndices.size() - 1;
                }

                String newCol = (raw != null && raw.is_new) ? "Mới" : "";
                String sellCol = (raw == null || raw.is_sell) ? "Có" : "Ẩn";
                int optCount = d.options != null ? d.options.size() : 0;

                modelItems.addRow(new Object[] {
                        i + 1,
                        d.id,
                        d.name,
                        d.sellTypeName,
                        nf.format(d.cost),
                        newCol,
                        sellCol,
                        optCount
                });
            }

            if (lblItemCount != null) {
                if (filter.isEmpty()) {
                    lblItemCount.setText("Tổng: " + currentDisplayItems.size() + " item");
                } else {
                    lblItemCount.setText("Hiển thị: " + filteredItemIndices.size() + " / " + currentDisplayItems.size() + " item");
                }
            }

            if (viewRowToSelect >= 0) {
                tblItems.setRowSelectionInterval(viewRowToSelect, viewRowToSelect);
            } else {
                tblItems.clearSelection();
            }
        } finally {
            isUpdatingItemSelection = false;
        }
        updateItemFormMode();
    }

    private boolean isDarkTheme() {
        Color bg = UIManager.getColor("Panel.background");
        if (bg == null) {
            return false;
        }
        double luminance = 0.299 * bg.getRed() + 0.587 * bg.getGreen() + 0.114 * bg.getBlue();
        return luminance < 128;
    }

    private void updateItemFormMode() {
        boolean hasSelection = selectedItemIdx >= 0 && selectedItemIdx < currentDisplayItems.size();
        boolean isFiltering = txtFilterTabItems != null && !txtFilterTabItems.getText().trim().isEmpty();
        boolean dark = isDarkTheme();

        if (hasSelection) {
            DisplayItem d = currentDisplayItems.get(selectedItemIdx);
            pnlItemModeBanner.setBackground(dark ? new Color(74, 52, 28) : new Color(255, 243, 224));
            pnlItemModeBanner.setBorder(new CompoundBorder(
                    new LineBorder(dark ? new Color(217, 130, 43) : new Color(255, 183, 77), 1, true),
                    new EmptyBorder(7, 10, 7, 8)));
            lblItemMode.setForeground(dark ? new Color(255, 204, 128) : new Color(230, 81, 0));
            lblItemMode.setText("Đang sửa #" + (selectedItemIdx + 1) + ": [" + d.id + "] " + d.name);
            lblItemMode.setToolTipText(lblItemMode.getText());
            btnResetItemForm.setText("Bỏ chọn / Thêm mới");

            optPanelBorder.setTitle("Chỉ số (Item Option) — Đang chọn: [" + d.id + "] " + d.name);
        } else {
            pnlItemModeBanner.setBackground(dark ? new Color(30, 62, 46) : new Color(232, 245, 233));
            pnlItemModeBanner.setBorder(new CompoundBorder(
                    new LineBorder(dark ? new Color(56, 142, 60) : new Color(165, 214, 167), 1, true),
                    new EmptyBorder(7, 10, 7, 8)));
            lblItemMode.setForeground(dark ? new Color(129, 230, 160) : new Color(27, 94, 32));
            lblItemMode.setText("Chế độ: THÊM ITEM MỚI");
            lblItemMode.setToolTipText("Điền thông tin bên dưới và bấm Thêm mới");
            btnResetItemForm.setText("Làm mới form");

            optPanelBorder.setTitle("Chỉ số (Item Option) — Chọn một Item ở danh sách trên để chỉnh sửa");
        }

        if (optPanel != null) {
            optPanel.repaint();
        }
        if (btnEditItem != null) {
            btnEditItem.setEnabled(hasSelection);
            btnDelItem.setEnabled(hasSelection);
            btnDuplicateItem.setEnabled(hasSelection);
            btnMoveItemUp.setEnabled(hasSelection && !isFiltering && selectedItemIdx > 0);
            btnMoveItemDown.setEnabled(hasSelection && !isFiltering && selectedItemIdx < currentRawItems.size() - 1);
        }
    }

    private void updateOptionControlsState() {
        boolean hasItem = selectedItemIdx >= 0 && selectedItemIdx < currentRawItems.size();
        boolean hasOpt = hasItem && tblOptions.getSelectedRow() >= 0;

        if (txtFindOption != null) {
            txtFindOption.setEnabled(hasItem);
            cbItemOption.setEnabled(hasItem);
            txtOptionParam.setEnabled(hasItem);
            btnAddOpt.setEnabled(hasItem);
            btnEditOpt.setEnabled(hasOpt);
            btnDelOpt.setEnabled(hasOpt);
            btnSaveDb.setEnabled(cbItemTabList.getSelectedItem() != null);
        }
    }

    private void resetItemFormForNew() {
        isUpdatingItemSelection = true;
        try {
            selectedItemIdx = -1;
            tblItems.clearSelection();
        } finally {
            isUpdatingItemSelection = false;
        }

        if (!txtFindItem.getText().isEmpty()) {
            txtFindItem.setText("");
        }
        if (cbItemTemplate.getItemCount() > 0) {
            cbItemTemplate.setSelectedIndex(0);
        }
        txtItemCost.setText("0");
        chkNewItem.setSelected(false);
        chkSellItem.setSelected(true);
        if (!txtFindIconSpec.getText().isEmpty()) {
            txtFindIconSpec.setText("");
        }
        cbIconSpec.setSelectedIndex(-1);

        modelOptions.setRowCount(0);
        txtOptionParam.setText("");
        lblOptionStatus.setText(" ");

        updateInputStateByShopType();
        updateItemFormMode();
        updateOptionControlsState();
    }

    private void updateIconSpecInputState() {
        Shop s = (Shop) cbItemShopList.getSelectedItem();
        TypeSell ts = (TypeSell) cbItemSellType.getSelectedItem();

        if (lblClanPointHint != null) {
            lblClanPointHint.setVisible(ts != null && isClanPointSell(ts.id));
        }

        if (dao.getDbType() == DbConfig.DB_NRO_ARN) {
            // NRO_ARN: Chỉ hiện mục tìm/chọn item đơn giá khi type_sell == 6 (SPECIFIC_ITEM)
            boolean isSpecificItem = (ts != null && ts.id == 6);
            setIconSpecVisible(isSpecificItem);
            setIconSpecEnabled(isSpecificItem);
        } else {
            // Tomahawk logic cũ
            if (s != null && s.typeShop == 0) {
                // type_shop = 0: ẩn hoàn toàn
                setIconSpecVisible(false);
            } else if (s != null && s.typeShop == 3) {
                // type_shop = 3: hiện và enable
                setIconSpecVisible(true);
                setIconSpecEnabled(true);
            } else {
                // Các trường hợp khác: hiện và dựa vào type_sell = 2
                setIconSpecVisible(true);
                boolean enable = (ts != null && ts.id == 2);
                setIconSpecEnabled(enable);
            }
        }
    }

    private void setIconSpecVisible(boolean visible) {
        if (pnlIconSpecSection != null) {
            pnlIconSpecSection.setVisible(visible);
        }
    }

    private void setIconSpecEnabled(boolean enabled) {
        txtFindIconSpec.setEnabled(enabled);
        cbIconSpec.setEnabled(enabled);
    }

    private void updateInputStateByShopType() {
        Shop s = (Shop) cbItemShopList.getSelectedItem();
        if (s == null)
            return;

        if (s.typeShop == 3) {
            if (dao.getDbType() == DbConfig.DB_NRO_ARN) {
                // NRO_ARN: cho phép chọn type_sell tự do
                cbItemSellType.setEnabled(true);
                updateIconSpecInputState();
            } else {
                // Tomahawk: disable type_sell, hiện icon_spec
                cbItemSellType.setEnabled(false);
                setIconSpecVisible(true);
                setIconSpecEnabled(true);
            }
        } else {
            cbItemSellType.setEnabled(true);
            if (s.typeShop == 0 && dao.getDbType() != DbConfig.DB_NRO_ARN) {
                setIconSpecVisible(false);
            } else {
                updateIconSpecInputState();
            }
        }
    }

    private void selectItem(int realIdx) {
        if (realIdx < 0 || realIdx >= currentDisplayItems.size() || realIdx >= currentRawItems.size())
            return;
        selectedItemIdx = realIdx;

        DisplayItem d = currentDisplayItems.get(realIdx);
        ItemData raw = currentRawItems.get(realIdx);

        // 1. Fill đúng Item Template vào combobox
        selectItemTemplateInCombo(cbItemTemplate, txtFindItem, raw.temp_id, d.name);

        // 2. Fill giá bán & checkbox
        txtItemCost.setText(String.valueOf(raw.cost));
        chkNewItem.setSelected(raw.is_new);
        chkSellItem.setSelected(raw.is_sell);

        // 3. Fill loại bán (type_sell)
        for (int i = 0; i < cbItemSellType.getItemCount(); i++) {
            TypeSell ts = cbItemSellType.getItemAt(i);
            if (ts.id == raw.type_sell) {
                cbItemSellType.setSelectedIndex(i);
                break;
            }
        }

        // Cập nhật ẩn/hiện khung đơn giá theo loại bán vừa chọn
        updateIconSpecInputState();

        // 4. Fill item_spec (đơn giá đặc biệt) vào cbIconSpec
        if (raw.item_spec > 0 && !isClanPointSell(raw.type_sell)) {
            selectItemTemplateInCombo(cbIconSpec, txtFindIconSpec, raw.item_spec, dao.getItemName(raw.item_spec));
        } else {
            if (!txtFindIconSpec.getText().isEmpty()) {
                txtFindIconSpec.setText("");
            }
            cbIconSpec.setSelectedIndex(-1);
        }

        // 5. Cập nhật bảng option & trạng thái UI
        txtOptionParam.setText("");
        lblOptionStatus.setText(" ");
        refreshOptionTable();
        updateItemFormMode();
        updateOptionControlsState();
    }

    private void selectItemRowByRealIndex(int realIdx) {
        int viewRow = filteredItemIndices.indexOf(realIdx);
        if (viewRow >= 0 && viewRow < tblItems.getRowCount()) {
            isUpdatingItemSelection = true;
            try {
                tblItems.setRowSelectionInterval(viewRow, viewRow);
                tblItems.scrollRectToVisible(tblItems.getCellRect(viewRow, 0, true));
            } finally {
                isUpdatingItemSelection = false;
            }
            selectItem(realIdx);
        }
    }

    private void refreshOptionTable() {
        isUpdatingOptionSelection = true;
        try {
            modelOptions.setRowCount(0);
            if (selectedItemIdx < 0 || selectedItemIdx >= currentDisplayItems.size())
                return;
            for (DisplayItem.ItemOptionDisplay opt : currentDisplayItems.get(selectedItemIdx).options) {
                modelOptions.addRow(new Object[] { opt.id, opt.name, opt.param });
            }
        } finally {
            isUpdatingOptionSelection = false;
        }
        updateOptionControlsState();
    }

    private boolean isClanPointSell(int typeSell) {
        return dao.getDbType() == DbConfig.DB_NRO_ARN && typeSell == 4;
    }

    private int getItemSpec(int typeSell) {
        if (isClanPointSell(typeSell)) {
            return 7223;
        }
        ItemTemplate specTpl = (ItemTemplate) cbIconSpec.getSelectedItem();
        return specTpl != null && pnlIconSpecSection.isVisible() && cbIconSpec.isEnabled() ? specTpl.id : 0;
    }

    private Integer parseCostInput() {
        String text = txtItemCost.getText().trim();
        if (text.isEmpty()) {
            return 0;
        }
        try {
            int cost = Integer.parseInt(text);
            if (cost < 0) {
                showItemStatus("Giá bán không được nhỏ hơn 0!", true);
                return null;
            }
            return cost;
        } catch (NumberFormatException e) {
            showItemStatus("Giá bán phải là số nguyên hợp lệ!", true);
            return null;
        }
    }

    private void showItemStatus(String message, boolean isError) {
        boolean dark = isDarkTheme();
        lblItemStatus.setText(message);
        lblItemStatus.setForeground(isError
                ? (dark ? new Color(255, 110, 110) : new Color(200, 35, 51))
                : (dark ? new Color(105, 225, 130) : new Color(0, 153, 51)));
    }

    private void showOptionStatus(String message, boolean isError) {
        boolean dark = isDarkTheme();
        lblOptionStatus.setText(message);
        lblOptionStatus.setForeground(isError
                ? (dark ? new Color(255, 110, 110) : new Color(200, 35, 51))
                : (dark ? new Color(105, 225, 130) : new Color(0, 153, 51)));
    }

    private int resolveTypeSell() {
        Shop shop = (Shop) cbItemShopList.getSelectedItem();
        TypeSell selectedTs = (TypeSell) cbItemSellType.getSelectedItem();
        if (shop != null && shop.typeShop == 3 && dao.getDbType() != DbConfig.DB_NRO_ARN) {
            return 0;
        }
        return selectedTs != null ? selectedTs.id : 0;
    }

    private void addItem() {
        TabShop t = (TabShop) cbItemTabList.getSelectedItem();
        if (t == null) {
            showItemStatus("Chưa chọn Tab shop!", true);
            return;
        }
        ItemTemplate tpl = (ItemTemplate) cbItemTemplate.getSelectedItem();
        if (tpl == null) {
            showItemStatus("Vui lòng chọn vật phẩm!", true);
            return;
        }
        Integer cost = parseCostInput();
        if (cost == null) {
            return;
        }

        try {
            TypeSell selectedTs = (TypeSell) cbItemSellType.getSelectedItem();
            int typeSell = resolveTypeSell();

            ItemData raw = new ItemData();
            raw.temp_id = tpl.id;
            raw.cost = cost;
            raw.type_sell = typeSell;
            raw.is_new = chkNewItem.isSelected();
            raw.is_sell = chkSellItem.isSelected();
            // NRO_ARN persists item_spec in the icon_spec column.
            raw.item_spec = getItemSpec(raw.type_sell);

            DisplayItem disp = new DisplayItem();
            disp.id = tpl.id;
            disp.name = tpl.name;
            disp.cost = cost;
            disp.sellType = typeSell;
            disp.sellTypeName = selectedTs != null ? selectedTs.name : String.valueOf(typeSell);

            currentRawItems.add(raw);
            currentDisplayItems.add(disp);

            dao.updateItemsJson(t.id, currentRawItems);
            showItemStatus("Đã thêm item [" + tpl.id + "] " + tpl.name + "!", false);

            if (!txtFilterTabItems.getText().trim().isEmpty()) {
                txtFilterTabItems.setText("");
            }
            final int targetIdx = currentDisplayItems.size() - 1;
            selectedItemIdx = targetIdx;
            refreshItemTable();
            SwingUtilities.invokeLater(() -> selectItemRowByRealIndex(targetIdx));
        } catch (Exception e) {
            e.printStackTrace();
            showItemStatus("Thêm item thất bại: " + e.getMessage(), true);
        }
    }

    private void editItem() {
        TabShop t = (TabShop) cbItemTabList.getSelectedItem();
        if (selectedItemIdx < 0 || selectedItemIdx >= currentRawItems.size() || t == null) {
            showItemStatus("Chưa chọn item trong danh sách để sửa!", true);
            return;
        }
        ItemTemplate tpl = (ItemTemplate) cbItemTemplate.getSelectedItem();
        if (tpl == null) {
            showItemStatus("Vui lòng chọn vật phẩm hợp lệ!", true);
            return;
        }
        Integer cost = parseCostInput();
        if (cost == null) {
            return;
        }

        try {
            ItemData raw = currentRawItems.get(selectedItemIdx);
            TypeSell selectedTs = (TypeSell) cbItemSellType.getSelectedItem();
            int typeSell = resolveTypeSell();

            raw.temp_id = tpl.id;
            raw.cost = cost;
            raw.type_sell = typeSell;
            raw.is_new = chkNewItem.isSelected();
            raw.is_sell = chkSellItem.isSelected();
            raw.item_spec = getItemSpec(raw.type_sell);

            DisplayItem disp = currentDisplayItems.get(selectedItemIdx);
            disp.id = raw.temp_id;
            disp.name = tpl.name;
            disp.cost = raw.cost;
            disp.sellType = raw.type_sell;
            disp.sellTypeName = selectedTs != null ? selectedTs.name : String.valueOf(raw.type_sell);

            dao.updateItemsJson(t.id, currentRawItems);
            showItemStatus("Đã lưu chỉnh sửa item [" + tpl.id + "] " + tpl.name + "!", false);

            final int targetIdx = selectedItemIdx;
            refreshItemTable();
            SwingUtilities.invokeLater(() -> selectItemRowByRealIndex(targetIdx));
        } catch (Exception e) {
            e.printStackTrace();
            showItemStatus("Lưu sửa thất bại: " + e.getMessage(), true);
        }
    }

    private void deleteItem() {
        TabShop t = (TabShop) cbItemTabList.getSelectedItem();
        if (selectedItemIdx < 0 || selectedItemIdx >= currentRawItems.size() || t == null) {
            showItemStatus("Chưa chọn item để xóa!", true);
            return;
        }

        DisplayItem d = currentDisplayItems.get(selectedItemIdx);
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc muốn xóa item [" + d.id + "] " + d.name + " khỏi tab này?",
                "Xác nhận xóa item",
                JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                currentRawItems.remove(selectedItemIdx);
                currentDisplayItems.remove(selectedItemIdx);

                dao.updateItemsJson(t.id, currentRawItems);
                showItemStatus("Đã xóa item [" + d.id + "] " + d.name + "!", false);

                selectedItemIdx = -1;
                refreshItemTable();
                resetItemFormForNew();
            } catch (Exception e) {
                e.printStackTrace();
                showItemStatus("Xóa item thất bại!", true);
            }
        }
    }

    private void duplicateItem() {
        TabShop t = (TabShop) cbItemTabList.getSelectedItem();
        if (selectedItemIdx < 0 || selectedItemIdx >= currentRawItems.size() || t == null) {
            return;
        }
        try {
            ItemData srcRaw = currentRawItems.get(selectedItemIdx);
            DisplayItem srcDisp = currentDisplayItems.get(selectedItemIdx);

            ItemData copyRaw = new ItemData();
            copyRaw.temp_id = srcRaw.temp_id;
            copyRaw.cost = srcRaw.cost;
            copyRaw.type_sell = srcRaw.type_sell;
            copyRaw.is_new = srcRaw.is_new;
            copyRaw.is_sell = srcRaw.is_sell;
            copyRaw.item_spec = srcRaw.item_spec;
            for (ItemOption opt : srcRaw.options) {
                copyRaw.options.add(new ItemOption(opt.id, opt.param));
            }

            DisplayItem copyDisp = new DisplayItem();
            copyDisp.id = srcDisp.id;
            copyDisp.name = srcDisp.name;
            copyDisp.cost = srcDisp.cost;
            copyDisp.sellType = srcDisp.sellType;
            copyDisp.sellTypeName = srcDisp.sellTypeName;
            for (DisplayItem.ItemOptionDisplay opt : srcDisp.options) {
                copyDisp.options.add(new DisplayItem.ItemOptionDisplay(opt.id, opt.name, opt.param));
            }

            int insertIdx = selectedItemIdx + 1;
            currentRawItems.add(insertIdx, copyRaw);
            currentDisplayItems.add(insertIdx, copyDisp);

            dao.updateItemsJson(t.id, currentRawItems);
            showItemStatus("Đã nhân bản item [" + copyDisp.id + "] " + copyDisp.name + "!", false);

            selectedItemIdx = insertIdx;
            refreshItemTable();
            SwingUtilities.invokeLater(() -> selectItemRowByRealIndex(insertIdx));
        } catch (Exception e) {
            e.printStackTrace();
            showItemStatus("Nhân bản item thất bại!", true);
        }
    }

    private void moveSelectedItem(int delta) {
        TabShop t = (TabShop) cbItemTabList.getSelectedItem();
        if (t == null || selectedItemIdx < 0 || !txtFilterTabItems.getText().trim().isEmpty()) {
            return;
        }
        int targetIdx = selectedItemIdx + delta;
        if (targetIdx < 0 || targetIdx >= currentRawItems.size()) {
            return;
        }
        try {
            ItemData raw = currentRawItems.remove(selectedItemIdx);
            DisplayItem disp = currentDisplayItems.remove(selectedItemIdx);
            currentRawItems.add(targetIdx, raw);
            currentDisplayItems.add(targetIdx, disp);

            dao.updateItemsJson(t.id, currentRawItems);
            selectedItemIdx = targetIdx;
            refreshItemTable();
            SwingUtilities.invokeLater(() -> selectItemRowByRealIndex(targetIdx));
            showItemStatus("Đã cập nhật thứ tự item!", false);
        } catch (Exception e) {
            e.printStackTrace();
            showItemStatus("Đổi vị trí item thất bại!", true);
        }
    }

    private void syncCurrentTabToDb() {
        TabShop t = (TabShop) cbItemTabList.getSelectedItem();
        if (t != null) {
            for (ItemData item : currentRawItems) {
                if (isClanPointSell(item.type_sell)) {
                    item.item_spec = 7223;
                }
            }
            dao.updateItemsJson(t.id, currentRawItems);
        }
    }

    private void updateSelectedItemOptionCountInTable() {
        int viewRow = filteredItemIndices.indexOf(selectedItemIdx);
        if (viewRow >= 0 && viewRow < modelItems.getRowCount() && selectedItemIdx >= 0
                && selectedItemIdx < currentDisplayItems.size()) {
            modelItems.setValueAt(currentDisplayItems.get(selectedItemIdx).options.size(), viewRow, 7);
        }
    }

    private void addOption() {
        if (selectedItemIdx < 0 || selectedItemIdx >= currentRawItems.size()) {
            showOptionStatus("Hãy chọn 1 item trước!", true);
            return;
        }
        ItemOptionTemplate optTpl = (ItemOptionTemplate) cbItemOption.getSelectedItem();
        if (optTpl == null) {
            showOptionStatus("Chưa chọn loại option!", true);
            return;
        }

        int param = 0;
        String paramText = txtOptionParam.getText().trim();
        if (!paramText.isEmpty()) {
            try {
                param = Integer.parseInt(paramText);
            } catch (NumberFormatException e) {
                showOptionStatus("Param phải là số nguyên!", true);
                return;
            }
        }

        try {
            ItemData raw = currentRawItems.get(selectedItemIdx);
            DisplayItem disp = currentDisplayItems.get(selectedItemIdx);

            for (ItemOption o : raw.options) {
                if (o.id == optTpl.id) {
                    showOptionStatus("Option [" + optTpl.id + "] đã tồn tại trên item này!", true);
                    return;
                }
            }

            raw.options.add(new ItemOption(optTpl.id, param));
            disp.options.add(new DisplayItem.ItemOptionDisplay(optTpl.id, optTpl.name, param));

            syncCurrentTabToDb();
            refreshOptionTable();
            updateSelectedItemOptionCountInTable();

            int newOptRow = modelOptions.getRowCount() - 1;
            if (newOptRow >= 0) {
                tblOptions.setRowSelectionInterval(newOptRow, newOptRow);
            }
            showOptionStatus("Đã thêm & lưu option [" + optTpl.id + "]!", false);
        } catch (Exception e) {
            e.printStackTrace();
            showOptionStatus("Thêm option thất bại!", true);
        }
    }

    private void updateOption() {
        if (selectedItemIdx < 0 || selectedItemIdx >= currentRawItems.size() || tblOptions.getSelectedRow() < 0) {
            showOptionStatus("Hãy chọn 1 option để cập nhật!", true);
            return;
        }
        int optIdx = tblOptions.getSelectedRow();
        ItemOptionTemplate optTpl = (ItemOptionTemplate) cbItemOption.getSelectedItem();
        if (optTpl == null) {
            showOptionStatus("Chưa chọn loại option!", true);
            return;
        }

        int param;
        try {
            param = Integer.parseInt(txtOptionParam.getText().trim());
        } catch (NumberFormatException e) {
            showOptionStatus("Param phải là số nguyên!", true);
            return;
        }

        try {
            ItemData raw = currentRawItems.get(selectedItemIdx);
            DisplayItem disp = currentDisplayItems.get(selectedItemIdx);

            for (int i = 0; i < raw.options.size(); i++) {
                if (i != optIdx && raw.options.get(i).id == optTpl.id) {
                    showOptionStatus("Option [" + optTpl.id + "] đã tồn tại ở dòng khác!", true);
                    return;
                }
            }

            raw.options.get(optIdx).id = optTpl.id;
            raw.options.get(optIdx).param = param;
            disp.options.get(optIdx).id = optTpl.id;
            disp.options.get(optIdx).name = optTpl.name;
            disp.options.get(optIdx).param = param;

            syncCurrentTabToDb();
            refreshOptionTable();
            if (optIdx < modelOptions.getRowCount()) {
                tblOptions.setRowSelectionInterval(optIdx, optIdx);
            }
            showOptionStatus("Đã cập nhật & lưu option!", false);
        } catch (Exception e) {
            e.printStackTrace();
            showOptionStatus("Cập nhật option thất bại!", true);
        }
    }

    private void deleteOption() {
        if (selectedItemIdx < 0 || selectedItemIdx >= currentRawItems.size() || tblOptions.getSelectedRow() < 0) {
            showOptionStatus("Hãy chọn 1 option để xóa!", true);
            return;
        }
        int optIdx = tblOptions.getSelectedRow();

        try {
            ItemData raw = currentRawItems.get(selectedItemIdx);
            DisplayItem disp = currentDisplayItems.get(selectedItemIdx);

            raw.options.remove(optIdx);
            disp.options.remove(optIdx);

            syncCurrentTabToDb();
            refreshOptionTable();
            updateSelectedItemOptionCountInTable();
            txtOptionParam.setText("");
            showOptionStatus("Đã xóa & lưu option!", false);
        } catch (Exception e) {
            e.printStackTrace();
            showOptionStatus("Xóa option thất bại!", true);
        }
    }

    private void saveItemsToDb() {
        TabShop t = (TabShop) cbItemTabList.getSelectedItem();
        if (t != null) {
            syncCurrentTabToDb();
            showOptionStatus("Đã đồng bộ toàn bộ item vào DB!", false);
        }
    }
}
