package com.girlkun.tool.screens.spin_item;

import com.girlkun.tool.shopmanager.models.ItemOptionTemplate;
import com.girlkun.tool.shopmanager.models.ItemTemplate;
import com.girlkun.tool.shopmanager.services.ShopManagerDAO;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Màn hình quản lý Spin Item (bảng `spin_item` dùng cho NPC Gacha / Vòng quay).
 * Tách riêng vùng Chỉnh sửa / Xóa item đang chọn với vùng Thêm mới item.
 */
public class SpinItemScr extends JInternalFrame {

    private final SpinItemDAO dao;
    private final ShopManagerDAO shopDao;
    private boolean dataAvailable;

    // Dữ liệu hiện tại
    private List<SpinItemModel> spinItems = new ArrayList<>();
    private SpinItemModel selectedItem;
    private long totalRatio = 0;

    // Bộ lọc
    private JTextField txtSearch;
    private JButton btnSearch;
    private JButton btnRefresh;

    // Bảng danh sách
    private JTable tblItems;
    private DefaultTableModel modelItems;
    private JLabel lblCount;

    // 2 vùng tách biệt bên phải: Chỉnh sửa item đang chọn & Thêm mới
    private JTabbedPane rightTabs;
    private SpinItemFormPanel editForm;
    private SpinItemFormPanel createForm;

    private JButton btnUpdate;
    private JButton btnDelete;
    private JButton btnAdd;

    // Thanh trạng thái
    private JLabel lblStatus;

    public SpinItemScr() {
        super("Spin Item Manager - Quản lý vật phẩm Vòng Quay (Gacha)", true, true, true, true);
        this.setSize(1380, 880);
        this.setFrameIcon(new ImageIcon("icon.png"));

        this.dao = SpinItemDAO.gI();
        this.shopDao = ShopManagerDAO.gI();

        initComponents();
        loadData();
    }

    private void initComponents() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        mainPanel.add(createFilterPanel(), BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setLeftComponent(createTablePanel());
        splitPane.setRightComponent(createRightTabsPanel());
        splitPane.setDividerLocation(720);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        mainPanel.add(createStatusPanel(), BorderLayout.SOUTH);

        this.add(mainPanel);
    }

    private JPanel createFilterPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Bộ lọc"));

        txtSearch = new JTextField(25);
        txtSearch.addActionListener(e -> search());

        btnSearch = new JButton("Tìm kiếm");
        btnRefresh = new JButton("Làm mới");
        styleBtn(btnSearch, new Color(0, 123, 255));
        styleBtn(btnRefresh, new Color(40, 167, 69));

        btnSearch.addActionListener(e -> search());
        btnRefresh.addActionListener(e -> {
            txtSearch.setText("");
            loadData();
        });

        panel.add(new JLabel("Tìm theo tên / Item ID / ID:"));
        panel.add(txtSearch);
        panel.add(btnSearch);
        panel.add(btnRefresh);

