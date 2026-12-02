package smartfix;

import javax.swing.SwingUtilities;
import smartfix.model.Pengguna;
import smartfix.service.LayananServis;
import smartfix.view.Navigasi;
import smartfix.view.UiUtil;

/**
 * Pembuka form untuk pengembangan: langsung membuka SATU form tanpa lewat login dan dashboard.
 * Ubah dua konstanta di bawah, lalu klik kanan file ini dan pilih Run File (Shift+F6).
 *
 * Contoh: FORM = "FrmPemeriksaan", PENGGUNA = "budi", SANDI = "teknisi123".
 * Jangan commit perubahan konstanta ini kalau tidak perlu; cukup edit di komputer masing-masing.
 */
public class BukaForm {

    private static final String FORM = "FrmPenerimaan";
    private static final String PENGGUNA = "admin";
    private static final String SANDI = "admin123";

    public static void main(String[] args) {
        UiUtil.terapkanTema();
        Pengguna pengguna = new LayananServis().login(PENGGUNA, SANDI);
        SwingUtilities.invokeLater(() -> Navigasi.buka(null, FORM, pengguna, () -> System.exit(0)));
    }
}
