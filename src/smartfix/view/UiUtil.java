package smartfix.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableModel;
import smartfix.exception.DataTidakValidException;
import smartfix.exception.KesalahanDatabaseException;
import smartfix.exception.StokTidakCukupException;
import smartfix.exception.TeknisiPenuhException;

/**
 * Kelas bantu bersama untuk SEMUA form agar tampilannya seragam dan penanganan errornya sama.
 * Dipakai oleh semua anggota tim. Jangan mengubah signature method yang sudah ada tanpa kabar ke tim;
 * menambah method baru boleh.
 */
public final class UiUtil {

    public static final Color BIRU = new Color(0x1F4E79);
    public static final Color BIRU_HOVER = new Color(0x2A6AA3);
    public static final Color BIRU_MUDA = new Color(0xE8F0F8);
    public static final Color LATAR = new Color(0xF5F7FA);
    public static final Color ABU_TEKS = new Color(0x5F6B7A);
    public static final Color MERAH = new Color(0xB00020);

    private static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private UiUtil() {
    }

    /** Aksi tombol yang boleh melempar exception apa pun; ditangani oleh aman(). */
    @FunctionalInterface
    public interface Aksi {
        void jalankan() throws Exception;
    }

    // Tema dan jendela

    /** Panggil sekali di awal program (Main). Memakai tampilan bawaan sistem dan font yang seragam. */
    public static void terapkanTema() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Pakai tampilan bawaan Java bila tampilan sistem tidak tersedia.
        }
        FontUIResource font = new FontUIResource(new Font("Segoe UI", Font.PLAIN, 13));
        for (Object kunci : Collections.list(UIManager.getDefaults().keys())) {
            if (kunci.toString().endsWith(".font")) {
                UIManager.put(kunci, font);
            }
        }
    }

    /** Menyiapkan jendela: judul, ukuran, posisi tengah, dan menutup dengan dispose (bukan keluar program). */
    public static void siapkan(JFrame f, String judul, int lebar, int tinggi) {
        f.setTitle("SmartFix - " + judul);
        f.setSize(lebar, tinggi);
        f.setMinimumSize(new Dimension(Math.min(lebar, 800), Math.min(tinggi, 520)));
        f.setLocationRelativeTo(null);
        f.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        f.getContentPane().setBackground(LATAR);
    }

    /** Header biru di bagian atas form. Pasang di BorderLayout.NORTH. */
    public static JPanel header(String judul, String keterangan) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BIRU);
        p.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel l = new JLabel(judul);
        l.setForeground(Color.WHITE);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 20f));
        p.add(l, BorderLayout.NORTH);
        if (keterangan != null) {
            JLabel k = new JLabel(keterangan);
            k.setForeground(new Color(0xC9D9EA));
            p.add(k, BorderLayout.SOUTH);
        }
        return p;
    }

    // Komponen

    /** Tombol aksi utama berwarna biru (Simpan, Masuk, Tugaskan, dan sejenisnya). */
    public static JButton tombolUtama(String teks) {
        JButton b = new JButton(teks) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color warna = !isEnabled() ? new Color(0x9AA5B1)
                        : getModel().isPressed() ? BIRU.darker()
                        : getModel().isRollover() ? BIRU_HOVER : BIRU;
                g2.setColor(warna);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setForeground(Color.WHITE);
        b.setBorder(new EmptyBorder(8, 18, 8, 18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Tombol biasa (Reset, Batal, Refresh). */
    public static JButton tombol(String teks) {
        JButton b = new JButton(teks);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Model tabel yang tidak bisa diedit langsung oleh pengguna. */
    public static DefaultTableModel modelTabel(String... kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int baris, int kolomKe) {
                return false;
            }
        };
    }

    /** Tabel dengan gaya seragam, satu baris terpilih. */
    public static JTable tabel(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(26);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFillsViewportHeight(true);
        t.setGridColor(new Color(0xE1E6EC));
        t.setSelectionBackground(new Color(0xCFE0F3));
        t.setSelectionForeground(Color.BLACK);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setFont(t.getTableHeader().getFont().deriveFont(Font.BOLD));
        return t;
    }

    /** Mengatur lebar relatif kolom tabel, misalnya lebarKolom(tabel, 90, 160, 200). Jumlah nilai = jumlah kolom. */
    public static void lebarKolom(JTable t, int... lebar) {
        for (int i = 0; i < lebar.length && i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
    }

    public static JScrollPane gulir(JComponent isi) {
        JScrollPane s = new JScrollPane(isi);
        s.setBorder(BorderFactory.createLineBorder(new Color(0xD5DBE3)));
        return s;
    }

    /** Panel berbingkai dengan judul bagian, dipakai untuk mengelompokkan isi form. */
    public static JPanel bagian(String judul) {
        JPanel p = new JPanel();
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(0xD5DBE3)), judul),
                new EmptyBorder(6, 8, 8, 8)));
        return p;
    }

    /** Menambah satu baris "label: isian" pada panel ber-GridBagLayout. y adalah nomor baris mulai dari 0. */
    public static void baris(JPanel p, int y, String teks, JComponent isi) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y;
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        p.add(new JLabel(teks), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(isi, c);
    }

    public static JPanel panelBeralur() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        return p;
    }

    // Pesan dan penanganan error

    public static void info(Component induk, String pesan) {
        JOptionPane.showMessageDialog(induk, pesan, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void peringatan(Component induk, String pesan) {
        JOptionPane.showMessageDialog(induk, pesan, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component induk, String pesan) {
        JOptionPane.showMessageDialog(induk, pesan, "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean konfirmasi(Component induk, String pesan) {
        return JOptionPane.showConfirmDialog(induk, pesan, "Konfirmasi",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /**
     * Menjalankan aksi tombol dengan penanganan error baku (sesuai aturan form di HANDOFF.md):
     * aturan bisnis dan data tidak valid tampil sebagai peringatan, kesalahan database sebagai error.
     */
    public static void aman(Component induk, Aksi aksi) {
        try {
            aksi.jalankan();
        } catch (DataTidakValidException | StokTidakCukupException | TeknisiPenuhException ex) {
            peringatan(induk, ex.getMessage());
        } catch (KesalahanDatabaseException ex) {
            error(induk, ex.getMessage());
        } catch (Exception ex) {
            ex.printStackTrace();
            error(induk, "Terjadi kesalahan tak terduga: " + ex);
        }
    }

    // Format

    public static String waktu(LocalDateTime w) {
        return w == null ? "-" : w.format(FORMAT_WAKTU);
    }

    /** Status dengan spasi, misalnya MENUNGGU_SUKU_CADANG menjadi "MENUNGGU SUKU CADANG". */
    public static String teksStatus(Enum<?> e) {
        return e.name().replace('_', ' ');
    }
}
