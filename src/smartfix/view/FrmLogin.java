package smartfix.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.JButton;
import smartfix.exception.DataTidakValidException;
import smartfix.exception.KesalahanDatabaseException;
import smartfix.model.Pengguna;
import smartfix.service.LayananServis;

/** UC-01 Login untuk Admin dan Teknisi. Satu-satunya form yang constructor-nya tanpa parameter. */
public class FrmLogin extends JFrame {

    private final LayananServis layanan = new LayananServis();
    private final JTextField txtUsername = new JTextField(20);
    private final JPasswordField txtPassword = new JPasswordField(20);
    private final JLabel lblPesan = new JLabel(" ", SwingConstants.CENTER);
    private final JButton btnMasuk = UiUtil.tombolUtama("Masuk");

    public FrmLogin() {
        UiUtil.siapkan(this, "Login", 460, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        bangun();
        getRootPane().setDefaultButton(btnMasuk);
    }

    private void bangun() {
        JPanel kartu = new JPanel(new GridBagLayout());
        kartu.setBackground(Color.WHITE);
        kartu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD5DBE3)),
                BorderFactory.createEmptyBorder(28, 36, 28, 36)));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(2, 0, 2, 0);

        JLabel judul = new JLabel("SmartFix", SwingConstants.CENTER);
        judul.setFont(judul.getFont().deriveFont(Font.BOLD, 30f));
        judul.setForeground(UiUtil.BIRU);
        c.gridy = 0;
        kartu.add(judul, c);

        JLabel sub = new JLabel("Smart Device Repair and Maintenance System", SwingConstants.CENTER);
        sub.setForeground(UiUtil.ABU_TEKS);
        c.gridy = 1;
        c.insets = new Insets(0, 0, 24, 0);
        kartu.add(sub, c);

        c.insets = new Insets(8, 0, 2, 0);
        c.gridy = 2;
        kartu.add(new JLabel("Username"), c);
        c.insets = new Insets(0, 0, 8, 0);
        c.gridy = 3;
        txtUsername.setPreferredSize(new Dimension(280, 30));
        kartu.add(txtUsername, c);

        c.insets = new Insets(8, 0, 2, 0);
        c.gridy = 4;
        kartu.add(new JLabel("Password"), c);
        c.insets = new Insets(0, 0, 4, 0);
        c.gridy = 5;
        txtPassword.setPreferredSize(new Dimension(280, 30));
        kartu.add(txtPassword, c);

        lblPesan.setForeground(UiUtil.MERAH);
        c.insets = new Insets(8, 0, 8, 0);
        c.gridy = 6;
        kartu.add(lblPesan, c);

        btnMasuk.setPreferredSize(new Dimension(280, 38));
        c.insets = new Insets(4, 0, 0, 0);
        c.gridy = 7;
        kartu.add(btnMasuk, c);

        JLabel kaki = new JLabel("UAS PBO 2026 - Kelompok 9 - Universitas Siliwangi", SwingConstants.CENTER);
        kaki.setForeground(UiUtil.ABU_TEKS);
        kaki.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));

        JPanel tengah = new JPanel(new GridBagLayout());
        tengah.setOpaque(false);
        tengah.add(kartu);

        setLayout(new BorderLayout());
        add(tengah, BorderLayout.CENTER);
        add(kaki, BorderLayout.SOUTH);

        btnMasuk.addActionListener(e -> masuk());
    }

    private void masuk() {
        lblPesan.setText(" ");
        char[] sandi = txtPassword.getPassword();
        try {
            Pengguna pengguna = layanan.login(txtUsername.getText(), new String(sandi));
            new FrmDashboard(pengguna).setVisible(true);
            dispose();
        } catch (DataTidakValidException ex) {
            lblPesan.setText(ex.getMessage());
            txtPassword.setText("");
            txtPassword.requestFocusInWindow();
        } catch (KesalahanDatabaseException ex) {
            UiUtil.error(this, ex.getMessage());
        } finally {
            Arrays.fill(sandi, '\0');
        }
    }
}
