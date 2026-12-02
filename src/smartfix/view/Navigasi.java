package smartfix.view;

import java.awt.Component;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.lang.reflect.InvocationTargetException;
import javax.swing.JFrame;
import smartfix.model.Pengguna;

/**
 * Membuka form lain berdasarkan nama kelasnya. Dipakai FrmDashboard supaya dashboard tetap bisa
 * dikompilasi dan dijalankan walau form milik anggota lain belum dibuat, dan anggota yang menambahkan
 * form baru tidak perlu mengedit FrmDashboard (menghindari bentrok di Git).
 *
 * Syarat form tujuan: kelas di package smartfix.view, turunan JFrame, dengan constructor
 * public NamaForm(Pengguna pengguna).
 */
public final class Navigasi {

    private Navigasi() {
    }

    /**
     * @param saatTutup dijalankan setelah form yang dibuka ditutup (boleh null), misalnya untuk menyegarkan dashboard
     */
    public static void buka(Component asal, String namaForm, Pengguna pengguna, Runnable saatTutup) {
        try {
            Class<?> kelas = Class.forName("smartfix.view." + namaForm);
            JFrame frame = (JFrame) kelas.getConstructor(Pengguna.class).newInstance(pengguna);
            if (saatTutup != null) {
                frame.addWindowListener(new WindowAdapter() {
                    @Override
                    public void windowClosed(WindowEvent e) {
                        saatTutup.run();
                    }
                });
            }
            frame.setLocationRelativeTo(asal);
            frame.setVisible(true);
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            UiUtil.info(asal, "Form " + namaForm + " belum tersedia. Form ini sedang dikerjakan anggota tim.");
        } catch (InvocationTargetException e) {
            Throwable sebab = e.getCause() == null ? e : e.getCause();
            UiUtil.peringatan(asal, "Form " + namaForm + " tidak dapat dibuka: " + sebab.getMessage());
        } catch (ReflectiveOperationException | ClassCastException e) {
            UiUtil.error(asal, "Form " + namaForm + " gagal dibuka: " + e);
        }
    }
}
