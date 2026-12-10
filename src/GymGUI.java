import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class GymGUI extends JFrame {
    // ---------- Theme (colors and fonts) ----------
    private static final Color DARK = new Color(0x111111);
    private static final Color ACCENT = new Color(0x1F1F1F);
    private static final Color ACCENT_DARK = new Color(0x4A4A4A);
    private static final Color DEEP = new Color(0x2F2F2F);
    private static final Color BROWN = new Color(0x8A6A4B);
    private static final Color MINT = new Color(0xEFE7DD);
    private static final Color PANEL_DARK = new Color(0x444444);
    private static final Color SOFT = new Color(0xDDDDDD);
    private static final Color DANGER = new Color(0xB91C1C);
    private static final Color DANGER_DARK = new Color(0x991B1B);
    private static final Color BG = new Color(0xF4F1EC);
    private static final Color CARD = Color.WHITE;
    private static final Color LINE = new Color(0xD1D5DB);
    private static final Color STRIPE = new Color(0xFAF8F5);
    private static final Color SELECT = new Color(0xEADFD2);
    private static final Color MUTED = new Color(0x6B7280);
    private static final Font BASE = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font BOLD = BASE.deriveFont(Font.BOLD);

    private static JLabel heading(String text, float size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(BASE.deriveFont(Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    // ---------- Pictures (files in the images folder next to gym.dat) ----------
    private static final java.util.Map<String, Image> PICTURES = new java.util.HashMap<>();

    private static Image picture(String name) {
        if (PICTURES.containsKey(name)) return PICTURES.get(name);
        Image img = null;
        java.util.List<java.io.File> folders = new java.util.ArrayList<>();
        folders.add(new java.io.File("images"));
        folders.add(new java.io.File("src/images"));
        folders.add(new java.io.File("../images"));
        try {
            // also look next to the compiled classes, whichever way the app is started
            java.io.File here = new java.io.File(GymGUI.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            if (here.isFile()) here = here.getParentFile();
            folders.add(new java.io.File(here, "images"));
            folders.add(new java.io.File(here.getParentFile(), "images"));
            folders.add(new java.io.File(here.getParentFile(), "src/images"));
        } catch (Exception ignored) {
            // use the plain folders above
        }
        String base = name.substring(0, name.lastIndexOf('.'));
        String[] fileNames = {name, base + ".jpg", base + ".jpeg", base + ".JPG", base + ".PNG"};
        search:
        for (java.io.File folder : folders) {
            for (String fileName : fileNames) {
                java.io.File f = new java.io.File(folder, fileName);
                if (f.exists()) {
                    try {
                        img = javax.imageio.ImageIO.read(f);
                    } catch (java.io.IOException ignored) {
                        // fall back to the plain color
                    }
                    break search;
                }
            }
        }
        if (img == null) {
            System.err.println("Picture not found: " + name + " (looked in " + folders + ")");
        }
        PICTURES.put(name, img);
        return img;
    }

    // Draws a picture so it fills the whole area (cropping the extra), like a background photo
    private static void drawCover(Graphics g, Image img, int w, int h) {
        drawCover(g, img, w, h, 0.5);
    }

    // anchorY: 0 = keep the top of the picture, 0.5 = center, 1 = keep the bottom
    private static void drawCover(Graphics g, Image img, int w, int h, double anchorY) {
        drawCover(g, img, w, h, 0.5, anchorY);
    }

    // anchorX: 0 = keep the left of the picture, 0.5 = center, 1 = keep the right
    private static void drawCover(Graphics g, Image img, int w, int h, double anchorX, double anchorY) {
        int iw = img.getWidth(null), ih = img.getHeight(null);
        if (iw <= 0 || ih <= 0) return;
        double scale = Math.max((double) w / iw, (double) h / ih);
        int dw = (int) Math.round(iw * scale), dh = (int) Math.round(ih * scale);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.drawImage(img, (int) Math.round((w - dw) * anchorX), (int) Math.round((h - dh) * anchorY), dw, dh, null);
        g2.dispose();
    }

    // A panel that shows one picture (or just its color if the picture file is missing)
    private static JPanel picturePanel(String name, Color fallback, int height) {
        return picturePanel(name, fallback, height, 0.5);
    }

    private static JPanel picturePanel(String name, Color fallback, int height, double anchorX) {
        return picturePanel(name, fallback, height, anchorX, 0.5);
    }

    // anchorX / anchorY choose which part of the photo stays visible when it has to be cropped
    private static JPanel picturePanel(String name, Color fallback, int height, double anchorX, double anchorY) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Image img = picture(name);
                if (img != null) {
                    drawCover(g, img, getWidth(), getHeight(), anchorX, anchorY);
                    if (getComponentCount() > 0) {
                        // dark strip at the bottom so the white caption is easy to read
                        Graphics2D shade = (Graphics2D) g.create();
                        int strip = Math.min(90, getHeight());
                        shade.setPaint(new GradientPaint(0, getHeight() - strip, new Color(0, 0, 0, 0),
                                0, getHeight(), new Color(0, 0, 0, 170)));
                        shade.fillRect(0, getHeight() - strip, getWidth(), strip);
                        shade.dispose();
                    }
                }
            }
        };
        p.setBackground(fallback);
        p.setPreferredSize(new Dimension(10, height));
        return p;
    }

    // A panel that shows the WHOLE picture (nothing cropped), centered inside the area
    private static JPanel fitPicturePanel(String name, Color background, int height) {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Image img = picture(name);
                if (img == null) return;
                int iw = img.getWidth(null), ih = img.getHeight(null);
                if (iw <= 0 || ih <= 0) return;
                double scale = Math.min((double) getWidth() / iw, (double) getHeight() / ih);
                int dw = (int) Math.round(iw * scale), dh = (int) Math.round(ih * scale);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.drawImage(img, (getWidth() - dw) / 2, (getHeight() - dh) / 2, dw, dh, null);
                g2.dispose();
            }
        };
        p.setBackground(background);
        p.setPreferredSize(new Dimension(10, height));
        return p;
    }

    private static JLabel logoLabel(int size) {
        Image img = picture("logo.png");
        if (img == null) return null;
        return new JLabel(new ImageIcon(img.getScaledInstance(size, size, Image.SCALE_SMOOTH)));
    }

    private static void applyTheme() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // keep the default look if this fails
        }
        for (String key : new String[] {"Label.font", "Button.font", "TextField.font", "PasswordField.font",
                "TextArea.font", "ComboBox.font", "Table.font", "TabbedPane.font", "OptionPane.messageFont",
                "OptionPane.buttonFont"}) {
            UIManager.put(key, BASE);
        }
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", BG);
        UIManager.put("OptionPane.messageForeground", DARK);
        UIManager.put("Label.foreground", DARK);
        UIManager.put("TabbedPane.background", BG);
        UIManager.put("TabbedPane.foreground", DARK);
        UIManager.put("TabbedPane.selected", MINT);
        UIManager.put("TabbedPane.contentAreaColor", ACCENT);
        UIManager.put("TabbedPane.focus", ACCENT);
        UIManager.put("TextField.selectionBackground", ACCENT);
        UIManager.put("TextField.selectionForeground", Color.WHITE);
        UIManager.put("PasswordField.selectionBackground", ACCENT);
        UIManager.put("PasswordField.selectionForeground", Color.WHITE);
        javax.swing.border.Border field = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(6, 8, 6, 8));
        UIManager.put("TextField.border", field);
        UIManager.put("PasswordField.border", field);
    }

    // Flat square button
    private static void styleButton(JButton b, Color normal, Color hover) {
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBackground(normal);
        b.setForeground(normal.equals(Color.WHITE) ? DARK : Color.WHITE);
        b.setFont(BOLD);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(hover); }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) { b.setBackground(normal); }
        });
    }

    private static void styleTable(JTable table) {
        table.setRowHeight(30);
        table.setFont(BASE);
        table.setShowVerticalLines(false);
        table.setGridColor(LINE);
        table.setSelectionBackground(SELECT);
        table.setSelectionForeground(DARK);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                    boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, value, selected, false, row, col);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setForeground(DARK);
                setBackground(selected ? SELECT : row % 2 == 0 ? CARD : STRIPE);
                return this;
            }
        });
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                    boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, value, false, false, row, col);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setBackground(DEEP);
                setForeground(Color.WHITE);
                setFont(BOLD);
                setHorizontalAlignment(SwingConstants.LEFT);
                return this;
            }
        });
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.getTableHeader().setReorderingAllowed(false);
    }

    private final List<User> users = new ArrayList<>();
    private final List<Voucher> vouchers = new ArrayList<>();
    private static final java.io.File SAVE_FILE = new java.io.File("gym.dat");
    private Admin admin;
    private Cashier cashier;
    private final List<Runnable> refreshers = new ArrayList<>();
    private int nextId = 100;

    public GymGUI() {
        super("LiftUP Gym");
        if (!load()) seed();
        syncFromDb();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 650);
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(null);
        showLogin();
    }

    // ---------- Saving and loading (gym.dat) ----------
    private void seed() {
        users.clear();
        vouchers.clear();
        cashier = new Cashier(2, "Carlo", "cashier@liftup.com", "cash123", "CSH-01");
        users.add(cashier);
        users.add(new Trainer(3, "Tina", "trainer@liftup.com", "train123", "Strength"));
        vouchers.add(new Voucher("LIFT100", 100, LocalDate.now().plusDays(30)));
    }

    private boolean load() {
        if (!SAVE_FILE.exists()) return false;
        try (java.io.ObjectInputStream in = new java.io.ObjectInputStream(new java.io.FileInputStream(SAVE_FILE))) {
            GymData d = (GymData) in.readObject();
            users.addAll(d.users);
            vouchers.addAll(d.vouchers);
            nextId = d.nextId;
            Membership.PLAN_MONTHS.clear();
            Membership.PLAN_MONTHS.putAll(d.planMonths);
            Membership.PLAN_FEES.clear();
            Membership.PLAN_FEES.putAll(d.planFees);
            for (User u : users) {
                if (u instanceof Admin a) admin = a;
                else if (u instanceof Cashier c) cashier = c;
            }
            return cashier != null;
        } catch (Exception e) {
            return false; // unreadable save file: start fresh
        }
    }

    private void save() {
        GymData d = new GymData();
        d.users = new ArrayList<>(users);
        d.vouchers = new ArrayList<>(vouchers);
        d.nextId = nextId;
        d.planMonths = new java.util.LinkedHashMap<>(Membership.PLAN_MONTHS);
        d.planFees = new java.util.LinkedHashMap<>(Membership.PLAN_FEES);
        try (java.io.ObjectOutputStream out = new java.io.ObjectOutputStream(new java.io.FileOutputStream(SAVE_FILE))) {
            out.writeObject(d);
        } catch (java.io.IOException e) {
            info("Could not save data: " + e.getMessage());
        }
        saveUsersToDb();
    }

    // ---------- Database (XAMPP): accounts and staff codes ----------
    private static final java.io.File CODE_FILE = new java.io.File("staffcodes.dat"); // old file, imported once
    private boolean dbDown;

    private record DbUser(int id, String name, String email, String password, String role,
                          String adminCode, String cashierCode, String contact, String specialization) {}

    private void reportDb(Exception e) {
        if (!dbDown) info("Database not available (is MySQL running in XAMPP?). Using the saved file only.\n" + e.getMessage());
        dbDown = true;
    }

    // Make the accounts and staff codes in memory match the database
    private void syncFromDb() {
        try (java.sql.Connection con = Db.get()) {
            dbDown = false;
            pullUsers(con);
            pullStaffCodes(con);
            pullPlans(con);
            pullVouchers(con);
        } catch (java.sql.SQLException e) {
            reportDb(e);
        }
    }

    private User findUser(int id) {
        return users.stream().filter(u -> u.getUserId() == id).findFirst().orElse(null);
    }

    private void pullUsers(java.sql.Connection con) throws java.sql.SQLException {
        List<DbUser> rows = new ArrayList<>();
        try (java.sql.Statement st = con.createStatement();
             java.sql.ResultSet rs = st.executeQuery("SELECT user_id, name, email, password, role, admin_code, "
                     + "cashier_code, contact_number, specialization FROM users")) {
            while (rs.next()) {
                rows.add(new DbUser(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                        rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9)));
            }
        }
        if (rows.isEmpty()) { // first run: copy the existing accounts into the database
            pushUsers(con);
            return;
        }
        java.util.Set<Integer> dbIds = new java.util.HashSet<>();
        for (DbUser r : rows) {
            dbIds.add(r.id());
            nextId = Math.max(nextId, r.id() + 1);
            User existing = findUser(r.id());
            if (existing != null) {
                existing.updateProfile(r.name(), r.email(), r.password());
                if (existing instanceof Customer c && r.contact() != null) c.setContactNumber(r.contact());
                continue;
            }
            switch (r.role()) {
                case "Admin" -> users.add(new Admin(r.id(), r.name(), r.email(), r.password(), r.adminCode()));
                case "Cashier" -> users.add(new Cashier(r.id(), r.name(), r.email(), r.password(), r.cashierCode()));
                case "Trainer" -> users.add(new Trainer(r.id(), r.name(), r.email(), r.password(), r.specialization()));
                default -> users.add(new Customer(r.id(), r.name(), r.email(), r.password(),
                        r.contact() == null ? "" : r.contact()));
            }
        }
        // Accounts that were removed from the database are removed here too
        for (User u : new ArrayList<>(users)) {
            if (dbIds.contains(u.getUserId())) continue;
            users.remove(u);
            if (u instanceof Customer c && c.getTrainer() != null) c.getTrainer().getCustomers().remove(c);
            if (u instanceof Trainer t) for (Customer c : new ArrayList<>(t.getCustomers())) c.setTrainer(null);
        }
        admin = null;
        cashier = null;
        for (User u : users) {
            if (u instanceof Admin a && admin == null) admin = a;
            else if (u instanceof Cashier c && cashier == null) cashier = c;
        }
    }

    private void pushUsers(java.sql.Connection con) throws java.sql.SQLException {
        String sql = "INSERT INTO users (user_id, name, email, password, role, admin_code, cashier_code, "
                + "contact_number, member_status, specialization, trainer_id) VALUES (?,?,?,?,?,?,?,?,?,?,?) "
                + "ON DUPLICATE KEY UPDATE name=VALUES(name), email=VALUES(email), password=VALUES(password), "
                + "role=VALUES(role), admin_code=VALUES(admin_code), cashier_code=VALUES(cashier_code), "
                + "contact_number=VALUES(contact_number), member_status=VALUES(member_status), "
                + "specialization=VALUES(specialization), trainer_id=VALUES(trainer_id)";
        List<User> ordered = new ArrayList<>();
        for (User u : users) if (!(u instanceof Customer)) ordered.add(u); // trainers first, customers link to them
        for (User u : users) if (u instanceof Customer) ordered.add(u);
        try (java.sql.PreparedStatement ps = con.prepareStatement(sql)) {
            for (User u : ordered) {
                ps.setInt(1, u.getUserId());
                ps.setString(2, u.getName());
                ps.setString(3, u.getEmail());
                ps.setString(4, u.getPassword());
                ps.setString(5, u instanceof Admin ? "Admin" : u instanceof Cashier ? "Cashier"
                        : u instanceof Trainer ? "Trainer" : "Customer");
                ps.setString(6, u instanceof Admin a ? a.getAdminCode() : null);
                ps.setString(7, u instanceof Cashier c ? c.getCashierCode() : null);
                ps.setString(8, u instanceof Customer c ? c.getContactNumber() : null);
                ps.setString(9, u instanceof Customer c ? c.getMemberStatus() : null);
                ps.setString(10, u instanceof Trainer t ? t.getSpecialization() : null);
                if (u instanceof Customer c && c.getTrainer() != null) ps.setInt(11, c.getTrainer().getUserId());
                else ps.setNull(11, java.sql.Types.INTEGER);
                ps.executeUpdate();
            }
        }
    }

    private void saveUsersToDb() {
        try (java.sql.Connection con = Db.get()) {
            dbDown = false;
            pushUsers(con);
            pushPlans(con);
            pushVouchers(con);
            pushMemberships(con);
            pushActivity(con);
        } catch (java.sql.SQLException e) {
            reportDb(e);
        }
    }

    private void pullPlans(java.sql.Connection con) throws java.sql.SQLException {
        java.util.LinkedHashMap<String, Integer> months = new java.util.LinkedHashMap<>();
        java.util.LinkedHashMap<String, Double> fees = new java.util.LinkedHashMap<>();
        try (java.sql.Statement st = con.createStatement();
             java.sql.ResultSet rs = st.executeQuery("SELECT plan_type, months, fee FROM plans ORDER BY months, plan_type")) {
            while (rs.next()) {
                months.put(rs.getString(1), rs.getInt(2));
                fees.put(rs.getString(1), rs.getDouble(3));
            }
        }
        if (months.isEmpty()) { // first run: copy the current plans into the database
            pushPlans(con);
            return;
        }
        Membership.PLAN_MONTHS.clear();
        Membership.PLAN_MONTHS.putAll(months);
        Membership.PLAN_FEES.clear();
        Membership.PLAN_FEES.putAll(fees);
    }

    private void pushPlans(java.sql.Connection con) throws java.sql.SQLException {
        try (java.sql.PreparedStatement ps = con.prepareStatement("INSERT INTO plans (plan_type, months, fee) VALUES (?,?,?) "
                + "ON DUPLICATE KEY UPDATE months=VALUES(months), fee=VALUES(fee)")) {
            for (String plan : Membership.PLAN_FEES.keySet()) {
                ps.setString(1, plan);
                ps.setInt(2, Membership.PLAN_MONTHS.getOrDefault(plan, 1));
                ps.setDouble(3, Membership.PLAN_FEES.get(plan));
                ps.executeUpdate();
            }
        }
    }

    private void pullVouchers(java.sql.Connection con) throws java.sql.SQLException {
        List<Object[]> rows = new ArrayList<>();
        try (java.sql.Statement st = con.createStatement();
             java.sql.ResultSet rs = st.executeQuery("SELECT voucher_code, discount_amount, expiry_date, is_used FROM vouchers")) {
            while (rs.next()) rows.add(new Object[] {rs.getString(1), rs.getDouble(2), rs.getDate(3).toLocalDate(), rs.getBoolean(4)});
        }
        if (rows.isEmpty()) { // first run: copy the current vouchers into the database
            pushVouchers(con);
            return;
        }
        java.util.Set<String> codes = new java.util.HashSet<>();
        for (Object[] r : rows) {
            String code = (String) r[0];
            codes.add(code.toUpperCase());
            Voucher v = vouchers.stream().filter(x -> x.getVoucherCode().equalsIgnoreCase(code)).findFirst().orElse(null);
            if (v == null) {
                v = new Voucher(code, (Double) r[1], (LocalDate) r[2]);
                vouchers.add(v);
            }
            if ((Boolean) r[3] && !v.isUsed()) v.markAsUsed();
        }
        vouchers.removeIf(v -> !codes.contains(v.getVoucherCode().toUpperCase()));
    }

    private void pushVouchers(java.sql.Connection con) throws java.sql.SQLException {
        for (Voucher v : vouchers) upsertVoucher(con, v);
    }

    private void upsertVoucher(java.sql.Connection con, Voucher v) throws java.sql.SQLException {
        try (java.sql.PreparedStatement ps = con.prepareStatement("INSERT INTO vouchers (voucher_code, discount_amount, expiry_date, is_used) "
                + "VALUES (?,?,?,?) ON DUPLICATE KEY UPDATE discount_amount=VALUES(discount_amount), "
                + "expiry_date=VALUES(expiry_date), is_used=VALUES(is_used)")) {
            ps.setString(1, v.getVoucherCode());
            ps.setDouble(2, v.getDiscountAmount());
            ps.setDate(3, java.sql.Date.valueOf(v.getExpiryDate()));
            ps.setBoolean(4, v.isUsed());
            ps.executeUpdate();
        }
    }

    // Memberships, their payments and guest passes are copied into the database each time the app saves
    private void pushMemberships(java.sql.Connection con) throws java.sql.SQLException {
        try (java.sql.PreparedStatement pm = con.prepareStatement("INSERT INTO memberships (membership_id, customer_id, plan_type, "
                + "start_date, end_date, status) VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE customer_id=VALUES(customer_id), "
                + "plan_type=VALUES(plan_type), start_date=VALUES(start_date), end_date=VALUES(end_date), status=VALUES(status)");
             java.sql.PreparedStatement pp = con.prepareStatement("INSERT INTO payments (payment_id, membership_id, cashier_id, "
                + "voucher_code, amount, payment_date, status) VALUES (?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE "
                + "membership_id=VALUES(membership_id), cashier_id=VALUES(cashier_id), voucher_code=VALUES(voucher_code), "
                + "amount=VALUES(amount), payment_date=VALUES(payment_date), status=VALUES(status)");
             java.sql.PreparedStatement pg = con.prepareStatement("INSERT INTO guest_passes (pass_id, membership_id, guest_name, "
                + "visit_date, status) VALUES (?,?,?,?,?) ON DUPLICATE KEY UPDATE membership_id=VALUES(membership_id), "
                + "guest_name=VALUES(guest_name), visit_date=VALUES(visit_date), status=VALUES(status)")) {
            for (Customer c : customers()) {
                for (Membership m : c.getMemberships()) {
                    pm.setInt(1, m.getMembershipId());
                    pm.setInt(2, c.getUserId());
                    pm.setString(3, m.getPlanType());
                    pm.setDate(4, java.sql.Date.valueOf(m.getStartDate()));
                    pm.setDate(5, java.sql.Date.valueOf(m.getEndDate()));
                    pm.setString(6, m.getStatus());
                    pm.executeUpdate();
                    for (Payment p : m.getPayments()) {
                        Voucher v = p.getVoucher();
                        if (v != null) upsertVoucher(con, v);
                        pp.setInt(1, p.getPaymentId());
                        pp.setInt(2, m.getMembershipId());
                        Integer cashierId = null;
                        for (User u : users) if (u instanceof Cashier k && k.viewPaymentHistory().contains(p)) cashierId = u.getUserId();
                        if (cashierId == null) pp.setNull(3, java.sql.Types.INTEGER); else pp.setInt(3, cashierId);
                        if (v == null) pp.setNull(4, java.sql.Types.VARCHAR); else pp.setString(4, v.getVoucherCode());
                        pp.setDouble(5, p.getAmount());
                        if (p.getPaymentDate() == null) pp.setNull(6, java.sql.Types.DATE);
                        else pp.setDate(6, java.sql.Date.valueOf(p.getPaymentDate()));
                        pp.setString(7, p.getStatus());
                        pp.executeUpdate();
                    }
                    for (GuestPass g : m.getGuestPasses()) {
                        pg.setInt(1, g.getPassId());
                        pg.setInt(2, m.getMembershipId());
                        pg.setString(3, g.getGuestName());
                        pg.setDate(4, java.sql.Date.valueOf(g.getVisitDate()));
                        pg.setString(5, g.getStatus());
                        pg.executeUpdate();
                    }
                }
            }
        }
    }

    // Goals, workout progress, appointments and equipment reservations are copied the same way
    private void pushActivity(java.sql.Connection con) throws java.sql.SQLException {
        try (java.sql.PreparedStatement pg = con.prepareStatement("INSERT INTO fitness_goals (goal_id, customer_id, trainer_id, "
                + "description, target_date, status, reward) VALUES (?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE "
                + "customer_id=VALUES(customer_id), trainer_id=VALUES(trainer_id), description=VALUES(description), "
                + "target_date=VALUES(target_date), status=VALUES(status), reward=VALUES(reward)");
             java.sql.PreparedStatement pw = con.prepareStatement("INSERT INTO workout_progress (progress_id, goal_id, record_date, "
                + "workout_done, notes) VALUES (?,?,?,?,?) ON DUPLICATE KEY UPDATE goal_id=VALUES(goal_id), "
                + "record_date=VALUES(record_date), workout_done=VALUES(workout_done), notes=VALUES(notes)");
             java.sql.PreparedStatement pa = con.prepareStatement("INSERT INTO trainer_appointments (appointment_id, customer_id, "
                + "trainer_id, appointment_date, time_slot, status) VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE "
                + "customer_id=VALUES(customer_id), trainer_id=VALUES(trainer_id), appointment_date=VALUES(appointment_date), "
                + "time_slot=VALUES(time_slot), status=VALUES(status)");
             java.sql.PreparedStatement pe = con.prepareStatement("INSERT INTO equipment_reservations (reservation_id, customer_id, "
                + "equipment_name, reservation_date, status) VALUES (?,?,?,?,?) ON DUPLICATE KEY UPDATE "
                + "customer_id=VALUES(customer_id), equipment_name=VALUES(equipment_name), "
                + "reservation_date=VALUES(reservation_date), status=VALUES(status)")) {
            for (Customer c : customers()) {
                for (FitnessGoal g : c.getGoals()) {
                    if (g.getDescription() == null) continue;
                    pg.setInt(1, g.getGoalId());
                    pg.setInt(2, c.getUserId());
                    if (g.getTrainer() == null) pg.setNull(3, java.sql.Types.INTEGER); else pg.setInt(3, g.getTrainer().getUserId());
                    pg.setString(4, g.getDescription());
                    if (g.getTargetDate() == null) pg.setNull(5, java.sql.Types.DATE);
                    else pg.setDate(5, java.sql.Date.valueOf(g.getTargetDate()));
                    pg.setString(6, g.getStatus());
                    pg.setString(7, g.getReward());
                    pg.executeUpdate();
                    for (WorkoutProgress w : g.getProgress()) {
                        if (w.getRecordDate() == null || w.getWorkoutDone() == null) continue;
                        pw.setInt(1, w.getProgressId());
                        pw.setInt(2, g.getGoalId());
                        pw.setDate(3, java.sql.Date.valueOf(w.getRecordDate()));
                        pw.setString(4, w.getWorkoutDone());
                        pw.setString(5, w.getNotes());
                        pw.executeUpdate();
                    }
                }
                for (TrainerAppointment a : c.getAppointments()) {
                    Trainer t = null;
                    for (Trainer x : trainers()) if (x.getAppointments().contains(a)) t = x;
                    if (t == null) continue;
                    pa.setInt(1, a.getAppointmentId());
                    pa.setInt(2, c.getUserId());
                    pa.setInt(3, t.getUserId());
                    pa.setDate(4, java.sql.Date.valueOf(a.getAppointmentDate()));
                    pa.setString(5, a.getTimeSlot());
                    pa.setString(6, a.getStatus());
                    pa.executeUpdate();
                }
                for (EquipmentReservation r : c.getReservations()) {
                    pe.setInt(1, r.getReservationId());
                    pe.setInt(2, c.getUserId());
                    pe.setString(3, r.getEquipmentName());
                    pe.setDate(4, java.sql.Date.valueOf(r.getReservationDate()));
                    pe.setString(5, r.getStatus());
                    pe.executeUpdate();
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void pullStaffCodes(java.sql.Connection con) throws java.sql.SQLException {
        staffCodes.clear();
        try (java.sql.Statement st = con.createStatement();
             java.sql.ResultSet rs = st.executeQuery("SELECT code, role, used_by FROM staff_codes")) {
            while (rs.next()) staffCodes.put(rs.getString(1), new String[] {rs.getString(2), rs.getString(3)});
        }
        if (staffCodes.isEmpty() && CODE_FILE.exists()) { // import the old staffcodes.dat once
            try (java.io.ObjectInputStream in = new java.io.ObjectInputStream(new java.io.FileInputStream(CODE_FILE))) {
                staffCodes.putAll((java.util.Map<String, String[]>) in.readObject());
            } catch (Exception e) {
                info("Could not read old staff codes: " + e.getMessage());
            }
            pushStaffCodes(con);
            CODE_FILE.renameTo(new java.io.File("staffcodes.dat.imported"));
        }
    }

    private void pushStaffCodes(java.sql.Connection con) throws java.sql.SQLException {
        try (java.sql.Statement st = con.createStatement()) {
            st.executeUpdate("DELETE FROM staff_codes");
        }
        try (java.sql.PreparedStatement ps = con.prepareStatement(
                "INSERT INTO staff_codes (code, role, used_by) VALUES (?,?,?)")) {
            for (var e : staffCodes.entrySet()) {
                ps.setString(1, e.getKey());
                ps.setString(2, e.getValue()[0]);
                ps.setString(3, e.getValue()[1]);
                ps.executeUpdate();
            }
        }
    }

    private void saveStaffCodes() {
        try (java.sql.Connection con = Db.get()) {
            dbDown = false;
            pushStaffCodes(con);
        } catch (java.sql.SQLException e) {
            reportDb(e);
        }
    }

    // ---------- Landing page with login ----------
    private static JPanel column(Color background) {
        JPanel p = new JPanel() {
            @Override
            public Component add(Component c) {
                ((JComponent) c).setAlignmentX(LEFT_ALIGNMENT);
                return super.add(c);
            }
        };
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(background);
        return p;
    }

    private static JPanel section(Color background, LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(background);
        p.setBorder(BorderFactory.createEmptyBorder(30, 50, 30, 50));
        return p;
    }

    private static JLabel text(String value, Color color) {
        JLabel label = new JLabel(value);
        label.setForeground(color);
        return label;
    }

    private static JLabel title(String value, float size, Color color) {
        JLabel l = heading(value, size, color);
        l.setFont(l.getFont().deriveFont(Font.BOLD));
        return l;
    }

    private static JLabel body(String value, int width, Color color) {
        JLabel l = new JLabel("<html><div style='width:" + width + "px'>" + value + "</div></html>");
        l.setForeground(color);
        return l;
    }

    private static JPanel clear(JPanel p) {
        p.setOpaque(false);
        return p;
    }

    // A vertically scrolling page that always matches the window width
    private static class Page extends JPanel implements Scrollable {
        Page() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBackground(Color.WHITE);
        }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private void showLogin() {
        refreshers.clear();
        JTextField email = new JTextField(20);
        JPasswordField password = new JPasswordField(20);
        JButton login = button("Log in", () -> {
            String e = email.getText().trim();
            String p = new String(password.getPassword());
            syncFromDb();
            for (User u : users) {
                if (u.login(e, p)) {
                    showHome(u);
                    return;
                }
            }
            info("Wrong email or password.");
        });

        JScrollPane[] scrollRef = new JScrollPane[1];
        JPanel[] anchors = new JPanel[4];
        java.util.function.IntConsumer go = i -> scrollRef[0].getVerticalScrollBar().setValue(anchors[i].getY());

        // Hero: dark panel (stands in for the photo), headline left, login right
        JPanel hero = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, new Color(0x4A4A4A), getWidth(), getHeight(), new Color(0x111111)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
                Image bg = picture("hero.png");
                if (bg != null) {
                    drawCover(g, bg, getWidth(), getHeight(), 0.1); // 0 = top of photo, 0.5 = middle; raise it to move the photo up
                    // dark layer so the white text and login box stay easy to read
                    Graphics2D shade = (Graphics2D) g.create();
                    shade.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 185),
                            getWidth(), 0, new Color(0, 0, 0, 110)));
                    shade.fillRect(0, 0, getWidth(), getHeight());
                    shade.dispose();
                }
            }
        };
        hero.setBorder(BorderFactory.createEmptyBorder(50, 60, 50, 60));
        JPanel intro = clear(column(DEEP));
        intro.add(title("Redefine Your", 44f, Color.WHITE));
        intro.add(title("Strength", 44f, Color.WHITE));
        intro.add(Box.createVerticalStrut(18));
        JButton join = button("Join us now", () -> signUp("Monthly"), DEEP, PANEL_DARK);
        join.setFont(BOLD.deriveFont(16f));
        join.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Color.WHITE),
                BorderFactory.createEmptyBorder(10, 24, 10, 24)));
        intro.add(join);

        JPanel card = new JPanel(new GridLayout(0, 1, 0, 6));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(22, 26, 22, 26)));
        card.add(title("Member log in", 22f, DARK));
        card.add(new JLabel("Email"));
        card.add(email);
        card.add(new JLabel("Password"));
        card.add(password);
        card.add(login);
        GridBagConstraints g = new GridBagConstraints();
        g.weightx = 1;
        g.anchor = GridBagConstraints.WEST;
        hero.add(intro, g);
        g.weightx = 0;
        hero.add(card, g);

        // Intro: two picture blocks on the left, name and highlights on the right
        JPanel blocks = clear(new JPanel(new GridLayout(1, 2, 14, 0)));
        String[][] blockInfo = {{"Fitness Training", "fitness_training.png"}, {"Strength", "strength.png"}};
        for (String[] bi : blockInfo) {
            String label = bi[0];
            JPanel block = picturePanel(bi[1], DEEP, 230, bi[0].equals("Fitness Training") ? 0.2 : 0.5);
            block.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
            JLabel l = body(label, 120, Color.WHITE);
            l.setFont(BASE.deriveFont(Font.PLAIN, 24f));
            block.add(l, BorderLayout.SOUTH);
            blocks.add(block);
        }
        JPanel about = clear(column(Color.WHITE));
        about.add(text("The gym management system for your membership", DARK));
        about.add(title("LIFTUP", 40f, DARK));
        about.add(Box.createVerticalStrut(20));
        about.add(title("Fitness Training", 20f, DARK));
        about.add(body("Your trainer sets goals for you. Record your workouts and earn a free month or a protein shake.",
                330, MUTED));
        about.add(Box.createVerticalStrut(14));
        about.add(title("Facilities", 20f, DARK));
        about.add(body("Reserve the equipment you need and bring a friend with a guest pass.", 330, MUTED));
        JPanel aboutPart = section(Color.WHITE, new GridLayout(1, 2, 40, 0));
        aboutPart.add(blocks);
        aboutPart.add(about);

        // Services: outlined cards on charcoal
        String[][] services = {
            {"Personal Training", "Book, reschedule or cancel sessions with your trainer.", "svc_personal.png"},
            {"Fitness Goals", "Goals from your trainer, with rewards when you finish them.", "svc_goals.png"},
            {"Workout Progress", "Record each workout and watch your progress grow.", "svc_progress.png"},
            {"Membership", "See when it ends and renew it with admin approval.", "svc_membership.png"},
            {"Vouchers", "Show a code to the cashier and pay less.", "svc_vouchers.png"},
            {"Guest Passes and Equipment", "Bring a friend and reserve the equipment you need.", "svc_guest.png"}};
        JPanel cards = clear(new JPanel(new GridLayout(0, 3, 24, 24)));
        for (String[] sv : services) {
            JPanel c = column(DEEP);
            c.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0x8A8A8A)),
                    BorderFactory.createEmptyBorder(14, 14, 16, 14)));
            // zoomed to fill the gray bar; the last number picks which part of the photo stays in view
            double anchorY = sv[2].equals("svc_personal.png") ? 0.7 : sv[2].equals("svc_goals.png") ? 0.8 : sv[2].equals("svc_progress.png") ? 0.4 : sv[2].equals("svc_guest.png") ? 1.0 : 0.5;
            JPanel pic = picturePanel(sv[2], new Color(0x555555), 130, 0.5, anchorY);
            pic.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
            pic.setAlignmentX(LEFT_ALIGNMENT);
            c.add(pic);
            c.add(Box.createVerticalStrut(12));
            JLabel name = heading(sv[0], 17f, Color.WHITE);
            name.setAlignmentX(LEFT_ALIGNMENT);
            c.add(name);
            c.add(Box.createVerticalStrut(4));
            c.add(body(sv[1], 200, SOFT));
            cards.add(c);
        }
        JLabel servicesTitle = heading("Our Services", 34f, Color.WHITE);
        servicesTitle.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel servicesPart = section(DEEP, new BorderLayout(0, 22));
        servicesPart.add(servicesTitle, BorderLayout.NORTH);
        servicesPart.add(cards);

        // Numbers from the system's own data
        JPanel band = new JPanel(new GridLayout(1, 0, 10, 0));
        band.setBackground(BROWN);
        band.setBorder(BorderFactory.createEmptyBorder(22, 50, 22, 50));
        String[][] counts = {{String.valueOf(customers().size()), "Members"}, {String.valueOf(trainers().size()), "Trainers"},
            {String.valueOf(Membership.PLAN_FEES.size()), "Plans"}, {"8", "Features"}};
        for (String[] c : counts) {
            JPanel one = clear(new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0)));
            one.add(heading(c[0], 34f, Color.WHITE));
            one.add(heading(c[1], 15f, Color.WHITE));
            band.add(one);
        }

        // Plans: black tabs and one detail box (like the working hours block)
        List<String> names = new ArrayList<>(Membership.PLAN_FEES.keySet());
        JPanel tabsRow = clear(new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 0)));
        JPanel detail = new JPanel(new BorderLayout());
        detail.setBackground(Color.WHITE);
        detail.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(DARK),
                BorderFactory.createEmptyBorder(26, 30, 26, 30)));
        Consumer<Integer>[] pick = new Consumer[1];
        pick[0] = i -> {
            tabsRow.removeAll();
            for (int k = 0; k < names.size(); k++) {
                int index = k;
                Color base = k == i ? BROWN : Color.BLACK;
                tabsRow.add(button(names.get(k), () -> pick[0].accept(index), base, k == i ? BROWN : PANEL_DARK));
            }
            String plan = names.get(i);
            int months = Membership.PLAN_MONTHS.get(plan);
            double fee = Membership.PLAN_FEES.get(plan);
            detail.removeAll();
            JPanel info = clear(column(Color.WHITE));
            info.add(title(String.format("PHP %,.2f", fee), 30f, DARK));
            info.add(text(plan + " plan, " + months + (months == 1 ? " month" : " months")
                    + String.format(", about PHP %,.2f per month", fee / months), MUTED));
            detail.add(info, BorderLayout.WEST);
            JPanel act = clear(new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6)));
            act.add(button("Register with this plan", () -> signUp(plan)));
            detail.add(act, BorderLayout.EAST);
            tabsRow.revalidate();
            tabsRow.repaint();
            detail.revalidate();
            detail.repaint();
        };
        JPanel planHead = clear(new JPanel(new GridLayout(0, 1, 0, 4)));
        JLabel small = text("Membership", DARK);
        small.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel big = title("Choose your plan", 36f, DARK);
        big.setHorizontalAlignment(SwingConstants.CENTER);
        planHead.add(small);
        planHead.add(big);
        JPanel planBody = clear(new JPanel(new BorderLayout(0, 22)));
        planBody.add(tabsRow, BorderLayout.NORTH);
        planBody.add(detail);
        JPanel planPart = section(Color.WHITE, new BorderLayout(0, 22));
        planPart.add(planHead, BorderLayout.NORTH);
        planPart.add(planBody);
        if (!names.isEmpty()) pick[0].accept(0);

        // Footer
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(0xDDDDDD));
        footer.setBorder(BorderFactory.createEmptyBorder(16, 50, 16, 50));
        footer.add(text("Copyright 2026 LiftUP", DARK), BorderLayout.WEST);
        footer.add(text("CSIT228  |  Group LiftUP  |  Section G02", DARK), BorderLayout.EAST);

        anchors[0] = hero;
        anchors[1] = aboutPart;
        anchors[2] = servicesPart;
        anchors[3] = planPart;
        Page page = new Page();
        for (JPanel part : new JPanel[] {hero, aboutPart, servicesPart, band, planPart, footer}) page.add(part);
        JScrollPane scroll = new JScrollPane(page);
        scrollRef[0] = scroll;
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(18);

        // Top: logo and menu
        JPanel links = clear(new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0)));
        String[] navNames = {"Home", "About", "Our Services", "Membership"};
        for (int i = 0; i < navNames.length; i++) {
            int target = i;
            links.add(button(navNames[i], () -> go.accept(target), Color.WHITE, new Color(0xEEEEEE)));
        }
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                BorderFactory.createEmptyBorder(8, 24, 8, 24)));
        JPanel brand = clear(new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0)));
        JLabel navLogo = logoLabel(36);
        if (navLogo != null) brand.add(navLogo);
        brand.add(title("LiftUP", 26f, DARK));
        bar.add(brand, BorderLayout.WEST);
        bar.add(links, BorderLayout.EAST);
        JPanel top = new JPanel(new BorderLayout());
        top.add(bar);

        JPanel root = new JPanel(new BorderLayout());
        root.add(top, BorderLayout.NORTH);
        root.add(scroll);
        setContentPane(root);
        getRootPane().setDefaultButton(login);
        revalidate();
        repaint();
        SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
    }

    private void register() { register("Monthly"); }

    // Each staff account needs its own one-time code, generated by an admin
    private final java.util.LinkedHashMap<String, String[]> staffCodes = new java.util.LinkedHashMap<>();

    // The visitor picks which kind of account to create
    private void signUp(String chosenPlan) {
        syncFromDb();
        String role = choose("Create an account as", List.of("Customer", "Trainer", "Cashier", "Admin"), r -> r);
        if (role == null) return;
        if (role.equals("Customer")) {
            register(chosenPlan);
            return;
        }
        boolean firstAdmin = role.equals("Admin") && users.stream().noneMatch(u -> u instanceof Admin);
        String[] v = role.equals("Trainer")
                ? form("Create trainer account", "Name", "Email", "Password", "Specialization", "Staff code")
                : firstAdmin ? form("Create first admin account", "Name", "Email", "Password")
                : form("Create " + role.toLowerCase() + " account", "Name", "Email", "Password", "Staff code");
        if (v == null) return;
        Check.filled(v);
        String[] entry = null;
        if (!firstAdmin) {
            entry = staffCodes.get(v[v.length - 1].toUpperCase());
            Check.that(entry != null && entry[0].equals(role) && entry[1] == null, "Invalid or used staff code.");
        }
        for (User u : users) Check.that(!u.getEmail().equalsIgnoreCase(v[1]), "That email is already registered.");
        int id = nextId++;
        User account;
        if (role.equals("Trainer")) account = new Trainer(id, v[0], v[1], v[2], v[3]);
        else if (role.equals("Cashier")) account = new Cashier(id, v[0], v[1], v[2], "CSH-" + id);
        else account = new Admin(id, v[0], v[1], v[2], "ADM-" + id);
        users.add(account);
        if (firstAdmin) admin = (Admin) account;
        if (entry != null) entry[1] = v[1];
        save();
        saveStaffCodes();
        info(role + " account created. You can log in now.");
    }

    private void register(String chosenPlan) {
        String[] v = form("Register member", "Name", "Email", "Password", "Contact number",
                "Plan (" + String.join("/", Membership.PLAN_FEES.keySet()) + "):" + chosenPlan);
        if (v == null) return;
        Check.filled(v);
        for (User u : users) Check.that(!u.getEmail().equalsIgnoreCase(v[1]), "That email is already registered.");
        String plan = Membership.findPlan(v[4]);
        Check.that(plan != null, "Plan must be one of: " + String.join(", ", Membership.PLAN_FEES.keySet()));
        Customer c = new Customer(nextId++, v[0], v[1], v[2], v[3]);
        c.registerAccount(nextId++, plan);
        users.add(c);
        info("Member registered.");
    }

    // ---------- Home screen: tabs depend on who logged in ----------
    private void showHome(User user) {
        refreshers.clear();
        JTabbedPane tabs = new JTabbedPane();
        if (user instanceof Admin) {
            tabs.addTab("Members", membersTab());
            tabs.addTab("Plans", plansTab());
            if (user == users.stream().filter(u -> u instanceof Admin).findFirst().orElse(null))
                tabs.addTab("Staff codes", staffCodesTab());
            tabs.addTab("Guest passes", guestTab(null));
            tabs.addTab("Equipment", equipmentTab(null));
        } else if (user instanceof Cashier) {
            tabs.addTab("Payments", paymentTab());
            tabs.addTab("History", historyTab());
        } else if (user instanceof Trainer t) {
            tabs.addTab("My customers", customersTab(t));
            tabs.addTab("Fitness goals", goalsTab(t::viewAssignedCustomers, t));
            tabs.addTab("Appointments", appointmentTab(t::viewAssignedCustomers, false));
        } else if (user instanceof Customer c) {
            Supplier<List<Customer>> me = () -> List.of(c);
            tabs.addTab("My membership", profileTab(c));
            tabs.addTab("Fitness goals", goalsTab(me, null));
            tabs.addTab("Appointments", appointmentTab(me, true));
            tabs.addTab("Equipment", equipmentTab(c));
            tabs.addTab("Guest passes", guestTab(c));
            tabs.addTab("Vouchers", voucherTab());
        }
        tabs.setFont(BOLD);
        tabs.addChangeListener(e -> refresh());
        tabs.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DEEP);
        header.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JLabel brandName = heading("LiftUP", 24f, Color.WHITE);
        brandName.setFont(brandName.getFont().deriveFont(Font.BOLD));
        JLabel who = new JLabel(user.getName() + "  |  " + user.getClass().getSimpleName());
        who.setForeground(Color.WHITE);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        left.setOpaque(false);
        JLabel headerLogo = logoLabel(32);
        if (headerLogo != null) left.add(headerLogo);
        left.add(brandName);
        left.add(who);
        header.add(left);
        header.add(button("Log out", () -> {
            user.logout();
            showLogin();
        }, PANEL_DARK, new Color(0x5A5A5A)), BorderLayout.EAST);

        JPanel root = new JPanel(new BorderLayout());
        root.add(header, BorderLayout.NORTH);
        root.add(tabs);
        setContentPane(root);
        revalidate();
        repaint();
    }

    // ---------- Admin ----------
    private JPanel membersTab() {
        JTextField search = new JTextField(14);
        Table<Customer> t = new Table<>(
                () -> customers().stream()
                        .filter(c -> c.getName().toLowerCase().contains(search.getText().trim().toLowerCase())).toList(),
                c -> new Object[] {c.getName(), c.getEmail(), c.getMemberStatus(), c.getMembership().getPlanType(),
                        c.getMembership().getEndDate(), c.getTrainer() == null ? "None" : c.getTrainer().getName(),
                        c.getMemberships().size()},
                "Name", "Email", "Status", "Plan", "Valid until", "Trainer", "Memberships");
        t.top.add(new JLabel("Search name:"));
        t.top.add(search);
        t.top.add(button("Search", this::refresh));
        t.add("Register", this::register);
        t.on("View", c -> info(c.viewMembership()));
        t.on("Assign trainer", c -> {
            Trainer trainer = choose("Choose a trainer", trainers(), Trainer::getName);
            if (trainer != null) admin.assignTrainer(c, trainer);
        });
        t.on("Add membership", c -> {
            String plan = choose("Choose a plan", new ArrayList<>(Membership.PLAN_FEES.keySet()), p -> p);
            if (plan != null) admin.addMembership(c, nextId++, plan);
        });
        t.on("Approve renewal", c -> {
            admin.manageMembership(c);
            info("Renewed until " + c.getMembership().getEndDate());
        });
        t.on("Check in", c -> {
            c.checkIn();
            info(c.getName() + " checked in.");
        });
        t.on("Deactivate", c -> {
            if (confirm("Deactivate " + c.getName() + "?")) admin.deactivateMember(c);
        });
        t.on("Activate", admin::activateMember);
        t.add("Add trainer", () -> {
            String[] v = form("Add trainer", "Name", "Email", "Password", "Specialization");
            if (v == null) return;
            Check.filled(v);
            for (User u : users) Check.that(!u.getEmail().equalsIgnoreCase(v[1]), "That email is already used.");
            users.add(new Trainer(nextId++, v[0], v[1], v[2], v[3]));
            info("Trainer added.");
        });
        return t.panel;
    }

    // Admin manages membership plans (Part 2.1)
    private JPanel plansTab() {
        Table<String> t = new Table<>(() -> new ArrayList<>(Membership.PLAN_FEES.keySet()),
                p -> new Object[] {p, Membership.PLAN_MONTHS.get(p), Membership.PLAN_FEES.get(p)},
                "Plan", "Months", "Fee (PHP)");
        t.add("Add plan", () -> {
            String[] v = form("New plan", "Plan name", "Months", "Fee (PHP)");
            if (v == null) return;
            Check.filled(v);
            Check.that(Membership.findPlan(v[0]) == null, "That plan already exists.");
            admin.managePlan(v[0], Integer.parseInt(v[1]), Double.parseDouble(v[2]));
        });
        t.on("Edit plan", p -> {
            String[] v = form("Edit " + p, "Months:" + Membership.PLAN_MONTHS.get(p),
                    "Fee (PHP):" + Membership.PLAN_FEES.get(p));
            if (v == null) return;
            Check.filled(v);
            admin.managePlan(p, Integer.parseInt(v[0]), Double.parseDouble(v[1]));
        });
        return t.panel;
    }

    private JPanel staffCodesTab() {
        Table<String> t = new Table<>(() -> new ArrayList<>(staffCodes.keySet()),
                c -> new Object[] {c, staffCodes.get(c)[0], staffCodes.get(c)[1] == null ? "Not used" : staffCodes.get(c)[1]},
                "Code", "Role", "Used by");
        t.add("Generate code", () -> {
            String role = choose("Code for which role?", List.of("Trainer", "Cashier", "Admin"), r -> r);
            if (role == null) return;
            String code = java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            staffCodes.put(code, new String[] {role, null});
            saveStaffCodes();
            info("New " + role.toLowerCase() + " code: " + code);
        });
        t.on("Cancel code", c -> {
            Check.that(staffCodes.get(c)[1] == null, "That code was already used.");
            staffCodes.remove(c);
            saveStaffCodes();
        });
        return t.panel;
    }

    private record Pass(Customer owner, GuestPass pass) {}

    private JPanel guestTab(Customer only) {
        Table<Pass> t = new Table<>(
                () -> (only == null ? customers() : List.of(only)).stream()
                        .flatMap(c -> c.getMembership().getGuestPasses().stream().map(p -> new Pass(c, p))).toList(),
                p -> new Object[] {p.pass().getPassId(), p.owner().getName(), p.pass().getGuestName(),
                        p.pass().getVisitDate(), p.pass().getStatus()},
                "ID", "Member", "Guest", "Visit date", "Status");
        t.add("Issue pass", () -> {
            Customer c = only != null ? only : choose("Member", customers(), Customer::getName);
            if (c == null) return;
            String[] v = form("Guest pass", "Guest name", "Visit date:" + LocalDate.now());
            if (v != null) admin.manageGuestPass(nextId++, c, v[0], date(v[1]));
        });
        t.on("Cancel pass", p -> p.pass().cancelPass());
        return t.panel;
    }

    private record Reservation(Customer owner, EquipmentReservation item) {}

    private JPanel equipmentTab(Customer only) {
        Table<Reservation> t = new Table<>(
                () -> (only == null ? customers() : List.of(only)).stream()
                        .flatMap(c -> c.getReservations().stream().map(r -> new Reservation(c, r))).toList(),
                r -> new Object[] {r.item().getReservationId(), r.owner().getName(), r.item().getEquipmentName(),
                        r.item().getReservationDate(), r.item().getStatus()},
                "ID", "Member", "Equipment", "Date", "Status");
        t.add("Reserve", () -> {
            Customer c = only != null ? only : choose("Member", customers(), Customer::getName);
            if (c == null) return;
            String[] v = form("Reserve equipment", "Equipment", "Date:" + LocalDate.now());
            if (v != null) reserve(c, v[0], date(v[1]));
        });
        t.on("Cancel reservation", r -> r.item().cancelReservation());
        return t.panel;
    }

    private void reserve(Customer c, String equipment, LocalDate day) {
        checkFree(equipment, day);
        c.reserveEquipment(new EquipmentReservation(nextId++, equipment, day));
    }

    private void checkFree(String equipment, LocalDate day) {
        for (Customer other : customers()) {
            for (EquipmentReservation r : other.getReservations()) {
                Check.that(!(r.getStatus().equals("Reserved") && r.getEquipmentName().equalsIgnoreCase(equipment)
                        && r.getReservationDate().equals(day)), "That equipment is already reserved on that date.");
            }
        }
    }

    // ---------- Cashier ----------
    private JPanel paymentTab() {
        Table<Customer> t = new Table<>(this::customers,
                c -> new Object[] {c.getName(), c.getMemberStatus(), c.getMembership().getPlanType(),
                        c.getMembership().getFee(), c.getMembership().getEndDate()},
                "Name", "Status", "Plan", "Fee (PHP)", "Valid until");
        t.on("Process payment", c -> {
            String[] v = form("Payment for " + c.getName(), "Voucher code (blank if none)");
            if (v == null) return;
            Voucher voucher = null;
            for (Voucher x : vouchers) if (x.getVoucherCode().equalsIgnoreCase(v[0])) voucher = x;
            Check.that(v[0].isEmpty() || voucher != null, "Unknown voucher code.");
            double fee = c.getMembership().getFee();
            double total = voucher != null && voucher.validate() ? Math.max(0, fee - voucher.getDiscountAmount()) : fee;
            if (!confirm("Amount to pay: PHP " + total + ". Confirm?")) return;
            info(cashier.issueReceipt(cashier.processPayment(nextId++, c, fee, voucher)));
        });
        t.add("New voucher", () -> {
            String[] v = form("New voucher", "Code", "Discount (PHP)", "Expiry date:" + LocalDate.now().plusDays(30));
            if (v == null) return;
            Check.filled(v);
            for (Voucher x : vouchers) Check.that(!x.getVoucherCode().equalsIgnoreCase(v[0]), "Code already exists.");
            double discount = Double.parseDouble(v[1]);
            Check.that(discount > 0, "Discount must be more than zero.");
            vouchers.add(new Voucher(v[0], discount, date(v[2])));
        });
        t.add("View vouchers", () -> info(voucherList()));
        return t.panel;
    }

    // Feature 1 (Voucher Management): customers can see which codes to show the cashier
    private JPanel voucherTab() {
        Table<Voucher> t = new Table<>(() -> vouchers,
                v -> new Object[] {v.getVoucherCode(), v.getDiscountAmount(), v.getExpiryDate(),
                        v.isUsed() ? "Used" : v.validate() ? "Valid" : "Expired"},
                "Code", "Discount (PHP)", "Expires", "Status");
        return t.panel;
    }

    private String voucherList() {
        StringBuilder s = new StringBuilder();
        for (Voucher v : vouchers) {
            s.append(v.getVoucherCode()).append(" - PHP ").append(v.getDiscountAmount()).append(" - expires ")
                    .append(v.getExpiryDate()).append(v.isUsed() ? " - USED" : "").append('\n');
        }
        return s.toString();
    }

    private JPanel historyTab() {
        Table<Payment> t = new Table<>(cashier::viewPaymentHistory,
                p -> new Object[] {p.getPaymentId(), p.getCustomerName(), p.getAmount(), p.getPaymentDate(), p.getStatus()},
                "ID", "Member", "Amount (PHP)", "Date", "Status");
        t.on("View receipt", p -> info(cashier.issueReceipt(p)));
        return t.panel;
    }

    // ---------- Trainer and Customer ----------
    private JPanel customersTab(Trainer trainer) {
        Table<Customer> t = new Table<>(trainer::viewAssignedCustomers,
                c -> new Object[] {c.getName(), c.getContactNumber(), c.getMemberStatus()},
                "Name", "Contact", "Status");
        t.on("View progress", c -> info(c.checkProgress()));
        t.on("Create goal", c -> {
            String[] v = form("Fitness goal", "Description", "Target date:" + LocalDate.now().plusMonths(1));
            if (v != null) trainer.createFitnessGoal(c, nextId++, v[0], date(v[1]));
        });
        return t.panel;
    }

    private record Goal(Customer owner, FitnessGoal goal) {}

    private JPanel goalsTab(Supplier<List<Customer>> who, Trainer trainer) {
        Table<Goal> t = new Table<>(
                () -> who.get().stream().flatMap(c -> c.getGoals().stream().map(g -> new Goal(c, g))).toList(),
                g -> new Object[] {g.owner().getName(), g.goal().getDescription(), g.goal().getTargetDate(),
                        g.goal().getStatus(), g.goal().getReward(),
                        g.goal().getTrainer() == null ? "" : g.goal().getTrainer().getName()},
                "Customer", "Goal", "Target date", "Status", "Reward", "Trainer");
        t.on("View progress", g -> info(g.owner().checkProgress()));
        t.on("Record workout", g -> {
            Check.that(g.owner().isActive(), "This member is inactive.");
            String[] v = form("Workout progress", "Workout done", "Notes");
            if (v == null) return;
            WorkoutProgress p = new WorkoutProgress(nextId++);
            p.recordProgress(v[0], v[1]);
            g.goal().getProgress().add(p);
        });
        if (trainer == null) {
            Customer me = who.get().get(0);
            t.add("Add my goal", () -> {
                Check.that(me.isActive(), "Your membership is inactive.");
                Check.that(me.getTrainer() != null, "No trainer assigned yet. Ask the admin.");
                String[] v = form("Fitness goal", "Description", "Target date:" + LocalDate.now().plusMonths(1));
                if (v != null) me.getTrainer().createFitnessGoal(me, nextId++, v[0], date(v[1]));
            });
        } else {
            t.on("Update goal", g -> {
                String[] v = form("Update goal", "Description:" + g.goal().getDescription(),
                        "Target date:" + g.goal().getTargetDate());
                if (v != null) trainer.updateFitnessGoal(g.goal(), v[0], date(v[1]));
            });
            t.on("Mark completed", g -> {
                String reward = choose("Reward", List.of("1 free month", "Free protein shake"), s -> s);
                if (reward != null) trainer.evaluateProgress(g.owner(), g.goal(), reward.equals("1 free month"));
            });
        }
        return t.panel;
    }

    private record Booking(Customer owner, TrainerAppointment item) {}

    private JPanel appointmentTab(Supplier<List<Customer>> who, boolean canBook) {
        Table<Booking> t = new Table<>(
                () -> who.get().stream().flatMap(c -> c.getAppointments().stream().map(a -> new Booking(c, a))).toList(),
                b -> new Object[] {b.item().getAppointmentId(), b.owner().getName(), b.item().getAppointmentDate(),
                        b.item().getTimeSlot(), b.item().getStatus()},
                "ID", "Customer", "Date", "Time", "Status");
        if (canBook) {
            Customer me = who.get().get(0);
            // Booking includes reserving equipment (use case diagram)
            t.add("Book appointment", () -> {
                String[] v = form("Book trainer", "Date:" + LocalDate.now().plusDays(1), "Time slot:9:00-10:00",
                        "Equipment needed:Treadmill");
                if (v == null) return;
                Check.filled(v);
                LocalDate day = date(v[0]);
                checkFree(v[2], day);
                me.bookAppointment(new TrainerAppointment(nextId++, day, v[1]));
                reserve(me, v[2], day);
            });
        }
        t.on("Reschedule", b -> {
            String[] v = form("Reschedule", "Date:" + b.item().getAppointmentDate(), "Time slot:" + b.item().getTimeSlot());
            if (v != null) b.item().reschedule(date(v[0]), v[1]);
        });
        t.on("Cancel appointment", b -> b.item().cancel());
        return t.panel;
    }

    private JPanel profileTab(Customer me) {
        JTextArea text = new JTextArea();
        text.setEditable(false);
        text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        text.setMargin(new Insets(16, 16, 16, 16));
        text.setBackground(CARD);
        refreshers.add(() -> text.setText(me.viewMembership()));
        text.setText(me.viewMembership());
        JButton update = button("Update profile", () -> {
            String[] v = form("Update profile", "Name:" + me.getName(), "Email:" + me.getEmail(),
                    "Password", "Contact number:" + me.getContactNumber());
            if (v == null) return;
            Check.filled(v);
            for (User u : users) Check.that(u == me || !u.getEmail().equalsIgnoreCase(v[1]), "That email is already used.");
            me.updateProfile(v[0], v[1], v[2]);
            me.setContactNumber(v[3]);
        });
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 10));
        bottom.add(update);
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
        JScrollPane scroll = new JScrollPane(text);
        scroll.setBorder(BorderFactory.createLineBorder(LINE));
        panel.add(scroll);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    // ---------- Helpers ----------
    private class Table<T> {
        final JPanel panel = new JPanel(new BorderLayout());
        final JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 10));
        private final JTable table;
        private List<T> items = new ArrayList<>();
        private final DefaultTableModel model;

        Table(Supplier<List<T>> source, Function<T, Object[]> row, String... columns) {
            model = new DefaultTableModel(columns, 0) {
                @Override
                public boolean isCellEditable(int r, int c) { return false; }
            };
            table = new JTable(model);
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            styleTable(table);
            Runnable load = () -> {
                int keep = table.getSelectedRow();   // keep the chosen row after a reload
                items = new ArrayList<>(source.get());
                model.setRowCount(0);
                for (T item : items) model.addRow(row.apply(item));
                if (keep >= 0 && keep < items.size()) table.setRowSelectionInterval(keep, keep);
            };
            refreshers.add(load);
            load.run();
            panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
            top.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
            JScrollPane scroll = new JScrollPane(table);
            scroll.setBorder(BorderFactory.createLineBorder(LINE));
            scroll.getViewport().setBackground(CARD);
            panel.add(top, BorderLayout.NORTH);
            panel.add(scroll);
            panel.add(buttons, BorderLayout.SOUTH);
        }

        void add(String label, Runnable action) {
            buttons.add(button(label, action));
        }

        // Shows the table rows in a list so a button still works without clicking a row first
        private int pickRow() {
            Check.that(!items.isEmpty(), "There is nothing in the table yet.");
            if (items.size() == 1) return 0;
            String[] labels = new String[items.size()];
            for (int r = 0; r < labels.length; r++) {
                StringBuilder text = new StringBuilder();
                for (int c = 0; c < model.getColumnCount(); c++) {
                    if (c > 0) text.append("  |  ");
                    text.append(model.getValueAt(r, c));
                }
                labels[r] = text.toString();
            }
            JComboBox<String> box = new JComboBox<>(labels);
            int ok = JOptionPane.showConfirmDialog(GymGUI.this, box, "Choose a row",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return -1;
            table.setRowSelectionInterval(box.getSelectedIndex(), box.getSelectedIndex());
            return box.getSelectedIndex();
        }

        void on(String label, Consumer<T> action) {
            add(label, () -> {
                int i = table.getSelectedRow();
                if (i < 0) i = pickRow();   // no row clicked: let the user choose one in a list
                if (i < 0) return;
                action.accept(items.get(i));
            });
        }
    }

    // Every button shows errors as a message and then reloads the tables
    private JButton button(String label, Runnable action) {
        boolean danger = label.equals("Deactivate") || label.startsWith("Cancel");
        return button(label, action, danger ? DANGER : ACCENT, danger ? DANGER_DARK : ACCENT_DARK);
    }

    private JButton button(String label, Runnable action, Color normal, Color hover) {
        JButton b = new JButton(label);
        styleButton(b, normal, hover);
        b.addActionListener(e -> {
            try {
                action.run();
            } catch (DateTimeParseException ex) {
                info("Type dates as YYYY-MM-DD.");
            } catch (NumberFormatException ex) {
                info("Type a number.");
            } catch (IllegalArgumentException | IllegalStateException ex) {
                info(ex.getMessage());
            }
            refresh();
            save();
        });
        return b;
    }

    private void refresh() {
        for (Runnable r : new ArrayList<>(refreshers)) r.run();
    }

    private List<Customer> customers() {
        return users.stream().filter(u -> u instanceof Customer).map(u -> (Customer) u).toList();
    }

    private List<Trainer> trainers() {
        return users.stream().filter(u -> u instanceof Trainer).map(u -> (Trainer) u).toList();
    }

    // "Label" or "Label:default value"
    private String[] form(String title, String... fields) {
        JPanel p = new JPanel(new GridLayout(0, 1, 2, 2));
        JTextField[] inputs = new JTextField[fields.length];
        for (int i = 0; i < fields.length; i++) {
            String[] part = fields[i].split(":", 2);
            inputs[i] = part[0].equals("Password") ? new JPasswordField(22)
                    : new JTextField(part.length > 1 ? part[1] : "", 22);
            p.add(new JLabel(part[0]));
            p.add(inputs[i]);
        }
        int ok = JOptionPane.showConfirmDialog(this, p, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return null;
        String[] values = new String[fields.length];
        for (int i = 0; i < fields.length; i++) values[i] = inputs[i].getText().trim();
        return values;
    }

    private <T> T choose(String title, List<T> items, Function<T, String> label) {
        Check.that(!items.isEmpty(), "Nothing to choose from yet.");
        JComboBox<String> box = new JComboBox<>(items.stream().map(label).toArray(String[]::new));
        int ok = JOptionPane.showConfirmDialog(this, box, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return ok == JOptionPane.OK_OPTION ? items.get(box.getSelectedIndex()) : null;
    }

    private LocalDate date(String text) {
        LocalDate d = LocalDate.parse(text);
        Check.that(!d.isBefore(LocalDate.now()), "Date cannot be in the past.");
        return d;
    }

    private void info(String message) { JOptionPane.showMessageDialog(this, message); }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    public static void main(String[] args) {
        applyTheme();
        SwingUtilities.invokeLater(() -> new GymGUI().setVisible(true));
    }
}