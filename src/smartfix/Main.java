package smartfix;

import javax.swing.SwingUtilities;
import smartfix.view.FrmLogin;
import smartfix.view.UiUtil;

/**
 * Titik masuk aplikasi SmartFix.
 * Di NetBeans: klik kanan project, Properties, Run, isi Main Class dengan smartfix.Main.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UiUtil.terapkanTema();
            new FrmLogin().setVisible(true);
        });
    }
}