        return panel;
    }

    private JPanel createTablePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Danh sách vật phẩm Spin (spin_item)"));

        String[] columns = { "ID", "Tên hiển thị", "Item (ID)", "SL", "Ratio", "Tỉ lệ (%)", "Options" };
        modelItems = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int col) {
                return switch (col) {
                    case 0, 3, 4 -> Integer.class;
                    default -> String.class;
                };
            }
        };

        tblItems = new JTable(modelItems);
        tblItems.setRowHeight(28);
        tblItems.setGridColor(Color.LIGHT_GRAY);
        tblItems.setSelectionBackground(new Color(51, 153, 255));
        tblItems.setSelectionForeground(Color.WHITE);
        tblItems.setAutoCreateRowSorter(true);

        tblItems.getColumnModel().getColumn(0).setPreferredWidth(45);
        tblItems.getColumnModel().getColumn(1).setPreferredWidth(200);
        tblItems.getColumnModel().getColumn(2).setPreferredWidth(170);
        tblItems.getColumnModel().getColumn(3).setPreferredWidth(45);
        tblItems.getColumnModel().getColumn(4).setPreferredWidth(60);
        tblItems.getColumnModel().getColumn(5).setPreferredWidth(75);
        tblItems.getColumnModel().getColumn(6).setPreferredWidth(70);

        tblItems.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int viewRow = tblItems.getSelectedRow();
                if (viewRow >= 0) {
                    int modelRow = tblItems.convertRowIndexToModel(viewRow);
                    if (modelRow >= 0 && modelRow < spinItems.size()) {
                        selectItem(spinItems.get(modelRow));
                    }
                }
            }
        });

        panel.add(new JScrollPane(tblItems), BorderLayout.CENTER);

        lblCount = new JLabel("Tổng: 0 item | Tổng trọng số: 0");
        lblCount.setBorder(new EmptyBorder(5, 5, 5, 5));
        panel.add(lblCount, BorderLayout.SOUTH);

        return panel;
    }

    private JTabbedPane createRightTabsPanel() {
        rightTabs = new JTabbedPane();
        rightTabs.setFont(new Font("Segoe UI", Font.BOLD, 13));

        // Vùng 1: Thông tin item đang chọn + Cập nhật / Xóa
        JPanel editTab = new JPanel(new BorderLayout(5, 5));
        editTab.setBorder(new EmptyBorder(6, 6, 6, 6));
        editForm = new SpinItemFormPanel(true);
        editForm.setEditableState(false);

        JPanel editActions = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8));
        btnUpdate = new JButton("Cập nhật");
        btnDelete = new JButton("Xóa");
        JButton btnClearSelection = new JButton("Bỏ chọn");
        styleBtn(btnUpdate, new Color(0, 123, 255));
        styleBtn(btnDelete, new Color(220, 53, 69));
        styleBtn(btnClearSelection, new Color(108, 117, 125));

        btnUpdate.addActionListener(e -> updateItem());
        btnDelete.addActionListener(e -> deleteItem());
        btnClearSelection.addActionListener(e -> clearSelection());

        editActions.add(btnUpdate);
        editActions.add(btnDelete);
        editActions.add(btnClearSelection);

        editTab.add(editForm, BorderLayout.CENTER);
        editTab.add(editActions, BorderLayout.SOUTH);

        // Vùng 2: Form thêm mới hoàn toàn tách biệt
        JPanel createTab = new JPanel(new BorderLayout(5, 5));
        createTab.setBorder(new EmptyBorder(6, 6, 6, 6));
        createForm = new SpinItemFormPanel(false);

        JPanel createActions = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8));
        btnAdd = new JButton("Thêm mới");
        JButton btnResetCreate = new JButton("Làm mới form");
        styleBtn(btnAdd, new Color(40, 167, 69));
        styleBtn(btnResetCreate, new Color(108, 117, 125));
        btnResetCreate.setPreferredSize(new Dimension(120, 32));

        btnAdd.addActionListener(e -> addItem());
        btnResetCreate.addActionListener(e -> {
            createForm.clear();
            setStatus("Đã làm mới form thêm mới", Color.GRAY);
        });

        createActions.add(btnAdd);
        createActions.add(btnResetCreate);

        createTab.add(createForm, BorderLayout.CENTER);
        createTab.add(createActions, BorderLayout.SOUTH);

        rightTabs.addTab("Chỉnh sửa item đang chọn", editTab);
        rightTabs.addTab("Thêm mới Spin Item", createTab);

        updateActionButtonsState();
        return rightTabs;
    }

    private JPanel createStatusPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        lblStatus = new JLabel("Sẵn sàng");
        lblStatus.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        panel.add(lblStatus);
        return panel;
    }

    private void updateActionButtonsState() {
        if (btnAdd != null) {
            btnAdd.setEnabled(dataAvailable);
        }
        boolean canEdit = dataAvailable && selectedItem != null;
        if (btnUpdate != null) {
            btnUpdate.setEnabled(canEdit);
        }
        if (btnDelete != null) {
            btnDelete.setEnabled(canEdit);
        }
    }

    private void styleBtn(JButton btn, Color c) {
        btn.setBackground(c);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setPreferredSize(new Dimension(105, 32));
    }

    // === DATA OPERATIONS ===

    private void loadData() {
        loadItems(false);
    }

    private void search() {
        loadItems(true);
    }

    private void loadItems(boolean filtered) {
        String keyword = txtSearch.getText().trim();
        btnRefresh.setEnabled(false);
        btnSearch.setEnabled(false);
        dataAvailable = false;
        updateActionButtonsState();
        setStatus("Đang tải danh sách spin_item...", Color.GRAY);

        new SwingWorker<List<SpinItemModel>, Void>() {
            private String error;

            @Override
            protected List<SpinItemModel> doInBackground() {
                List<SpinItemModel> items = filtered ? dao.search(keyword) : dao.getAll();
                error = dao.getLastError();
                return items;
            }

            @Override
            protected void done() {
                try {
                    List<SpinItemModel> items = get();
                    dataAvailable = (error == null);
                    spinItems = dataAvailable ? items : new ArrayList<>();
                    selectedItem = null;
                    editForm.clear();
                    editForm.setEditableState(false);
                    refreshTable();
                    editForm.updateRatioPercentPreview();
                    createForm.updateRatioPercentPreview();
                    setStatus(dataAvailable ? ("Đã tải " + items.size() + " vật phẩm vòng quay") : error,
                            dataAvailable ? new Color(40, 167, 69) : Color.RED);
                } catch (Exception ex) {
                    dataAvailable = false;
                    spinItems = new ArrayList<>();
                    selectedItem = null;
                    editForm.clear();
                    editForm.setEditableState(false);
                    refreshTable();
                    setStatus("Không tải được spin_item. Kiểm tra kết nối DB rồi bấm Làm mới.", Color.RED);
                } finally {
                    btnRefresh.setEnabled(true);
                    btnSearch.setEnabled(true);
                    updateActionButtonsState();
                }
            }
        }.execute();
    }

    private void refreshTable() {
        modelItems.setRowCount(0);
        totalRatio = 0;
        for (SpinItemModel m : spinItems) {
            if (m.ratio > 0) {
                totalRatio += m.ratio;
            }
        }

        for (SpinItemModel m : spinItems) {
            String itemDisplay = m.templateName.isEmpty()
                    ? String.valueOf(m.itemId)
                    : m.templateName + " (" + m.itemId + ")";
            double percent = totalRatio > 0 ? (m.ratio * 100.0 / totalRatio) : 0.0;
            int optCount = m.parseOptions().size();
            modelItems.addRow(new Object[] {
                    m.id,
                    m.name,
                    itemDisplay,
                    m.quantity,
                    m.ratio,
                    String.format("%.2f%%", percent),
                    optCount + " opt"
            });
        }
        lblCount.setText(String.format("Tổng: %d item | Tổng trọng số: %d", spinItems.size(), totalRatio));
    }

    private void selectItem(SpinItemModel m) {
        selectedItem = m;
        editForm.loadModel(m);
        editForm.setEditableState(true);
        rightTabs.setSelectedIndex(0);
        updateActionButtonsState();
        setStatus("Đang chỉnh sửa: " + m.toString(), new Color(0, 123, 255));
    }

    private void clearSelection() {
        selectedItem = null;
        tblItems.clearSelection();
        editForm.clear();
        editForm.setEditableState(false);
        updateActionButtonsState();
        setStatus("Đã bỏ chọn item", Color.GRAY);
    }

    // === CRUD ===

    private void addItem() {
        if (!dataAvailable) {
            return;
        }
        SpinItemModel m = createForm.buildAndValidate(null);
        if (m == null) {
            return;
        }
        if (dao.add(m)) {
            createForm.clear();
            loadData();
            setStatus("Thêm vật phẩm vòng quay thành công!", new Color(40, 167, 69));
            JOptionPane.showMessageDialog(this, "Thêm mới thành công!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
        } else {
            String err = dao.getLastError() != null ? dao.getLastError() : "Thêm mới thất bại!";
            setStatus(err, Color.RED);
            JOptionPane.showMessageDialog(this, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateItem() {
        if (!dataAvailable || selectedItem == null) {
            showValidationError("Vui lòng chọn một bản ghi trong danh sách để cập nhật!");
            return;
        }
        SpinItemModel m = editForm.buildAndValidate(selectedItem);
        if (m == null) {
            return;
        }
        if (dao.update(m)) {
            int updatedId = m.id;
            loadData();
            setStatus("Cập nhật vật phẩm #" + updatedId + " thành công!", new Color(40, 167, 69));
            JOptionPane.showMessageDialog(this, "Cập nhật thành công!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
        } else {
            String err = dao.getLastError() != null ? dao.getLastError() : "Cập nhật thất bại!";
            setStatus(err, Color.RED);
            JOptionPane.showMessageDialog(this, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteItem() {
        if (!dataAvailable || selectedItem == null) {
            showValidationError("Vui lòng chọn một bản ghi trong danh sách để xóa!");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc muốn xóa vật phẩm vòng quay này?\n" + selectedItem.toString(),
                "Xác nhận xóa", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            if (dao.delete(selectedItem.id)) {
                clearSelection();
                loadData();
                setStatus("Xóa thành công!", new Color(40, 167, 69));
            } else {
                String err = dao.getLastError() != null ? dao.getLastError() : "Xóa thất bại!";
                setStatus(err, Color.RED);
                JOptionPane.showMessageDialog(this, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showValidationError(String msg) {
        setStatus(msg, Color.RED);
        JOptionPane.showMessageDialog(this, msg, "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
    }

    private void setStatus(String msg, Color color) {
        lblStatus.setText(msg);
        lblStatus.setForeground(color);
    }

    /**
     * Form nhập liệu độc lập dùng cho từng vùng (Chỉnh sửa item đang chọn / Thêm mới item).
     */
    private class SpinItemFormPanel extends JPanel {

        private final boolean editMode;
        private boolean updatingOptionsTable = false;

        private JLabel lblRecordId;
        private JTextField txtFindItem;
        private JButton btnSearchItem;
        private JComboBox<ItemTemplate> cbItemTemplate;
        private JTextField txtItemId;
        private JTextField txtName;
        private JTextField txtQuantity;
        private JTextField txtRatio;
        private JLabel lblRatioPercent;

        private JTable tblOptions;
        private DefaultTableModel modelOptions;
        private JLabel lblOptionsInfo;
        private JButton btnFindOpt;
        private JButton btnAddOpt;
        private JButton btnDelOpt;

        SpinItemFormPanel(boolean editMode) {
            super(new BorderLayout());
            this.editMode = editMode;
            initFormUI();
        }

        private void initFormUI() {
            JPanel form = new JPanel(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(4, 6, 4, 6);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.anchor = GridBagConstraints.WEST;

            int row = 0;

            if (editMode) {
                lblRecordId = new JLabel("(Chưa chọn item nào trong danh sách)");
                lblRecordId.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lblRecordId.setForeground(new Color(255, 193, 7));
                addRow(form, gbc, row++, "Đang chọn:", lblRecordId);
                form.add(new JSeparator(), createSepGbc(row++));
            }

            txtFindItem = new JTextField(14);
            txtFindItem.addActionListener(e -> searchItemTemplate());
            btnSearchItem = new JButton("Tìm");
            styleBtn(btnSearchItem, new Color(23, 162, 184));
            btnSearchItem.setPreferredSize(new Dimension(65, 28));
            btnSearchItem.addActionListener(e -> searchItemTemplate());

            JPanel findItemPanel = new JPanel(new BorderLayout(5, 0));
            findItemPanel.add(txtFindItem, BorderLayout.CENTER);
            findItemPanel.add(btnSearchItem, BorderLayout.EAST);
            addRow(form, gbc, row++, "Tìm Item:", findItemPanel);

            cbItemTemplate = new JComboBox<>();
            cbItemTemplate.setPreferredSize(new Dimension(250, 28));
            cbItemTemplate.addActionListener(e -> onItemTemplateSelected());
            addRow(form, gbc, row++, "Chọn Item:", cbItemTemplate);

            form.add(new JSeparator(), createSepGbc(row++));

            txtItemId = new JTextField();
            addRow(form, gbc, row++, "Item ID:", txtItemId);

            txtName = new JTextField();
            addRow(form, gbc, row++, "Tên hiển thị:", txtName);

            txtQuantity = new JTextField("1");
            addRow(form, gbc, row++, "Số lượng:", txtQuantity);

            txtRatio = new JTextField("10");
            lblRatioPercent = new JLabel("≈ 0.00%");
            lblRatioPercent.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lblRatioPercent.setForeground(new Color(40, 167, 69));
            txtRatio.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    updateRatioPercentPreview();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    updateRatioPercentPreview();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    updateRatioPercentPreview();
                }
            });
            JPanel ratioPanel = new JPanel(new BorderLayout(8, 0));
            ratioPanel.add(txtRatio, BorderLayout.CENTER);
            ratioPanel.add(lblRatioPercent, BorderLayout.EAST);
            addRow(form, gbc, row++, "Trọng số (Ratio):", ratioPanel);

            form.add(new JSeparator(), createSepGbc(row++));

            JPanel optionsPanel = createOptionsSection();
            GridBagConstraints optGbc = new GridBagConstraints();
            optGbc.gridx = 0;
            optGbc.gridy = row++;
            optGbc.gridwidth = 2;
            optGbc.weightx = 1.0;
            optGbc.weighty = 1.0;
            optGbc.fill = GridBagConstraints.BOTH;
            optGbc.insets = new Insets(4, 6, 4, 6);
            form.add(optionsPanel, optGbc);

            this.add(new JScrollPane(form), BorderLayout.CENTER);
        }

        private JPanel createOptionsSection() {
            JPanel panel = new JPanel(new BorderLayout(5, 5));
            panel.setBorder(BorderFactory.createTitledBorder("Item Options"));
            panel.setPreferredSize(new Dimension(450, 240));

            JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
            btnFindOpt = new JButton("Tìm Option");
            btnAddOpt = new JButton("+ Thêm dòng");
            btnDelOpt = new JButton("Xóa dòng");
            styleBtn(btnFindOpt, new Color(23, 162, 184));
            styleBtn(btnAddOpt, new Color(40, 167, 69));
            styleBtn(btnDelOpt, new Color(220, 53, 69));
            btnFindOpt.setPreferredSize(new Dimension(105, 28));
            btnAddOpt.setPreferredSize(new Dimension(110, 28));
            btnDelOpt.setPreferredSize(new Dimension(95, 28));

            btnFindOpt.addActionListener(e -> showOptionSearchDialog());
            btnAddOpt.addActionListener(e -> addOptionRow());
            btnDelOpt.addActionListener(e -> deleteOptionRow());

            lblOptionsInfo = new JLabel("0 options");
            lblOptionsInfo.setFont(new Font("Segoe UI", Font.ITALIC, 12));

            toolbar.add(btnFindOpt);
            toolbar.add(btnAddOpt);
            toolbar.add(btnDelOpt);
            toolbar.add(lblOptionsInfo);

            String[] optCols = { "Option ID", "Chỉ số (Param)", "Mô tả tự động" };
            modelOptions = new DefaultTableModel(optCols, 0) {
                @Override
                public boolean isCellEditable(int row, int col) {
                    return col == 0 || col == 1;
                }
            };

            modelOptions.addTableModelListener(e -> {
                if (updatingOptionsTable) {
                    return;
                }
                if (e.getType() == TableModelEvent.UPDATE && e.getColumn() == 0) {
                    int r = e.getFirstRow();
                    if (r >= 0 && r < modelOptions.getRowCount()) {
                        try {
                            int optId = Integer.parseInt(modelOptions.getValueAt(r, 0).toString().trim());
                            String optName = shopDao.getOptionName(optId);
                            updatingOptionsTable = true;
                            modelOptions.setValueAt(optName, r, 2);
                        } catch (Exception ignored) {
                            updatingOptionsTable = true;
                            modelOptions.setValueAt("?", r, 2);
                        } finally {
                            updatingOptionsTable = false;
                        }
                    }
                }
                updateOptionsInfo();
            });

            tblOptions = new JTable(modelOptions);
            tblOptions.setRowHeight(25);
            tblOptions.getColumnModel().getColumn(0).setPreferredWidth(80);
            tblOptions.getColumnModel().getColumn(1).setPreferredWidth(100);
            tblOptions.getColumnModel().getColumn(2).setPreferredWidth(240);

            panel.add(toolbar, BorderLayout.NORTH);
            panel.add(new JScrollPane(tblOptions), BorderLayout.CENTER);
            return panel;
        }

        private void addRow(JPanel p, GridBagConstraints gbc, int row, String label, Component cmp) {
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.gridwidth = 1;
            gbc.weightx = 0;
            p.add(new JLabel(label), gbc);
            gbc.gridx = 1;
            gbc.weightx = 1;
            p.add(cmp, gbc);
        }

        private GridBagConstraints createSepGbc(int row) {
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.gridwidth = 2;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.insets = new Insets(8, 6, 8, 6);
            return gbc;
        }

        void setEditableState(boolean enabled) {
            txtFindItem.setEnabled(enabled);
            btnSearchItem.setEnabled(enabled);
            cbItemTemplate.setEnabled(enabled);
            txtItemId.setEnabled(enabled);
            txtName.setEnabled(enabled);
            txtQuantity.setEnabled(enabled);
            txtRatio.setEnabled(enabled);
            tblOptions.setEnabled(enabled);
            btnFindOpt.setEnabled(enabled);
            btnAddOpt.setEnabled(enabled);
            btnDelOpt.setEnabled(enabled);
        }

        void loadModel(SpinItemModel m) {
            if (lblRecordId != null) {
                lblRecordId.setText("#" + m.id + " — " + m.name);
                lblRecordId.setForeground(new Color(40, 167, 69));
            }
            txtItemId.setText(String.valueOf(m.itemId));
            txtName.setText(m.name == null ? "" : m.name);
            txtQuantity.setText(String.valueOf(m.quantity));
            txtRatio.setText(String.valueOf(m.ratio));
            loadOptionsIntoTable(m.itemOptions);
            updateRatioPercentPreview();
        }

        void clear() {
            if (lblRecordId != null) {
                lblRecordId.setText("(Chưa chọn item nào trong danh sách)");
                lblRecordId.setForeground(new Color(255, 193, 7));
            }
            txtFindItem.setText("");
            cbItemTemplate.removeAllItems();
            txtItemId.setText("");
            txtName.setText("");
            txtQuantity.setText("1");
            txtRatio.setText("10");
            if (tblOptions.isEditing()) {
                tblOptions.getCellEditor().cancelCellEditing();
            }
            modelOptions.setRowCount(0);
            updateOptionsInfo();
            updateRatioPercentPreview();
        }

        void updateRatioPercentPreview() {
            try {
                int val = Integer.parseInt(txtRatio.getText().trim());
                if (val < 0 || val > 1_000_000) {
                    lblRatioPercent.setText("Ngoài [0..1.000.000]");
                    lblRatioPercent.setForeground(Color.RED);
                    return;
                }
                long baseTotal;
                if (editMode && selectedItem != null) {
                    baseTotal = Math.max(0, totalRatio - selectedItem.ratio) + val;
                } else {
                    baseTotal = totalRatio + val;
                }
                if (baseTotal > 0) {
                    double pct = val * 100.0 / baseTotal;
                    lblRatioPercent.setText(String.format("≈ %.2f%%", pct));
                    lblRatioPercent.setForeground(new Color(40, 167, 69));
                } else {
                    lblRatioPercent.setText("≈ 0.00%");
                    lblRatioPercent.setForeground(Color.GRAY);
                }
            } catch (NumberFormatException e) {
                lblRatioPercent.setText("Không hợp lệ");
                lblRatioPercent.setForeground(Color.RED);
            }
        }

        private void searchItemTemplate() {
            String keyword = txtFindItem.getText().trim();
            List<ItemTemplate> items = shopDao.getItemTemplates(keyword);
            cbItemTemplate.removeAllItems();
            for (ItemTemplate it : items) {
                cbItemTemplate.addItem(it);
            }
            if (items.isEmpty()) {
                setStatus("Không tìm thấy item nào trong item_template!", Color.ORANGE);
            } else {
                setStatus("Tìm thấy " + items.size() + " item", new Color(40, 167, 69));
            }
        }

        private void onItemTemplateSelected() {
            ItemTemplate selected = (ItemTemplate) cbItemTemplate.getSelectedItem();
            if (selected == null) {
                return;
            }
            txtItemId.setText(String.valueOf(selected.id));
            if (txtName.getText().trim().isEmpty() || !editMode) {
                txtName.setText(selected.name);
            }
        }

        private void loadOptionsIntoTable(String json) {
            updatingOptionsTable = true;
            try {
                if (tblOptions.isEditing()) {
                    tblOptions.getCellEditor().cancelCellEditing();
                }
                modelOptions.setRowCount(0);
                List<SpinItemModel.ItemOption> options = SpinItemModel.parseOptions(json);
                for (SpinItemModel.ItemOption opt : options) {
                    String optName = shopDao.getOptionName(opt.id);
                    modelOptions.addRow(new Object[] { opt.id, opt.param, optName });
                }
            } finally {
                updatingOptionsTable = false;
            }
            updateOptionsInfo();
        }

        private void addOptionRow() {
            modelOptions.addRow(new Object[] { 0, 0, shopDao.getOptionName(0) });
            updateOptionsInfo();
        }

        private void deleteOptionRow() {
            if (tblOptions.isEditing()) {
                tblOptions.getCellEditor().stopCellEditing();
            }
            int row = tblOptions.getSelectedRow();
            if (row >= 0) {
                modelOptions.removeRow(row);
                updateOptionsInfo();
            } else {
                JOptionPane.showMessageDialog(SpinItemScr.this, "Vui lòng chọn dòng option để xóa!", "Thông báo",
                        JOptionPane.WARNING_MESSAGE);
            }
        }

        private void updateOptionsInfo() {
            if (lblOptionsInfo != null) {
                lblOptionsInfo.setText(modelOptions.getRowCount() + " options");
            }
        }

        private List<SpinItemModel.ItemOption> collectOptions() throws IllegalArgumentException {
            if (tblOptions.isEditing()) {
                tblOptions.getCellEditor().stopCellEditing();
            }
            List<SpinItemModel.ItemOption> list = new ArrayList<>();
            for (int i = 0; i < modelOptions.getRowCount(); i++) {
                try {
                    int id = Integer.parseInt(modelOptions.getValueAt(i, 0).toString().trim());
                    int param = Integer.parseInt(modelOptions.getValueAt(i, 1).toString().trim());
                    if (id < 0) {
                        throw new IllegalArgumentException("Option ID dòng " + (i + 1) + " không được âm.");
                    }
                    list.add(new SpinItemModel.ItemOption(id, param));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Option ID / Param ở dòng " + (i + 1) + " phải là số nguyên.");
                }
            }
            return list;
        }

        SpinItemModel buildAndValidate(SpinItemModel target) {
            SpinItemModel m = new SpinItemModel();
            if (target != null) {
                m.id = target.id;
            }

            try {
                m.itemId = Integer.parseInt(txtItemId.getText().trim());
            } catch (NumberFormatException e) {
                showValidationError("Item ID phải là số nguyên hợp lệ!");
                return null;
            }
            if (m.itemId < 0 || m.itemId > 32767) {
                showValidationError("Item ID phải nằm trong khoảng 0 đến 32767!");
                return null;
            }

            SpinItemDAO.ItemTemplateInfo tplInfo = dao.getItemTemplateInfo(m.itemId);
            if (tplInfo == null) {
                showValidationError("Item ID " + m.itemId + " không tồn tại trong bảng item_template!");
                return null;
            }

            String name = txtName.getText().trim();
            m.name = name.isEmpty() ? tplInfo.name : name;

            try {
                m.quantity = Integer.parseInt(txtQuantity.getText().trim());
            } catch (NumberFormatException e) {
                showValidationError("Số lượng phải là số nguyên!");
                return null;
            }
            if (m.quantity < 1) {
                showValidationError("Số lượng phải >= 1!");
                return null;
            }

            try {
                m.ratio = Integer.parseInt(txtRatio.getText().trim());
            } catch (NumberFormatException e) {
                showValidationError("Trọng số (Ratio) phải là số nguyên (0 đến 1.000.000)!");
                return null;
            }
            if (m.ratio < 0 || m.ratio > 1_000_000) {
                showValidationError("Trọng số (Ratio) phải nằm trong khoảng 0 đến 1.000.000!");
                return null;
            }

            List<SpinItemModel.ItemOption> opts;
            try {
                opts = collectOptions();
            } catch (IllegalArgumentException e) {
                showValidationError(e.getMessage());
                return null;
            }

            List<ItemOptionTemplate> allOptTemplates = shopDao.getItemOptionTemplates();
            if (!allOptTemplates.isEmpty() && !opts.isEmpty()) {
                Set<Integer> validIds = new HashSet<>();
                for (ItemOptionTemplate t : allOptTemplates) {
                    validIds.add(t.id);
                }
                for (SpinItemModel.ItemOption opt : opts) {
                    if (!validIds.contains(opt.id)) {
                        showValidationError("Option ID " + opt.id + " không tồn tại trong item_option_template!");
                        return null;
                    }
                }
            }

            if (SpinItemModel.toNormalizedOptionsJson(opts).length() > 255) {
                showValidationError("Danh sách options vượt quá giới hạn 255 ký tự của GachaService!");
                return null;
            }

            m.itemOptions = SpinItemModel.toOptionsJson(opts);
            return m;
        }

        private void showOptionSearchDialog() {
            JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(SpinItemScr.this), "Tìm kiếm Option",
                    Dialog.ModalityType.APPLICATION_MODAL);
            dialog.setSize(550, 540);
            dialog.setLocationRelativeTo(SpinItemScr.this);

            JPanel mainPanel = new JPanel(new BorderLayout(8, 8));
            mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
            mainPanel.setBackground(new Color(45, 45, 48));

            JPanel searchPanel = new JPanel(new BorderLayout(5, 0));
            searchPanel.setBackground(new Color(45, 45, 48));
            JLabel lblSearch = new JLabel("Tìm kiếm: ");
            lblSearch.setForeground(Color.WHITE);
            JTextField txtSearchOpt = new JTextField();
            txtSearchOpt.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            txtSearchOpt.setPreferredSize(new Dimension(0, 30));
            searchPanel.add(lblSearch, BorderLayout.WEST);
            searchPanel.add(txtSearchOpt, BorderLayout.CENTER);
            mainPanel.add(searchPanel, BorderLayout.NORTH);

            String[] cols = { "ID", "Tên Option" };
            DefaultTableModel modelSearch = new DefaultTableModel(cols, 0) {
                @Override
                public boolean isCellEditable(int row, int col) {
                    return false;
                }
            };
            JTable tblSearch = new JTable(modelSearch);
            tblSearch.setRowHeight(28);
            tblSearch.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            tblSearch.setGridColor(new Color(70, 70, 75));
            tblSearch.setBackground(new Color(60, 60, 65));
            tblSearch.setForeground(Color.WHITE);
            tblSearch.setSelectionBackground(new Color(0, 122, 204));
            tblSearch.setSelectionForeground(Color.WHITE);
            tblSearch.getColumnModel().getColumn(0).setPreferredWidth(60);
            tblSearch.getColumnModel().getColumn(0).setMaxWidth(80);
            tblSearch.getColumnModel().getColumn(1).setPreferredWidth(400);

            tblSearch.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                        boolean hasFocus, int row, int column) {
                    Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                    if (!isSelected) {
                        c.setBackground(row % 2 == 0 ? new Color(60, 60, 65) : new Color(50, 50, 55));
                        c.setForeground(Color.WHITE);
                    }
                    return c;
                }
            });

            List<ItemOptionTemplate> allOptions = shopDao.getItemOptionTemplates();
            for (ItemOptionTemplate opt : allOptions) {
                modelSearch.addRow(new Object[] { opt.id, opt.name });
            }

            txtSearchOpt.addKeyListener(new KeyAdapter() {
                @Override
                public void keyReleased(KeyEvent e) {
                    String filter = txtSearchOpt.getText().toLowerCase();
                    modelSearch.setRowCount(0);
                    for (ItemOptionTemplate opt : allOptions) {
                        if (opt.name.toLowerCase().contains(filter) || String.valueOf(opt.id).contains(filter)) {
                            modelSearch.addRow(new Object[] { opt.id, opt.name });
                        }
                    }
                }
            });

            mainPanel.add(new JScrollPane(tblSearch), BorderLayout.CENTER);

            JPanel bottomPanel = new JPanel(new BorderLayout(10, 5));
            bottomPanel.setBackground(new Color(45, 45, 48));

            JButton btnAddOption = new JButton("Thêm Option đã chọn");
            styleBtn(btnAddOption, new Color(40, 167, 69));
            btnAddOption.setPreferredSize(new Dimension(180, 34));

            Runnable addSelected = () -> {
                int r = tblSearch.getSelectedRow();
                if (r >= 0) {
                    int optId = (int) modelSearch.getValueAt(r, 0);
                    String optName = (String) modelSearch.getValueAt(r, 1);
                    modelOptions.addRow(new Object[] { optId, 0, optName });
                    updateOptionsInfo();
                    setStatus("Đã thêm option: " + optName, new Color(40, 167, 69));
                } else {
                    JOptionPane.showMessageDialog(dialog, "Vui lòng chọn option để thêm!", "Thông báo",
                            JOptionPane.WARNING_MESSAGE);
                }
            };

            btnAddOption.addActionListener(e -> addSelected.run());
            tblSearch.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2) {
                        addSelected.run();
                    }
                }
            });

            JLabel lblInfo = new JLabel("Chọn option rồi nhấn nút hoặc double-click để thêm");
            lblInfo.setFont(new Font("Segoe UI", Font.ITALIC, 11));
            lblInfo.setForeground(new Color(180, 180, 180));

            bottomPanel.add(btnAddOption, BorderLayout.WEST);
            bottomPanel.add(lblInfo, BorderLayout.CENTER);
            mainPanel.add(bottomPanel, BorderLayout.SOUTH);

            dialog.add(mainPanel);
            dialog.setVisible(true);
        }
    }
}
